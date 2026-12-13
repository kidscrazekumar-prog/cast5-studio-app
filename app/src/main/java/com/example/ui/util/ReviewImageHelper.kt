package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.remote.KaizenReview
import com.example.ui.model.StudioText
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ReviewImageHelper {
    const val MAX_REVIEW_IMAGE_BASE64_LENGTH = 260_000
    const val FIRESTORE_REVIEW_IMAGE_LIMIT = 280_000
    private const val MAX_INITIAL_DIM_PX = 720
    private const val FALLBACK_DIM_PX = 480

    fun computeInSampleSize(rawWidth: Int, rawHeight: Int, maxDimPx: Int): Int {
        if (rawWidth <= 0 || rawHeight <= 0 || maxDimPx <= 0) return 1
        var inSampleSize = 1
        val maxSide = maxOf(rawWidth, rawHeight)
        while ((maxSide / inSampleSize) > maxDimPx * 2) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun scaleDimensionsToMax(rawWidth: Int, rawHeight: Int, maxDimPx: Int): Pair<Int, Int> {
        if (rawWidth <= 0 || rawHeight <= 0 || maxDimPx <= 0) return 1 to 1
        val maxSide = maxOf(rawWidth, rawHeight)
        if (maxSide <= maxDimPx) return rawWidth to rawHeight
        val ratio = maxDimPx.toFloat() / maxSide.toFloat()
        val targetW = (rawWidth * ratio).toInt().coerceAtLeast(1)
        val targetH = (rawHeight * ratio).toInt().coerceAtLeast(1)
        return targetW to targetH
    }

    fun formatShareableReviewText(review: KaizenReview, text: StudioText): String {
        return buildString {
            appendLine(text.reviewShareHeader)
            appendLine("${text.kaizenByLine(review.reviewerName)} • ${text.kaizenPillarLabelFor(review.pillar)}")
            appendLine()
            appendLine(review.proposedImprovement.trim())
            if (review.currentIssue.isNotBlank()) {
                appendLine()
                appendLine("${text.reviewShareIssuePrefix}: ${review.currentIssue.trim()}")
            }
            if (review.expectedBenefit.isNotBlank()) {
                appendLine("${text.reviewShareBenefitPrefix}: ${review.expectedBenefit.trim()}")
            }
        }.trim()
    }

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Unable to open selected image.")

            require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                "Selected file is not a valid image."
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_INITIAL_DIM_PX)
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Unable to decode selected image.")

            try {
                compressBitmapWithinLimit(decoded)
            } finally {
                if (!decoded.isRecycled) decoded.recycle()
            }
        }
    }

    private fun compressBitmapWithinLimit(source: Bitmap): String {
        val (w1, h1) = scaleDimensionsToMax(source.width, source.height, MAX_INITIAL_DIM_PX)
        val primary = if (w1 != source.width || h1 != source.height) {
            Bitmap.createScaledBitmap(source, w1, h1, true)
        } else {
            source
        }

        try {
            for (quality in listOf(82, 68, 54, 40)) {
                val encoded = encodeJpegBase64(primary, quality)
                if (encoded.length <= MAX_REVIEW_IMAGE_BASE64_LENGTH) {
                    return encoded
                }
            }
        } finally {
            if (primary !== source && !primary.isRecycled) primary.recycle()
        }

        val (w2, h2) = scaleDimensionsToMax(source.width, source.height, FALLBACK_DIM_PX)
        val compact = Bitmap.createScaledBitmap(source, w2, h2, true)
        return try {
            for (quality in listOf(50, 35, 25)) {
                val encoded = encodeJpegBase64(compact, quality)
                if (encoded.length <= MAX_REVIEW_IMAGE_BASE64_LENGTH) {
                    return encoded
                }
            }
            error("Image size exceeds Firestore limit even after compression.")
        } finally {
            if (compact !== source && !compact.isRecycled) compact.recycle()
        }
    }

    private fun encodeJpegBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeBase64ToBytes(imageBase64: String): ByteArray? {
        if (imageBase64.isBlank()) return null
        return runCatching {
            Base64.decode(imageBase64, Base64.DEFAULT)
        }.getOrNull()
    }

    fun decodeBase64ToBitmap(imageBase64: String): Bitmap? {
        val bytes = decodeBase64ToBytes(imageBase64) ?: return null
        return runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun shareReview(context: Context, review: KaizenReview, text: StudioText): Boolean {
        val shareText = formatShareableReviewText(review, text)
        val imageBytes = decodeBase64ToBytes(review.imageBase64)

        return runCatching {
            val intent = if (imageBytes != null && imageBytes.isNotEmpty()) {
                val shareDir = File(context.filesDir, "review_shares").apply { mkdirs() }
                val safeId = review.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "").ifBlank { "shared" }
                val outFile = File(shareDir, "review_$safeId.jpg")
                outFile.writeBytes(imageBytes)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, text.reviewShareChooserTitle)
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, text.reviewShareChooserTitle)
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
            }
            val chooser = Intent.createChooser(intent, text.reviewShareChooserTitle).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
