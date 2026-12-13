package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.appContainer
import com.example.data.local.AppLanguage
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.concurrent.TimeUnit

class FacebookReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getString(KEY_REMINDER_ID) ?: return Result.failure()
        val title = inputData.getString(KEY_TITLE).orEmpty()
        val caption = inputData.getString(KEY_CAPTION).orEmpty()
        val filePath = inputData.getString(KEY_FILE_PATH).orEmpty()
        val mimeType = inputData.getString(KEY_MIME_TYPE).orEmpty().ifBlank { "video/mp4" }
        val isReel = inputData.getBoolean(KEY_IS_REEL, false)

        if (filePath.isBlank() || !File(filePath).exists()) {
            return Result.failure()
        }

        val language = runCatching {
            applicationContext.appContainer().preferencesManager.languageFlow.first()
        }.getOrDefault(AppLanguage.HINDI)
        val hi = language == AppLanguage.HINDI

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(nm)

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            action = ACTION_FB_SHARE_REMINDER
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_FB_FILE_PATH, filePath)
            putExtra(EXTRA_FB_CAPTION, caption)
            putExtra(EXTRA_FB_MIME_TYPE, mimeType)
            putExtra(EXTRA_FB_IS_REEL, isReel)
            putExtra(EXTRA_FB_TITLE, title)
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            reminderId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifTitle = if (hi) {
            if (isReel) "Facebook Reel पोस्ट करने का समय" else "Facebook पर वीडियो पोस्ट करने का समय"
        } else {
            if (isReel) "Time to Post Facebook Reel" else "Time to Share Video on Facebook"
        }
        val notifBody = if (hi) {
            "टैप करें — \"$title\" सीधे Facebook में खुल जाएगा।"
        } else {
            "Tap to open \"$title\" directly in Facebook."
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .setContentTitle(notifTitle)
            .setContentText(notifBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notifBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(reminderId.hashCode(), notification)
        return Result.success()
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            nm.getNotificationChannel(CHANNEL_ID) == null
        ) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Facebook Scheduled Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminds you at your scheduled time to publish videos & Reels on Facebook"
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "cast5_fb_reminders"
        const val ACTION_FB_SHARE_REMINDER = "com.example.action.FB_SHARE_REMINDER"
        const val EXTRA_FB_FILE_PATH = "extra_fb_file_path"
        const val EXTRA_FB_CAPTION = "extra_fb_caption"
        const val EXTRA_FB_MIME_TYPE = "extra_fb_mime_type"
        const val EXTRA_FB_IS_REEL = "extra_fb_is_reel"
        const val EXTRA_FB_TITLE = "extra_fb_title"

        private const val KEY_REMINDER_ID = "key_reminder_id"
        private const val KEY_TITLE = "key_title"
        private const val KEY_CAPTION = "key_caption"
        private const val KEY_FILE_PATH = "key_file_path"
        private const val KEY_MIME_TYPE = "key_mime_type"
        private const val KEY_IS_REEL = "key_is_reel"

        fun schedule(
            context: Context,
            reminderId: String,
            publishAtEpochMs: Long,
            title: String,
            caption: String,
            filePath: String,
            mimeType: String,
            isReel: Boolean
        ) {
            val delayMs = (publishAtEpochMs - System.currentTimeMillis()).coerceAtLeast(5_000L)
            val request = OneTimeWorkRequestBuilder<FacebookReminderWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        KEY_REMINDER_ID to reminderId,
                        KEY_TITLE to title,
                        KEY_CAPTION to caption,
                        KEY_FILE_PATH to filePath,
                        KEY_MIME_TYPE to mimeType,
                        KEY_IS_REEL to isReel
                    )
                )
                .addTag("fb_reminder_$reminderId")
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "fb_reminder_$reminderId",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
