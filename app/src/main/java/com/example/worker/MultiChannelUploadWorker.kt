package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.auth.YouTubeAuthManager
import com.example.data.local.AppDatabase
import com.example.data.local.ChannelEntity
import com.example.data.local.PlaylistAttachStatus
import com.example.data.local.ThumbnailUploadStatus
import com.example.data.local.UploadTaskStatus
import com.example.data.network.YouTubeApiClient
import com.example.data.network.YouTubeApiException
import com.example.ui.util.formatIso8601Utc
import com.example.util.UploadMetadataBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class MultiChannelUploadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val database = AppDatabase.getInstance(appContext)
    private val channelDao = database.channelDao()
    private val uploadDao = database.uploadDao()
    private val apiClient = YouTubeApiClient()
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    override suspend fun doWork(): Result {
        val batchId = inputData.getString(KEY_BATCH_ID) ?: return Result.failure()
        val onlyTaskId = inputData.getString(KEY_ONLY_TASK_ID)
        val thumbnailOnly = inputData.getBoolean(KEY_THUMBNAIL_ONLY, false)
        val playlistOnly = inputData.getBoolean(KEY_PLAYLIST_ONLY, false)

        val batchWithTasks = uploadDao.getBatchWithTasks(batchId) ?: return Result.failure()
        val batch = batchWithTasks.batch
        val videoFile = File(batch.localFilePath)
        val thumbnailFile = batch.thumbnailLocalPath?.takeIf { it.isNotBlank() }?.let { File(it) }

        val targetTasks = batchWithTasks.tasks.filter { task ->
            if (onlyTaskId != null) {
                task.taskId == onlyTaskId
            } else {
                task.status == UploadTaskStatus.QUEUED.name ||
                    task.status == UploadTaskStatus.INITIALIZING.name ||
                    task.status == UploadTaskStatus.UPLOADING.name
            }
        }

        if (targetTasks.isEmpty()) {
            return Result.success()
        }

        val notificationId = batchId.hashCode()
        val channelProgress = ConcurrentHashMap<String, Int>()
        targetTasks.forEach { channelProgress[it.taskId] = 0 }
        val lastForegroundUpdateMs = AtomicLong(0L)

        setForeground(
            createForegroundInfo(
                notificationId = notificationId,
                contentText = applicationContext.getString(R.string.upload_notification_title) +
                    " (${targetTasks.size})"
            )
        )

        val baseTags = batch.tagsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        coroutineScope {
            targetTasks.map { task ->
                async(Dispatchers.IO) {
                    val channel = channelDao.getChannelBySlot(task.slotIndex)
                    if (channel == null) {
                        when {
                            thumbnailOnly -> {
                                uploadDao.updateThumbnailState(
                                    taskId = task.taskId,
                                    thumbnailStatus = ThumbnailUploadStatus.FAILED.name,
                                    errorMessage = "Channel slot ${task.slotIndex} is no longer connected."
                                )
                            }
                            playlistOnly -> {
                                uploadDao.updatePlaylistState(
                                    taskId = task.taskId,
                                    playlistStatus = PlaylistAttachStatus.FAILED.name,
                                    errorMessage = "Channel slot ${task.slotIndex} is no longer connected."
                                )
                            }
                            else -> {
                                uploadDao.updateTaskState(
                                    taskId = task.taskId,
                                    status = UploadTaskStatus.FAILED.name,
                                    progressPercent = 0,
                                    uploadedBytes = 0L,
                                    totalBytes = batch.fileSizeBytes,
                                    uploadedVideoId = null,
                                    errorMessage = "Channel slot ${task.slotIndex} is no longer connected."
                                )
                            }
                        }
                        return@async
                    }

                    var activeToken = resolveFreshAccessToken(channel)

                    if (thumbnailOnly) {
                        val videoId = task.uploadedVideoId
                        if (videoId.isNullOrBlank() || videoId == "uploaded" ||
                            thumbnailFile == null || !thumbnailFile.exists() || thumbnailFile.length() <= 0L
                        ) {
                            uploadDao.updateThumbnailState(
                                taskId = task.taskId,
                                thumbnailStatus = ThumbnailUploadStatus.FAILED.name,
                                errorMessage = "Thumbnail file is missing or video ID unavailable."
                            )
                            return@async
                        }
                        val (_, thumbResult) = withTokenRetry(channel, activeToken) { token ->
                            apiClient.uploadThumbnail(
                                accessToken = token,
                                videoId = videoId,
                                thumbnailFile = thumbnailFile
                            )
                        }
                        thumbResult.fold(
                            onSuccess = {
                                uploadDao.updateThumbnailState(
                                    taskId = task.taskId,
                                    thumbnailStatus = ThumbnailUploadStatus.APPLIED.name,
                                    errorMessage = null
                                )
                            },
                            onFailure = { err ->
                                uploadDao.updateThumbnailState(
                                    taskId = task.taskId,
                                    thumbnailStatus = ThumbnailUploadStatus.FAILED.name,
                                    errorMessage = "Thumbnail not applied: " +
                                        (err.message ?: "verify YouTube channel")
                                )
                            }
                        )
                        return@async
                    }

                    if (playlistOnly) {
                        val videoId = task.uploadedVideoId
                        if (videoId.isNullOrBlank() || videoId == "uploaded" || task.targetPlaylistId.isBlank()) {
                            uploadDao.updatePlaylistState(
                                taskId = task.taskId,
                                playlistStatus = PlaylistAttachStatus.FAILED.name,
                                errorMessage = "Video ID or playlist ID is unavailable."
                            )
                            return@async
                        }
                        val (_, playlistResult) = withTokenRetry(channel, activeToken) { token ->
                            apiClient.addVideoToPlaylist(
                                accessToken = token,
                                playlistId = task.targetPlaylistId,
                                videoId = videoId
                            )
                        }
                        playlistResult.fold(
                            onSuccess = {
                                uploadDao.updatePlaylistState(
                                    taskId = task.taskId,
                                    playlistStatus = PlaylistAttachStatus.APPLIED.name,
                                    errorMessage = null
                                )
                            },
                            onFailure = { err ->
                                uploadDao.updatePlaylistState(
                                    taskId = task.taskId,
                                    playlistStatus = PlaylistAttachStatus.FAILED.name,
                                    errorMessage = formatPlaylistFailureWarning(task.targetPlaylistTitle, err)
                                )
                            }
                        )
                        return@async
                    }

                    if (!videoFile.exists() || videoFile.length() <= 0L) {
                        uploadDao.updateTaskState(
                            taskId = task.taskId,
                            status = UploadTaskStatus.FAILED.name,
                            progressPercent = 0,
                            uploadedBytes = 0L,
                            totalBytes = batch.fileSizeBytes,
                            uploadedVideoId = null,
                            errorMessage = "Local staged video file is missing. Please pick the video again."
                        )
                        return@async
                    }

                    val hasResumeUri = !task.resumableSessionUri.isNullOrBlank()
                    val initialPct = if (hasResumeUri) task.progressPercent else 0
                    val initialBytes = if (hasResumeUri) task.uploadedBytes else 0L
                    channelProgress[task.taskId] = initialPct

                    uploadDao.updateTaskState(
                        taskId = task.taskId,
                        status = UploadTaskStatus.INITIALIZING.name,
                        progressPercent = initialPct,
                        uploadedBytes = initialBytes,
                        totalBytes = batch.fileSizeBytes,
                        uploadedVideoId = null,
                        errorMessage = null,
                        thumbnailStatus = ThumbnailUploadStatus.NONE.name
                    )

                    val built = UploadMetadataBuilder.buildChannelMetadata(
                        baseTitle = batch.title,
                        baseDescription = batch.description,
                        baseTags = baseTags,
                        isShort = batch.isShort,
                        customSuffix = channel.customTagSuffix
                    )
                    val effectiveTitle = built.title
                    val effectiveDescription = built.description
                    val effectiveTags = built.tags

                    val publishAtIso = batch.publishAtEpochMs?.let { epoch ->
                        if (epoch > System.currentTimeMillis()) formatIso8601Utc(epoch) else null
                    }
                    var lastReportTime = 0L
                    var lastReportedPercent = initialPct
                    var latestUploadedBytes = initialBytes
                    val (tokenAfterUpload, result) = withTokenRetry(channel, activeToken) { token ->
                        apiClient.uploadVideoResumable(
                            accessToken = token,
                            videoFile = videoFile,
                            mimeType = batch.mimeType,
                            title = effectiveTitle,
                            description = effectiveDescription,
                            tags = effectiveTags,
                            categoryId = batch.categoryId,
                            privacyStatus = batch.privacyStatus,
                            madeForKids = batch.madeForKids,
                            publishAt = publishAtIso,
                            existingSessionUri = uploadDao.getTaskById(task.taskId)?.resumableSessionUri
                                ?: task.resumableSessionUri,
                            onSessionCreated = { sessionUri ->
                                uploadDao.updateSessionUri(task.taskId, sessionUri)
                            },
                            shouldCancel = {
                                uploadDao.getTaskById(task.taskId)?.status == UploadTaskStatus.CANCELLED.name
                            },
                            onProgress = { uploadedBytes, totalBytes, percent ->
                                latestUploadedBytes = uploadedBytes
                                val now = System.currentTimeMillis()
                                val shouldPersist = percent == 100 ||
                                    (now - lastReportTime >= 900L && percent != lastReportedPercent)
                                if (shouldPersist) {
                                    lastReportTime = now
                                    lastReportedPercent = percent
                                    channelProgress[task.taskId] = percent
                                    val currentStatus = uploadDao.getTaskById(task.taskId)?.status
                                    if (currentStatus != UploadTaskStatus.CANCELLED.name) {
                                        uploadDao.updateTaskState(
                                            taskId = task.taskId,
                                            status = UploadTaskStatus.UPLOADING.name,
                                            progressPercent = percent,
                                            uploadedBytes = uploadedBytes,
                                            totalBytes = totalBytes,
                                            uploadedVideoId = null,
                                            errorMessage = null,
                                            thumbnailStatus = ThumbnailUploadStatus.NONE.name
                                        )
                                    }
                                    val prevNotif = lastForegroundUpdateMs.get()
                                    if (percent == 100 || (now - prevNotif >= 1000L && lastForegroundUpdateMs.compareAndSet(prevNotif, now))) {
                                        val avgPercent = if (channelProgress.isNotEmpty()) {
                                            channelProgress.values.sum() / channelProgress.size
                                        } else {
                                            percent
                                        }
                                        setForeground(
                                            createForegroundInfo(
                                                notificationId = notificationId,
                                                contentText = "${targetTasks.size} channels • $avgPercent%",
                                                progress = avgPercent
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    }
                    activeToken = tokenAfterUpload

                    result.fold(
                        onSuccess = { videoId ->
                            var thumbnailWarning: String? = null
                            var thumbStatus = ThumbnailUploadStatus.NONE.name
                            if (videoId != "uploaded" &&
                                thumbnailFile != null &&
                                thumbnailFile.exists() &&
                                thumbnailFile.length() > 0L
                            ) {
                                val (tokenAfterThumb, thumbResult) = withTokenRetry(channel, activeToken) { token ->
                                    apiClient.uploadThumbnail(
                                        accessToken = token,
                                        videoId = videoId,
                                        thumbnailFile = thumbnailFile
                                    )
                                }
                                activeToken = tokenAfterThumb
                                if (thumbResult.isSuccess) {
                                    thumbStatus = ThumbnailUploadStatus.APPLIED.name
                                } else {
                                    thumbStatus = ThumbnailUploadStatus.FAILED.name
                                    thumbnailWarning = "Thumbnail not applied: " +
                                        (thumbResult.exceptionOrNull()?.message ?: "verify YouTube channel")
                                }
                            }
                            var playlistStatus = PlaylistAttachStatus.NONE.name
                            var playlistWarning: String? = null
                            if (videoId != "uploaded" && task.targetPlaylistId.isNotBlank()) {
                                val (tokenAfterPlaylist, playlistResult) = withTokenRetry(channel, activeToken) { token ->
                                    apiClient.addVideoToPlaylist(
                                        accessToken = token,
                                        playlistId = task.targetPlaylistId,
                                        videoId = videoId
                                    )
                                }
                                activeToken = tokenAfterPlaylist
                                if (playlistResult.isSuccess) {
                                    playlistStatus = PlaylistAttachStatus.APPLIED.name
                                } else {
                                    playlistStatus = PlaylistAttachStatus.FAILED.name
                                    playlistWarning = formatPlaylistFailureWarning(
                                        task.targetPlaylistTitle,
                                        playlistResult.exceptionOrNull()
                                    )
                                }
                            }
                            val combinedWarning = listOfNotNull(thumbnailWarning, playlistWarning)
                                .joinToString(" • ")
                                .ifBlank { null }
                            channelProgress[task.taskId] = 100
                            uploadDao.updateSessionUri(task.taskId, null)
                            uploadDao.updateTaskState(
                                taskId = task.taskId,
                                status = UploadTaskStatus.COMPLETED.name,
                                progressPercent = 100,
                                uploadedBytes = batch.fileSizeBytes,
                                totalBytes = batch.fileSizeBytes,
                                uploadedVideoId = videoId,
                                errorMessage = combinedWarning,
                                thumbnailStatus = thumbStatus,
                                playlistStatus = playlistStatus
                            )
                        },
                        onFailure = { err ->
                            val isCancelled = err is YouTubeApiException && err.httpCode == 499 ||
                                uploadDao.getTaskById(task.taskId)?.status == UploadTaskStatus.CANCELLED.name
                            val savedPct = channelProgress[task.taskId] ?: initialPct
                            uploadDao.updateTaskState(
                                taskId = task.taskId,
                                status = if (isCancelled) UploadTaskStatus.CANCELLED.name else UploadTaskStatus.FAILED.name,
                                progressPercent = savedPct,
                                uploadedBytes = latestUploadedBytes,
                                totalBytes = batch.fileSizeBytes,
                                uploadedVideoId = null,
                                errorMessage = if (isCancelled) "Cancelled by user" else (err.message ?: "Upload failed"),
                                thumbnailStatus = ThumbnailUploadStatus.NONE.name
                            )
                        }
                    )
                }
            }.awaitAll()
        }

        // Clean up staged files only once safe (keep thumbnail file if any channel needs Thumbnail Retry)
        val updatedBatch = uploadDao.getBatchWithTasks(batchId)
        if (updatedBatch != null) {
            val allVideosCompleted = updatedBatch.tasks.all { it.status == UploadTaskStatus.COMPLETED.name }
            val anyThumbFailed = updatedBatch.tasks.any { it.thumbnailStatus == ThumbnailUploadStatus.FAILED.name }
            if (allVideosCompleted) {
                runCatching { if (videoFile.exists()) videoFile.delete() }
                if (!anyThumbFailed) {
                    runCatching { if (thumbnailFile != null && thumbnailFile.exists()) thumbnailFile.delete() }
                }
            }
            postCompletionNotification(
                batchId = batchId,
                batchTitle = updatedBatch.batch.title,
                completedCount = updatedBatch.tasks.count { it.status == UploadTaskStatus.COMPLETED.name },
                failedCount = updatedBatch.tasks.count { it.status == UploadTaskStatus.FAILED.name },
                totalCount = updatedBatch.tasks.size
            )
        }

        return Result.success()
    }

    private suspend fun resolveFreshAccessToken(channel: ChannelEntity): String {
        var activeToken = channel.accessToken
        val ageMs = System.currentTimeMillis() - channel.tokenAcquiredAt
        if (ageMs > 45 * 60 * 1000L) {
            forceRefreshAccessToken(channel)?.let { activeToken = it }
        }
        return activeToken
    }

    private suspend fun forceRefreshAccessToken(channel: ChannelEntity): String? {
        val refreshed = YouTubeAuthManager.trySilentTokenRefresh(
            applicationContext,
            channel.accountEmail
        )
        if (!refreshed.isNullOrBlank()) {
            channelDao.updateToken(
                slotIndex = channel.slotIndex,
                token = refreshed,
                acquiredAt = System.currentTimeMillis()
            )
            return refreshed
        }
        return null
    }

    private suspend fun <T> withTokenRetry(
        channel: ChannelEntity,
        initialToken: String,
        block: suspend (token: String) -> kotlin.Result<T>
    ): Pair<String, kotlin.Result<T>> {
        var currentToken = initialToken
        var result = block(currentToken)
        val err = result.exceptionOrNull()
        if (err is YouTubeApiException && err.httpCode == 401) {
            val refreshed = forceRefreshAccessToken(channel)
            if (!refreshed.isNullOrBlank() && refreshed != currentToken) {
                currentToken = refreshed
                result = block(currentToken)
            }
        }
        return currentToken to result
    }

    private fun postCompletionNotification(
        batchId: String,
        batchTitle: String,
        completedCount: Int,
        failedCount: Int,
        totalCount: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val channelId = applicationContext.getString(R.string.upload_notification_channel_id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                applicationContext.getString(R.string.upload_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            batchId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summaryTitle = if (failedCount == 0 && completedCount == totalCount) {
            "Broadcast Complete ($completedCount/$totalCount)"
        } else {
            "Broadcast Finished ($completedCount/$totalCount ok, $failedCount failed)"
        }

        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(summaryTitle)
            .setContentText(batchTitle.take(80))
            .setSmallIcon(
                if (failedCount == 0) android.R.drawable.stat_sys_upload_done
                else android.R.drawable.stat_notify_error
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            notificationManager.notify(batchId.hashCode() + 1000, notif)
        }
    }

    private fun createForegroundInfo(
        notificationId: Int,
        contentText: String,
        progress: Int? = null
    ): ForegroundInfo {
        val channelId = applicationContext.getString(R.string.upload_notification_channel_id)
        val title = applicationContext.getString(R.string.upload_notification_title)
        val cancelLabel = applicationContext.getString(R.string.upload_notification_cancel)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                applicationContext.getString(R.string.upload_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }

        val cancelIntent = WorkManager.getInstance(applicationContext)
            .createCancelPendingIntent(id)

        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setTicker(title)
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_delete, cancelLabel, cancelIntent)

        if (progress != null) {
            builder.setProgress(100, progress.coerceIn(0, 100), false)
        } else {
            builder.setProgress(100, 0, true)
        }

        val notification = builder.build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun formatPlaylistFailureWarning(playlistTitle: String, err: Throwable?): String {
        val label = playlistTitle.ifBlank { "playlist" }
        val isScopeIssue = err is YouTubeApiException && (err.httpCode == 401 || err.httpCode == 403)
        return if (isScopeIssue) {
            "Playlist \"$label\" not added — tap Re-auth on this channel in Channels tab for playlist permission."
        } else {
            "Playlist \"$label\" not added: ${err?.message ?: "retry in Queue"}"
        }
    }

    companion object {
        const val KEY_BATCH_ID = "key_batch_id"
        const val KEY_ONLY_TASK_ID = "key_only_task_id"
        const val KEY_THUMBNAIL_ONLY = "key_thumbnail_only"
        const val KEY_PLAYLIST_ONLY = "key_playlist_only"
    }
}
