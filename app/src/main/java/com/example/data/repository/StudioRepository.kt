package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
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
import com.example.data.local.PreferencesManager
import com.example.data.local.UploadBatchEntity
import com.example.data.local.UploadBatchWithTasks
import com.example.data.local.UploadTaskStatus
import com.example.worker.MultiChannelUploadWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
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
    val durationMs: Long
)

@Immutable
data class PickedThumbnailMeta(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long
)

class StudioRepository(
    private val context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context),
    private val prefs: PreferencesManager = PreferencesManager(context),
    private val channelRepository: ChannelRepository = ChannelRepository(context, db.channelDao())
) {
    private val channelDao = db.channelDao()
    private val uploadDao = db.uploadDao()
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    val channelsFlow: Flow<List<ChannelEntity>> = channelDao.observeAllChannels()
    val batchesFlow: Flow<List<UploadBatchWithTasks>> = uploadDao.observeBatchesWithTasks()
    val languageFlow: Flow<AppLanguage> = prefs.languageFlow
    val defaultPrivacyFlow: Flow<String> = prefs.defaultPrivacyFlow

    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)

    suspend fun setDefaultPrivacy(privacy: String) = prefs.setDefaultPrivacy(privacy)

    suspend fun linkChannelWithToken(
        slotIndex: Int,
        accountEmail: String,
        accessToken: String,
        connectionMethod: String
    ) = channelRepository.linkChannelWithToken(slotIndex, accountEmail, accessToken, connectionMethod)

    suspend fun setChannelEnabled(slotIndex: Int, enabled: Boolean) {
        channelRepository.setChannelEnabled(slotIndex, enabled)
    }

    suspend fun removeChannel(slotIndex: Int) {
        channelRepository.disconnectChannel(slotIndex)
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
            runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                retriever.release()
            }
            PickedVideoMeta(
                uri = uri,
                displayName = name,
                sizeBytes = size,
                mimeType = mime,
                durationMs = durationMs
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
            PickedThumbnailMeta(uri = uri, displayName = name, sizeBytes = size)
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
        publishAtEpochMs: Long? = null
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
                thumbnailLocalPath = stagedThumbFile?.absolutePath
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
                    totalBytes = actualSize
                )
            }

            uploadDao.insertBatch(batch)
            uploadDao.insertTasks(tasks)

            enqueueUploadWorker(batchId = batchId, onlyTaskId = null)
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
        uploadDao.updateTaskState(
            taskId = task.taskId,
            status = UploadTaskStatus.QUEUED.name,
            progressPercent = 0,
            uploadedBytes = 0L,
            totalBytes = task.totalBytes,
            uploadedVideoId = null,
            errorMessage = null
        )
        enqueueUploadWorker(batchId = task.batchId, onlyTaskId = task.taskId)
    }

    suspend fun deleteBatch(batchId: String) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork("upload_batch_$batchId")
        val batch = uploadDao.getBatchWithTasks(batchId)?.batch
        if (batch != null) {
            runCatching { File(batch.localFilePath).delete() }
            batch.thumbnailLocalPath?.let { path -> runCatching { File(path).delete() } }
        }
        uploadDao.deleteBatch(batchId)
    }

    suspend fun clearCompletedBatches() = withContext(Dispatchers.IO) {
        uploadDao.clearCompletedBatches()
    }

    suspend fun clearAllLocalUserData() = withContext(Dispatchers.IO) {
        workManager.cancelAllWork()
        db.clearAllTables()
        runCatching { File(context.filesDir, "staged_uploads").deleteRecursively() }
        prefs.clearAll()
    }

    private fun enqueueUploadWorker(batchId: String, onlyTaskId: String?) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val data = if (onlyTaskId != null) {
            workDataOf(
                MultiChannelUploadWorker.KEY_BATCH_ID to batchId,
                MultiChannelUploadWorker.KEY_ONLY_TASK_ID to onlyTaskId
            )
        } else {
            workDataOf(MultiChannelUploadWorker.KEY_BATCH_ID to batchId)
        }

        val request = OneTimeWorkRequestBuilder<MultiChannelUploadWorker>()
            .setConstraints(constraints)
            .setInputData(data)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        val uniqueName = if (onlyTaskId != null) "retry_$onlyTaskId" else "upload_batch_$batchId"
        workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
    }
}
