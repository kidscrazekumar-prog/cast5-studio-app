package com.example.util

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object FacebookShareHelper {

    private val FACEBOOK_PACKAGES = listOf(
        "com.facebook.katana",
        "com.facebook.lite"
    )

    fun buildFacebookCaption(
        title: String,
        description: String,
        tagsCsv: String,
        isShortOrReel: Boolean
    ): String {
        val parts = mutableListOf<String>()
        val cleanTitle = title.trim()
        if (cleanTitle.isNotBlank()) {
            parts.add(cleanTitle)
        }
        val cleanDesc = description.trim()
        if (cleanDesc.isNotBlank()) {
            parts.add(cleanDesc.take(400))
        }
        val hashTags = tagsCsv.split(",")
            .map { it.trim().replace(" ", "") }
            .filter { it.isNotBlank() }
            .take(8)
            .map { if (it.startsWith("#")) it else "#$it" }
            .toMutableList()
        if (isShortOrReel && hashTags.none { it.equals("#Reels", ignoreCase = true) }) {
            hashTags.add(0, "#Reels")
        }
        if (hashTags.isNotEmpty()) {
            parts.add(hashTags.joinToString(" "))
        }
        return parts.joinToString("\n\n")
    }

    fun resolveShareableUri(context: Context, rawUri: Uri): Uri {
        return if (rawUri.scheme.equals("file", ignoreCase = true)) {
            val filePath = rawUri.path ?: return rawUri
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(filePath)
            )
        } else {
            rawUri
        }
    }

    fun resolveShareableFileUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun shareVideoToFacebook(
        context: Context,
        videoUri: Uri,
        mimeType: String,
        caption: String,
        chooserTitle: String
    ): Boolean {
        val shareUri = runCatching { resolveShareableUri(context, videoUri) }.getOrNull()
            ?: return false

        if (caption.isNotBlank()) {
            copyToClipboard(context, "Facebook Caption", caption)
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "video/mp4" }
            putExtra(Intent.EXTRA_STREAM, shareUri)
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption)
                putExtra(Intent.EXTRA_SUBJECT, caption.lineSequence().firstOrNull().orEmpty())
            }
            clipData = ClipData.newRawUri("Facebook Video", shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launchWithFacebookFallback(context, intent, chooserTitle)
    }

    fun shareLinkToFacebook(
        context: Context,
        url: String,
        caption: String,
        chooserTitle: String
    ): Boolean {
        val textPayload = buildString {
            if (caption.isNotBlank()) {
                append(caption.trim())
                append("\n\n")
            }
            append(url.trim())
        }
        copyToClipboard(context, "Facebook Post", textPayload)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, textPayload)
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, caption.lineSequence().firstOrNull().orEmpty())
            }
        }
        return launchWithFacebookFallback(context, intent, chooserTitle)
    }

    private fun launchWithFacebookFallback(
        context: Context,
        baseIntent: Intent,
        chooserTitle: String
    ): Boolean {
        val pm = context.packageManager
        for (pkg in FACEBOOK_PACKAGES) {
            val targeted = Intent(baseIntent).apply { setPackage(pkg) }
            if (targeted.resolveActivity(pm) != null) {
                val started = runCatching {
                    if (context !is Activity) targeted.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(targeted)
                }.isSuccess
                if (started) return true
            }
        }

        val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun copyToClipboard(context: Context, label: String, text: String) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }
}
