package com.example.util

import kotlin.math.abs

data class BuiltChannelMetadata(
    val title: String,
    val description: String,
    val tags: List<String>
)

object UploadMetadataBuilder {

    fun isPortraitOrSquare(width: Int, height: Int): Boolean =
        width > 0 && height > 0 && height >= width

    fun isAutoShortEligible(width: Int, height: Int, durationMs: Long): Boolean =
        isPortraitOrSquare(width, height) && durationMs in 1L..180_000L

    fun isApproximately16By9(width: Int, height: Int): Boolean =
        if (width <= 0 || height <= 0) true
        else abs((width.toFloat() / height.toFloat()) - (16f / 9f)) <= 0.25f

    fun buildChannelMetadata(
        baseTitle: String,
        baseDescription: String,
        baseTags: List<String>,
        isShort: Boolean,
        customSuffix: String
    ): BuiltChannelMetadata {
        val cleanTitle = baseTitle.trim()
        val suffix = customSuffix.trim()
        val hasShortTagAlready = cleanTitle.contains("#short", ignoreCase = true) ||
            baseDescription.contains("#short", ignoreCase = true)

        val effectiveTitle = if (isShort && !cleanTitle.contains("#short", ignoreCase = true) && cleanTitle.length <= 92) {
            "$cleanTitle #Shorts"
        } else {
            cleanTitle.take(100)
        }

        val descParts = mutableListOf<String>()
        if (baseDescription.isNotBlank()) descParts += baseDescription.trim()
        if (isShort && !hasShortTagAlready) descParts += "#Shorts"
        if (suffix.isNotBlank()) descParts += suffix
        val effectiveDescription = descParts.joinToString("\n\n").take(5000)

        val extraSuffixTags = if (suffix.isNotBlank()) {
            suffix.split(",", " ", "\n")
                .map { it.trim().removePrefix("#") }
                .filter { it.length >= 2 }
                .take(5)
        } else {
            emptyList()
        }
        val shortsTag = if (isShort) listOf("Shorts") else emptyList()
        val effectiveTags = (baseTags + shortsTag + extraSuffixTags)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        return BuiltChannelMetadata(
            title = effectiveTitle,
            description = effectiveDescription,
            tags = effectiveTags
        )
    }

    const val DAILY_YOUTUBE_QUOTA_LIMIT = 10_000
    const val VIDEO_UPLOAD_QUOTA_COST = 1_600
    const val THUMBNAIL_UPLOAD_QUOTA_COST = 50

    fun computeDailyQuotaUnits(
        videoUploadsCount: Int,
        thumbnailUploadsCount: Int
    ): Int {
        val videos = videoUploadsCount.coerceAtLeast(0)
        val thumbs = thumbnailUploadsCount.coerceAtLeast(0)
        return videos * VIDEO_UPLOAD_QUOTA_COST + thumbs * THUMBNAIL_UPLOAD_QUOTA_COST
    }

    fun parseResumableNextOffset(rangeHeader: String?, fallbackOffset: Long): Long {
        if (rangeHeader.isNullOrBlank()) return fallbackOffset
        // Format: "bytes=0-1048575"
        val dashIdx = rangeHeader.indexOf('-')
        if (dashIdx == -1) return fallbackOffset
        val endByte = rangeHeader.substring(dashIdx + 1).trim().toLongOrNull() ?: return fallbackOffset
        return (endByte + 1L).coerceAtLeast(0L)
    }
}
