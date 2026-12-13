package com.example

import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelUploadTaskEntity
import com.example.util.UploadMetadataBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

class QuotaAndResumeUnitTest {

    @Test
    fun computeDailyQuotaUnitsCalculatesVideoAndThumbnailCosts() {
        assertEquals(0, UploadMetadataBuilder.computeDailyQuotaUnits(0, 0))
        assertEquals(8_250, UploadMetadataBuilder.computeDailyQuotaUnits(5, 5))
        assertEquals(0, UploadMetadataBuilder.computeDailyQuotaUnits(-2, -1))
    }

    @Test
    fun parseResumableNextOffsetParsesRangeHeaderSafely() {
        assertEquals(1_048_576L, UploadMetadataBuilder.parseResumableNextOffset("bytes=0-1048575", 0L))
        assertEquals(512_000L, UploadMetadataBuilder.parseResumableNextOffset("bytes=0-511999", 999L))
        assertEquals(2048L, UploadMetadataBuilder.parseResumableNextOffset(null, 2048L))
        assertEquals(2048L, UploadMetadataBuilder.parseResumableNextOffset("invalid", 2048L))
    }

    @Test
    fun channelEntityPropagatesViewCountToDomainModel() {
        val entity = ChannelEntity(
            slotIndex = 1,
            channelId = "UC123",
            channelTitle = "Tech Studio",
            channelHandle = "@techstudio",
            thumbnailUrl = "https://example.com/a.jpg",
            viewCount = "1250000",
            subscriberCount = "45000",
            videoCount = "120",
            accountEmail = "creator@example.com",
            accessToken = "token",
            tokenAcquiredAt = 1000L
        )
        val domain = entity.toDomain()
        assertEquals("1250000", domain.viewCount)
        assertEquals("45000", domain.subscriberCount)
        assertEquals("120", domain.videoCount)
    }

    @Test
    fun uploadTaskRetainsResumableSessionUri() {
        val task = ChannelUploadTaskEntity(
            taskId = "t1",
            batchId = "b1",
            slotIndex = 1,
            channelId = "UC123",
            channelTitle = "Tech Studio",
            channelThumbnailUrl = "",
            resumableSessionUri = "https://www.googleapis.com/upload/youtube/v3/videos?upload_id=abc"
        )
        assertEquals(
            "https://www.googleapis.com/upload/youtube/v3/videos?upload_id=abc",
            task.resumableSessionUri
        )
    }
}
