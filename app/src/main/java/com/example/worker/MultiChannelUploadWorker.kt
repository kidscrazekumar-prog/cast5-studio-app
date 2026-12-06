package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.auth.YouTubeAuthManager
import com.example.data.local.AppDatabase
import com.example.data.local.UploadTaskStatus
import com.example.data.network.YouTubeApiClient
import com.example.ui.util.formatIso8601Utc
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

        val tags = batch.tagsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        coroutineScope {
            targetTasks.map { task ->
                async(Dispatchers.IO) {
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

                    val channel = channelDao.getChannelBySlot(task.slotIndex)
                    if (channel == null) {
                        uploadDao.updateTaskState(
                            taskId = task.taskId,
                            status = UploadTaskStatus.FAILED.name,
                            progressPercent = 0,
                            uploadedBytes = 0L,
                            totalBytes = batch.fileSizeBytes,
                            uploadedVideoId = null,
                            errorMessage = "Channel slot ${task.slotIndex} is no longer connected."
                        )
                        return@async
                    }

                    uploadDao.updateTaskState(
                        taskId = task.taskId,
                        status = UploadTaskStatus.INITIALIZING.name,
                        progressPercent = 0,
                        uploadedBytes = 0L,
                        totalBytes = batch.fileSizeBytes,
                        uploadedVideoId = null,
                        errorMessage = null
                    )

                    var activeToken = channel.accessToken
                    val ageMs = System.currentTimeMillis() - channel.tokenAcquiredAt
                    if (ageMs > 45 * 60 * 1000L) {
                        val refreshed = YouTubeAuthManager.trySilentTokenRefresh(
                            applicationContext,
                            channel.accountEmail
                        )
                        if (!refreshed.isNullOrBlank()) {
                            activeToken = refreshed
                            channelDao.updateToken(
                                slotIndex = channel.slotIndex,
                                token = refreshed,
                                acquiredAt = System.currentTimeMillis()
                            )
                        }
                    }

                    val publishAtIso = batch.publishAtEpochMs?.let { epoch ->
                        if (epoch > System.currentTimeMillis()) formatIso8601Utc(epoch) else null
                    }
                    var lastReportTime = 0L
                    var lastReportedPercent = -1
                    val result = apiClient.uploadVideoResumable(
                        accessToken = activeToken,
                        videoFile = videoFile,
                        mimeType = batch.mimeType,
                        title = batch.title,
                        description = batch.description,
                        tags = tags,
                        categoryId = batch.categoryId,
                        privacyStatus = batch.privacyStatus,
                        madeForKids = batch.madeForKids,
                        publishAt = publishAtIso,
                        onProgress = { uploadedBytes, totalBytes, percent ->
                            val now = System.currentTimeMillis()
                            val shouldPersist = percent == 100 ||
                                (now - lastReportTime >= 900L && percent != lastReportedPercent)
                            if (shouldPersist) {
                                lastReportTime = now
                                lastReportedPercent = percent
                                channelProgress[task.taskId] = percent
                                uploadDao.updateTaskState(
                                    taskId = task.taskId,
                                    status = UploadTaskStatus.UPLOADING.name,
                                    progressPercent = percent,
                                    uploadedBytes = uploadedBytes,
                                    totalBytes = totalBytes,
                                    uploadedVideoId = null,
                                    errorMessage = null
                                )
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

                    result.fold(
                        onSuccess = { videoId ->
                            var thumbnailWarning: String? = null
                            if (videoId != "uploaded" &&
                                thumbnailFile != null &&
                                thumbnailFile.exists() &&
                                thumbnailFile.length() > 0L
                            ) {
                                val thumbResult = apiClient.uploadThumbnail(
                                    accessToken = activeToken,
                                    videoId = videoId,
                                    thumbnailFile = thumbnailFile
                                )
                                if (thumbResult.isFailure) {
                                    thumbnailWarning = "Thumbnail not applied: " +
                                        (thumbResult.exceptionOrNull()?.message ?: "verify YouTube channel")
                                }
                            }
                            channelProgress[task.taskId] = 100
                            uploadDao.updateTaskState(
                                taskId = task.taskId,
                                status = UploadTaskStatus.COMPLETED.name,
                                progressPercent = 100,
                                uploadedBytes = batch.fileSizeBytes,
                                totalBytes = batch.fileSizeBytes,
                                uploadedVideoId = videoId,
                                errorMessage = thumbnailWarning
                            )
                        },
                        onFailure = { err ->
                            uploadDao.updateTaskState(
                                taskId = task.taskId,
                                status = UploadTaskStatus.FAILED.name,
                                progressPercent = channelProgress[task.taskId] ?: 0,
                                uploadedBytes = 0L,
                                totalBytes = batch.fileSizeBytes,
                                uploadedVideoId = null,
                                errorMessage = err.message ?: "Upload failed"
                            )
                        }
                    )
                }
            }.awaitAll()
        }

        // Clean up temp video & thumbnail files only if all tasks in this batch succeeded
        val updatedBatch = uploadDao.getBatchWithTasks(batchId)
        if (updatedBatch != null && updatedBatch.tasks.all { it.status == UploadTaskStatus.COMPLETED.name }) {
            runCatching {
                if (videoFile.exists()) videoFile.delete()
                if (thumbnailFile != null && thumbnailFile.exists()) thumbnailFile.delete()
            }
        }

        return Result.success()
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

    companion object {
        const val KEY_BATCH_ID = "key_batch_id"
        const val KEY_ONLY_TASK_ID = "key_only_task_id"
    }
}
