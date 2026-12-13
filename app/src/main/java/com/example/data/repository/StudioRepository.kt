package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.AppDatabase
import com.example.data.local.AppLanguage
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelUploadTaskEntity
import com.example.data.local.MetadataTemplateEntity
import com.example.data.local.PlaylistAttachStatus
import com.example.data.local.PreferencesManager
import com.example.data.local.SavedDraft
import com.example.data.local.ThumbnailUploadStatus
import com.example.data.local.UploadBatchEntity
import com.example.data.local.UploadBatchWithTasks
import com.example.data.local.UploadTaskStatus
import com.example.data.model.YouTubeChannel
import com.example.data.model.YouTubePlaylistItem
import com.example.util.FacebookShareHelper
import com.example.util.UploadMetadataBuilder
import com.example.worker.FacebookReminderWorker
import com.example.worker.MultiChannelUploadWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@Immutable
data class PickedVideoMeta(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val durationMs: Long,
    val width: Int = 0,
    val height: Int = 0
) {
    val isPortraitOrSquare: Boolean
        get() = UploadMetadataBuilder.isPortraitOrSquare(width, height)

    val isAutoShortEligible: Boolean
        get() = UploadMetadataBuilder.isAutoShortEligible(width, height, durationMs)

    val exceedsShortDuration: Boolean
        get() = durationMs > 180_000L
}

@Immutable
data class PickedThumbnailMeta(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val width: Int = 0,
    val height: Int = 0
) {
    val isOverTwoMb: Boolean
        get() = sizeBytes > 2L * 1024L * 1024L

    val isApproximately16By9: Boolean
        get() = UploadMetadataBuilder.isApproximately16By9(width, height)
}

class StudioRepository(
    private val context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context),
    private val prefs: PreferencesManager = PreferencesManager(context),
    private val channelRepository: ChannelRepository = ChannelRepository(context, db.channelDao())
) {
    private val channelDao = db.channelDao()
    private val uploadDao = db.uploadDao()
    private val templateDao = db.metadataTemplateDao()
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    val channelsFlow: Flow<List<ChannelEntity>> = channelDao.observeAllChannels()
    val batchesFlow: Flow<List<UploadBatchWithTasks>> = uploadDao.observeBatchesWithTasks()
    val templatesFlow: Flow<List<MetadataTemplateEntity>> = templateDao.observeAllTemplates()
    val languageFlow: Flow<AppLanguage> = prefs.languageFlow
    val defaultPrivacyFlow: Flow<String> = prefs.defaultPrivacyFlow
    val wifiOnlyUploadFlow: Flow<Boolean> = prefs.wifiOnlyUploadFlow

    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)

    suspend fun setDefaultPrivacy(privacy: String) = prefs.setDefaultPrivacy(privacy)

    suspend fun setWifiOnlyUpload(wifiOnly: Boolean) = prefs.setWifiOnlyUpload(wifiOnly)

    suspend fun readSavedDraft(): SavedDraft = prefs.readSavedDraft()

    suspend fun saveDraft(draft: SavedDraft) = prefs.saveDraft(draft)

    suspend fun clearDraft() = prefs.clearDraft()

    suspend fun saveMetadataTemplate(
        name: String,
        titlePrefix: String,
        descriptionTemplate: String,
        tagsCsv: String,
        categoryId: String,
        isShort: Boolean
    ) = withContext(Dispatchers.IO) {
        val template = MetadataTemplateEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().take(60),
            titlePrefix = titlePrefix.trim().take(100),
            descriptionTemplate = descriptionTemplate.trim().take(5000),
            tagsCsv = tagsCsv.trim().take(500),
            categoryId = categoryId,
            isShort = isShort
        )
        templateDao.insertTemplate(template)
    }

    suspend fun deleteMetadataTemplate(id: String) = withContext(Dispatchers.IO) {
        templateDao.deleteTemplateById(id)
    }

    suspend fun linkChannelWithToken(
        slotIndex: Int,
        accountEmail: String,
        accessToken: String,
        connectionMethod: String
    ) = channelRepository.linkChannelWithToken(slotIndex, accountEmail, accessToken, connectionMethod)

    suspend fun setChannelEnabled(slotIndex: Int, enabled: Boolean) {
        channelRepository.setChannelEnabled(slotIndex, enabled)
    }

    suspend fun verifyAndRefreshTokens(slotIndices: List<Int>): List<YouTubeChannel> =
        channelRepository.verifyAndRefreshTokens(slotIndices)

    suspend fun refreshAllChannelsMetadata(): Result<Int> =
        channelRepository.refreshAllChannelsMetadata()

    suspend fun removeChannel(slotIndex: Int) {
        channelRepository.disconnectChannel(slotIndex)
    }

    suspend fun fetchChannelPlaylists(slotIndex: Int): Result<List<YouTubePlaylistItem>> =
        channelRepository.fetchChannelPlaylists(slotIndex)

    suspend fun updateDefaultPlaylist(slotIndex: Int, playlistId: String, playlistTitle: String) {
        channelRepository.updateDefaultPlaylist(slotIndex, playlistId, playlistTitle)
    }

    suspend fun inspectVideoUri(uri: Uri): Result<PickedVideoMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            var name = "video_${System.currentTimeMillis()}.mp4"
            var size = 0L
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.let { if (it.isNotBlank()) name = it }
                        }
                        if (sizeIdx >= 0) {
                            size = cursor.getLong(sizeIdx)
                        }
                    }
                }
            val mime = cr.getType(uri) ?: "video/mp4"
            var durationMs = 0L
            var videoWidth = 0
            var videoHeight = 0
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                        ?.toIntOrNull() ?: 0
                    val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                        ?.toIntOrNull() ?: 0
                    val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                        ?.toIntOrNull() ?: 0
                    if (rotation == 90 || rotation == 270) {
                        videoWidth = rawH
                        videoHeight = rawW
                    } else {
                        videoWidth = rawW
                        videoHeight = rawH
                    }
                } finally {
                    runCatching { retriever.release() }
                }
            }
            PickedVideoMeta(
                uri = uri,
                displayName = name,
                sizeBytes = size,
                mimeType = mime,
                durationMs = durationMs,
                width = videoWidth,
                height = videoHeight
            )
        }
    }

    suspend fun inspectThumbnailUri(uri: Uri): Result<PickedThumbnailMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            var name = "thumbnail.jpg"
            var size = 0L
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.let { if (it.isNotBlank()) name = it }
                        }
                        if (sizeIdx >= 0) {
                            size = cursor.getLong(sizeIdx)
                        }
                    }
                }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            } ?: error("Unable to read selected thumbnail file.")
            require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                "Selected file is not a valid JPG or PNG image."
            }
            PickedThumbnailMeta(
                uri = uri,
                displayName = name,
                sizeBytes = size,
                width = bounds.outWidth,
                height = bounds.outHeight
            )
        }
    }

    suspend fun startMultiChannelUpload(
        videoMeta: PickedVideoMeta,
        thumbnailMeta: PickedThumbnailMeta? = null,
        title: String,
        description: String,
        tagsCsv: String,
        privacyStatus: String,
        categoryId: String,
        madeForKids: Boolean,
        targetSlotIndices: List<Int>,
        publishAtEpochMs: Long? = null,
        isShort: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val allChannels = channelDao.getAllChannelsOnce()
            val selectedChannels = allChannels.filter { it.slotIndex in targetSlotIndices }
            require(selectedChannels.isNotEmpty()) {
                "No target YouTube channels selected."
            }

            val batchId = UUID.randomUUID().toString()
            val stagingDir = File(context.filesDir, "staged_uploads").apply { mkdirs() }
            val stagedFile = File(stagingDir, "$batchId.mp4")

            context.contentResolver.openInputStream(videoMeta.uri)?.use { input ->
                FileOutputStream(stagedFile).use { output ->
                    input.copyTo(output, bufferSize = 1024 * 1024)
                }
            } ?: error("Unable to open selected video file.")

            val actualSize = stagedFile.length()
            require(actualSize > 0L) { "Selected video file is empty." }

            val stagedThumbFile = thumbnailMeta?.let { meta ->
                val thumbOut = File(stagingDir, "${batchId}_thumb.jpg")
                stageCompressedThumbnail(meta.uri, thumbOut)
                thumbOut.takeIf { it.exists() && it.length() > 0L }
            }

            val effectivePrivacy = if (publishAtEpochMs != null) "private" else privacyStatus
            val batch = UploadBatchEntity(
                batchId = batchId,
                localFilePath = stagedFile.absolutePath,
                originalFileName = videoMeta.displayName,
                fileSizeBytes = actualSize,
                mimeType = videoMeta.mimeType,
                durationMs = videoMeta.durationMs,
                title = title.trim(),
                description = description.trim(),
                tagsCsv = tagsCsv.trim(),
                privacyStatus = effectivePrivacy,
                categoryId = categoryId,
                madeForKids = madeForKids,
                publishAtEpochMs = publishAtEpochMs,
                thumbnailLocalPath = stagedThumbFile?.absolutePath,
                isShort = isShort
            )

            val tasks = selectedChannels.map { channel ->
                ChannelUploadTaskEntity(
                    taskId = "${batchId}_slot_${channel.slotIndex}",
                    batchId = batchId,
                    slotIndex = channel.slotIndex,
                    channelId = channel.channelId,
                    channelTitle = channel.channelTitle,
                    channelThumbnailUrl = channel.thumbnailUrl,
                    status = UploadTaskStatus.QUEUED.name,
                    progressPercent = 0,
                    uploadedBytes = 0L,
                    totalBytes = actualSize,
                    thumbnailStatus = ThumbnailUploadStatus.NONE.name,
                    targetPlaylistId = channel.defaultPlaylistId,
                    targetPlaylistTitle = channel.defaultPlaylistTitle,
                    playlistStatus = PlaylistAttachStatus.NONE.name
                )
            }

            uploadDao.insertBatch(batch)
            uploadDao.insertTasks(tasks)

            val wifiOnly = prefs.wifiOnlyUploadFlow.first()
            enqueueUploadWorker(
                batchId = batchId,
                onlyTaskId = null,
                thumbnailOnly = false,
                wifiOnly = wifiOnly
            )
            batchId
        }
    }

    private fun stageCompressedThumbnail(uri: Uri, destination: File) {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOpts)
        }
        val reqW = 1280
        val reqH = 720
        var sample = 1
        while (boundsOpts.outWidth / sample > reqW * 2 || boundsOpts.outHeight / sample > reqH * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: error("Unable to read selected thumbnail image.")

        val scale = minOf(
            reqW.toFloat() / decoded.width.coerceAtLeast(1),
            reqH.toFloat() / decoded.height.coerceAtLeast(1),
            1f
        )
        val finalBitmap = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            ).also { if (it !== decoded) decoded.recycle() }
        } else {
            decoded
        }

        try {
            val baos = ByteArrayOutputStream()
            var quality = 90
            do {
                baos.reset()
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                quality -= 10
            } while (baos.size() > 1_800_000 && quality >= 50)

            FileOutputStream(destination).use { out ->
                out.write(baos.toByteArray())
            }
        } finally {
            finalBitmap.recycle()
        }
    }

    suspend fun retryTask(taskId: String) = withContext(Dispatchers.IO) {
        val task = uploadDao.getTaskById(taskId) ?: return@withContext
        val hasCheckpoint = !task.resumableSessionUri.isNullOrBlank()
        uploadDao.updateTaskState(
            taskId = task.taskId,
            status = UploadTaskStatus.QUEUED.name,
            progressPercent = if (hasCheckpoint) task.progressPercent else 0,
            uploadedBytes = if (hasCheckpoint) task.uploadedBytes else 0L,
            totalBytes = task.totalBytes,
            uploadedVideoId = null,
            errorMessage = null,
            thumbnailStatus = ThumbnailUploadStatus.NONE.name
        )
        val wifiOnly = prefs.wifiOnlyUploadFlow.first()
        enqueueUploadWorker(
            batchId = task.batchId,
            onlyTaskId = task.taskId,
            thumbnailOnly = false,
            wifiOnly = wifiOnly
        )
    }

    suspend fun retryThumbnailOnly(taskId: String) = withContext(Dispatchers.IO) {
        val task = uploadDao.getTaskById(taskId) ?: return@withContext
        if (task.uploadedVideoId.isNullOrBlank() || task.uploadedVideoId == "uploaded") return@withContext
        uploadDao.updateThumbnailState(
            taskId = task.taskId,
            thumbnailStatus = ThumbnailUploadStatus.NONE.name,
            errorMessage = null
        )
        val wifiOnly = prefs.wifiOnlyUploadFlow.first()
        enqueueUploadWorker(
            batchId = task.batchId,
            onlyTaskId = task.taskId,
            thumbnailOnly = true,
            wifiOnly = wifiOnly
        )
    }

    suspend fun retryPlaylistOnly(taskId: String) = withContext(Dispatchers.IO) {
        val task = uploadDao.getTaskById(taskId) ?: return@withContext
        if (task.uploadedVideoId.isNullOrBlank() || task.uploadedVideoId == "uploaded" ||
            task.targetPlaylistId.isBlank()
        ) {
            return@withContext
        }
        uploadDao.updatePlaylistState(
            taskId = task.taskId,
            playlistStatus = PlaylistAttachStatus.NONE.name,
            errorMessage = null
        )
        val wifiOnly = prefs.wifiOnlyUploadFlow.first()
        enqueueUploadWorker(
            batchId = task.batchId,
            onlyTaskId = task.taskId,
            thumbnailOnly = false,
            playlistOnly = true,
            wifiOnly = wifiOnly
        )
    }

    suspend fun cancelTask(taskId: String) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork("retry_$taskId")
        workManager.cancelUniqueWork("thumb_$taskId")
        workManager.cancelUniqueWork("playlist_$taskId")
        uploadDao.markTaskCancelled(taskId = taskId, reason = "Cancelled by user")
    }

    suspend fun cancelBatch(batchId: String) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork("upload_batch_$batchId")
        workManager.cancelUniqueWork("fb_reminder_$batchId")
        val batchWithTasks = uploadDao.getBatchWithTasks(batchId)
        batchWithTasks?.tasks?.forEach { task ->
            workManager.cancelUniqueWork("retry_${task.taskId}")
            workManager.cancelUniqueWork("thumb_${task.taskId}")
            workManager.cancelUniqueWork("playlist_${task.taskId}")
        }
        uploadDao.markBatchTasksCancelled(batchId = batchId, reason = "Cancelled by user")
    }

    suspend fun scheduleFacebookReminderForBatch(
        batchId: String,
        publishAtEpochMs: Long,
        title: String,
        description: String,
        tagsCsv: String,
        mimeType: String,
        isShort: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val batch = uploadDao.getBatchWithTasks(batchId)?.batch
                ?: error("Upload batch not found.")
            val stagedFile = File(batch.localFilePath)
            val reminderDir = File(context.filesDir, "fb_reminders").apply { mkdirs() }
            val reminderFile = File(reminderDir, "$batchId.mp4")

            // Copy to fb_reminders so MultiChannelUploadWorker cleaning staged_uploads never breaks scheduled reminders.
            if (!reminderFile.exists() || reminderFile.length() <= 0L) {
                require(stagedFile.exists() && stagedFile.length() > 0L) {
                    "Local staged video file is unavailable."
                }
                stagedFile.copyTo(reminderFile, overwrite = true)
            }
            require(reminderFile.exists() && reminderFile.length() > 0L) {
                "Local staged video file is unavailable."
            }

            val caption = FacebookShareHelper.buildFacebookCaption(
                title = title,
                description = description,
                tagsCsv = tagsCsv,
                isShortOrReel = isShort
            )
            FacebookReminderWorker.schedule(
                context = context,
                reminderId = batchId,
                publishAtEpochMs = publishAtEpochMs,
                title = title.trim().ifBlank { batch.originalFileName },
                caption = caption,
                filePath = reminderFile.absolutePath,
                mimeType = mimeType,
                isReel = isShort
            )
        }
    }

    suspend fun scheduleStandaloneFacebookReminder(
        videoMeta: PickedVideoMeta,
        publishAtEpochMs: Long,
        title: String,
        description: String,
        tagsCsv: String,
        isShort: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val reminderId = UUID.randomUUID().toString()
            val reminderDir = File(context.filesDir, "fb_reminders").apply { mkdirs() }
            val reminderFile = File(reminderDir, "$reminderId.mp4")

            context.contentResolver.openInputStream(videoMeta.uri)?.use { input ->
                FileOutputStream(reminderFile).use { output ->
                    input.copyTo(output, bufferSize = 1024 * 1024)
                }
            } ?: error("Unable to open selected video file.")

            require(reminderFile.length() > 0L) { "Selected video file is empty." }

            val cleanTitle = title.trim().ifBlank { videoMeta.displayName }
            val caption = FacebookShareHelper.buildFacebookCaption(
                title = cleanTitle,
                description = description,
                tagsCsv = tagsCsv,
                isShortOrReel = isShort
            )
            FacebookReminderWorker.schedule(
                context = context,
                reminderId = reminderId,
                publishAtEpochMs = publishAtEpochMs,
                title = cleanTitle,
                caption = caption,
                filePath = reminderFile.absolutePath,
                mimeType = videoMeta.mimeType,
                isReel = isShort
            )
            reminderId
        }
    }

    suspend fun deleteBatch(batchId: String) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork("upload_batch_$batchId")
        workManager.cancelUniqueWork("fb_reminder_$batchId")
        val batchWithTasks = uploadDao.getBatchWithTasks(batchId)
        batchWithTasks?.tasks?.forEach { task ->
            workManager.cancelUniqueWork("retry_${task.taskId}")
            workManager.cancelUniqueWork("thumb_${task.taskId}")
            workManager.cancelUniqueWork("playlist_${task.taskId}")
        }
        val batch = batchWithTasks?.batch
        if (batch != null) {
            runCatching { File(batch.localFilePath).delete() }
            batch.thumbnailLocalPath?.let { path -> runCatching { File(path).delete() } }
        }
        runCatching { File(File(context.filesDir, "fb_reminders"), "$batchId.mp4").delete() }
        uploadDao.deleteBatch(batchId)
    }

    suspend fun clearCompletedBatches() = withContext(Dispatchers.IO) {
        val inactiveBatches = uploadDao.getInactiveBatchesOnce()
        inactiveBatches.forEach { batch ->
            runCatching { File(batch.localFilePath).delete() }
            batch.thumbnailLocalPath?.let { path -> runCatching { File(path).delete() } }
        }
        uploadDao.clearCompletedBatches()
    }

    suspend fun clearAllLocalUserData() = withContext(Dispatchers.IO) {
        workManager.cancelAllWork()
        db.clearAllTables()
        runCatching { File(context.filesDir, "staged_uploads").deleteRecursively() }
        runCatching { File(context.filesDir, "fb_reminders").deleteRecursively() }
        prefs.clearAll()
    }

    private fun enqueueUploadWorker(
        batchId: String,
        onlyTaskId: String?,
        thumbnailOnly: Boolean,
        playlistOnly: Boolean = false,
        wifiOnly: Boolean
    ) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val data = if (onlyTaskId != null) {
            workDataOf(
                MultiChannelUploadWorker.KEY_BATCH_ID to batchId,
                MultiChannelUploadWorker.KEY_ONLY_TASK_ID to onlyTaskId,
                MultiChannelUploadWorker.KEY_THUMBNAIL_ONLY to thumbnailOnly,
                MultiChannelUploadWorker.KEY_PLAYLIST_ONLY to playlistOnly
            )
        } else {
            workDataOf(MultiChannelUploadWorker.KEY_BATCH_ID to batchId)
        }

        val request = OneTimeWorkRequestBuilder<MultiChannelUploadWorker>()
            .setConstraints(constraints)
            .setInputData(data)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        val uniqueName = when {
            onlyTaskId != null && thumbnailOnly -> "thumb_$onlyTaskId"
            onlyTaskId != null && playlistOnly -> "playlist_$onlyTaskId"
            onlyTaskId != null -> "retry_$onlyTaskId"
            else -> "upload_batch_$batchId"
        }
        workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
    }
}
