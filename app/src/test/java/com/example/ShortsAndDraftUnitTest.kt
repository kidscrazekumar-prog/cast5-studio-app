package com.example

import com.example.data.local.SavedDraft
import com.example.util.UploadMetadataBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsAndDraftUnitTest {

    @Test
    fun portraitShortUnderThreeMinutesIsAutoShortEligible() {
        assertTrue(UploadMetadataBuilder.isPortraitOrSquare(1080, 1920))
        assertTrue(UploadMetadataBuilder.isAutoShortEligible(1080, 1920, 45_000L))
        assertTrue(UploadMetadataBuilder.isAutoShortEligible(1080, 1080, 180_000L))
    }

    @Test
    fun horizontalOrLongVideoIsNotAutoShortEligible() {
        assertFalse(UploadMetadataBuilder.isAutoShortEligible(1080, 1920, 200_000L))
        assertFalse(UploadMetadataBuilder.isPortraitOrSquare(1920, 1080))
        assertFalse(UploadMetadataBuilder.isAutoShortEligible(1920, 1080, 30_000L))
    }

    @Test
    fun thumbnail16By9RatioCheckWorksCorrectly() {
        assertTrue(UploadMetadataBuilder.isApproximately16By9(1280, 720))
        assertTrue(UploadMetadataBuilder.isApproximately16By9(1920, 1080))
        assertFalse(UploadMetadataBuilder.isApproximately16By9(1080, 1080))
        assertFalse(UploadMetadataBuilder.isApproximately16By9(1080, 1920))
    }

    @Test
    fun buildChannelMetadataAddsShortsAndChannelSuffixWithoutDuplicates() {
        val built = UploadMetadataBuilder.buildChannelMetadata(
            baseTitle = "Morning Tech Tip",
            baseDescription = "Quick Android trick",
            baseTags = listOf("android", "tech"),
            isShort = true,
            customSuffix = "#ChannelTwo Subscribe"
        )
        assertEquals("Morning Tech Tip #Shorts", built.title)
        assertTrue(built.description.contains("#Shorts"))
        assertTrue(built.description.contains("#ChannelTwo Subscribe"))
        assertTrue(built.tags.contains("Shorts"))
        assertTrue(built.tags.contains("ChannelTwo"))
    }

    @Test
    fun savedDraftDetectsEmptyVsPopulatedState() {
        assertFalse(SavedDraft().hasContent)
        assertTrue(SavedDraft(title = "My Short").hasContent)
        assertTrue(SavedDraft(isShortMode = true).hasContent)
    }
}
