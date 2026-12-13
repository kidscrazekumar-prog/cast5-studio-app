package com.example

import com.example.data.local.AppLanguage
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelUploadTaskEntity
import com.example.data.local.PlaylistAttachStatus
import com.example.data.local.ThumbnailUploadStatus
import com.example.data.local.UploadBatchEntity
import com.example.data.local.UploadBatchWithTasks
import com.example.data.local.UploadTaskStatus
import com.example.ui.model.StudioText
import com.example.util.AnalyticsCalculator
import com.example.util.AnalyticsTimeframe
import com.example.util.ChannelConnectionHealth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsCalculatorUnitTest {

    private val dayMs = 24L * 60L * 60L * 1000L
    private val nowMs = 1_750_000_000_000L

    private fun sampleChannel(
        slot: Int,
        views: Long,
        subs: Long,
        videos: Long,
        enabled: Boolean = true,
        playlistTitle: String = ""
    ) = ChannelEntity(
        slotIndex = slot,
        channelId = "UC_SLOT_$slot",
        channelTitle = "Channel $slot",
        channelHandle = "@ch$slot",
        thumbnailUrl = "https://example.com/$slot.jpg",
        viewCount = views.toString(),
        subscriberCount = subs.toString(),
        videoCount = videos.toString(),
        accountEmail = "ch$slot@gmail.com",
        accessToken = "token_$slot",
        tokenAcquiredAt = nowMs - 10 * dayMs,
        isEnabledForUpload = enabled,
        defaultPlaylistId = if (playlistTitle.isNotBlank()) "PL_$slot" else "",
        defaultPlaylistTitle = playlistTitle
    )

    private fun sampleBatch(
        batchId: String,
        title: String,
        ageDays: Long,
        isShort: Boolean = false,
        publishOffsetDays: Long? = null,
        hasThumbnail: Boolean = false,
        tasks: List<ChannelUploadTaskEntity>
    ) = UploadBatchWithTasks(
        batch = UploadBatchEntity(
            batchId = batchId,
            localFilePath = "/tmp/$batchId.mp4",
            originalFileName = "$batchId.mp4",
            fileSizeBytes = 1024L,
            mimeType = "video/mp4",
            durationMs = 30_000L,
            title = title,
            description = "desc",
            tagsCsv = "cast5",
            privacyStatus = "public",
            categoryId = "22",
            madeForKids = false,
            publishAtEpochMs = publishOffsetDays?.let { nowMs + it * dayMs },
            thumbnailLocalPath = if (hasThumbnail) "/tmp/$batchId.jpg" else null,
            isShort = isShort,
            createdAt = nowMs - ageDays * dayMs
        ),
        tasks = tasks
    )

    private fun sampleTask(
        batchId: String,
        slot: Int,
        status: UploadTaskStatus,
        thumbStatus: ThumbnailUploadStatus = ThumbnailUploadStatus.NONE,
        targetPlaylistId: String = "",
        playlistStatus: PlaylistAttachStatus = PlaylistAttachStatus.NONE
    ) = ChannelUploadTaskEntity(
        taskId = "${batchId}_slot_$slot",
        batchId = batchId,
        slotIndex = slot,
        channelId = "UC_SLOT_$slot",
        channelTitle = "Channel $slot",
        channelThumbnailUrl = "https://example.com/$slot.jpg",
        status = status.name,
        thumbnailStatus = thumbStatus.name,
        targetPlaylistId = targetPlaylistId,
        playlistStatus = playlistStatus.name,
        updatedAt = nowMs
    )

    @Test
    fun buildSnapshot_computesTotalsSharesAndSuccessRatesAcross5Slots() {
        val channels = listOf(
            sampleChannel(1, views = 500_000L, subs = 10_000L, videos = 40L, enabled = true, playlistTitle = "Tech"),
            sampleChannel(2, views = 300_000L, subs = 5_000L, videos = 25L, enabled = true),
            sampleChannel(3, views = 200_000L, subs = 2_500L, videos = 15L, enabled = false),
            sampleChannel(4, views = 0L, subs = 100L, videos = 2L, enabled = true)
            // Slot 5 intentionally unlinked
        )

        val batches = listOf(
            sampleBatch(
                batchId = "b1",
                title = "Launch Video",
                ageDays = 2L,
                hasThumbnail = true,
                tasks = listOf(
                    sampleTask("b1", 1, UploadTaskStatus.COMPLETED, ThumbnailUploadStatus.APPLIED, "PL_1", PlaylistAttachStatus.APPLIED),
                    sampleTask("b1", 2, UploadTaskStatus.COMPLETED, ThumbnailUploadStatus.FAILED),
                    sampleTask("b1", 3, UploadTaskStatus.FAILED),
                    sampleTask("b1", 4, UploadTaskStatus.UPLOADING)
                )
            ),
            sampleBatch(
                batchId = "b2",
                title = "Shorts Clip",
                ageDays = 10L,
                isShort = true,
                publishOffsetDays = 3L,
                tasks = listOf(
                    sampleTask("b2", 1, UploadTaskStatus.COMPLETED, targetPlaylistId = "PL_1", playlistStatus = PlaylistAttachStatus.FAILED),
                    sampleTask("b2", 2, UploadTaskStatus.CANCELLED)
                )
            )
        )

        val snapshot = AnalyticsCalculator.buildSnapshot(
            channels = channels,
            batches = batches,
            timeframe = AnalyticsTimeframe.ALL_TIME,
            nowMs = nowMs
        )

        assertEquals(4, snapshot.linkedSlotsCount)
        assertEquals(3, snapshot.activeSlotsCount)
        assertEquals(1_000_000L, snapshot.totalViews)
        assertEquals(17_600L, snapshot.totalSubscribers)
        assertEquals(82L, snapshot.totalChannelVideos)
        assertEquals(2, snapshot.totalBatches)
        assertEquals(1, snapshot.shortsBatches)
        assertEquals(1, snapshot.scheduledBatches)

        // Delivery breakdown: 3 completed, 1 failed -> 3*100 / 4 = 75%; 1 active, 1 cancelled, total = 6
        assertEquals(3, snapshot.deliveryBreakdown.completed)
        assertEquals(1, snapshot.deliveryBreakdown.inProgress)
        assertEquals(1, snapshot.deliveryBreakdown.failed)
        assertEquals(1, snapshot.deliveryBreakdown.cancelled)
        assertEquals(6, snapshot.deliveryBreakdown.total)
        assertEquals(75, snapshot.deliveryBreakdown.successRatePercent)
        assertEquals(1, snapshot.deliveryBreakdown.thumbnailAppliedCount)
        assertEquals(4, snapshot.deliveryBreakdown.thumbnailExpectedCount)
        assertEquals(1, snapshot.deliveryBreakdown.playlistAppliedCount)
        assertEquals(2, snapshot.deliveryBreakdown.playlistTargetCount)

        // All 5 slots always returned
        assertEquals(5, snapshot.channelRows.size)
        val slot1 = snapshot.channelRows[0]
        assertEquals(50f, slot1.viewsSharePercent, 0.01f)
        assertEquals(100, slot1.successRatePercent)
        assertEquals(ChannelConnectionHealth.ACTIVE, slot1.health)
        assertEquals("Tech", slot1.defaultPlaylistTitle)

        val slot3 = snapshot.channelRows[2]
        assertEquals(20f, slot3.viewsSharePercent, 0.01f)
        assertEquals(0, slot3.successRatePercent)
        assertEquals(ChannelConnectionHealth.PAUSED, slot3.health)

        val slot4 = snapshot.channelRows[3]
        assertNull(slot4.successRatePercent) // only 1 UPLOADING task, no completed/failed finished tasks

        val slot5 = snapshot.channelRows[4]
        assertEquals(false, slot5.isConnected)
        assertEquals(ChannelConnectionHealth.UNLINKED, slot5.health)
        assertEquals(0, slot5.totalTasks)

        assertEquals(1, snapshot.topChannelByViews?.slotIndex)
        assertEquals(1, snapshot.topChannelBySuccess?.slotIndex)

        // Delivery matrix ordered newest first
        assertEquals(2, snapshot.recentDeliveryMatrix.size)
        assertEquals("b1", snapshot.recentDeliveryMatrix[0].batchId)
        assertEquals(UploadTaskStatus.COMPLETED, snapshot.recentDeliveryMatrix[0].slotStatuses[1])
        assertEquals(UploadTaskStatus.FAILED, snapshot.recentDeliveryMatrix[0].slotStatuses[3])
        assertNull(snapshot.recentDeliveryMatrix[0].slotStatuses[5])
    }

    @Test
    fun buildSnapshot_filtersBatchesByTimeframe() {
        val channels = listOf(sampleChannel(1, views = 10_000L, subs = 500L, videos = 5L))
        val batches = listOf(
            sampleBatch(
                batchId = "recent_3d",
                title = "Recent",
                ageDays = 3L,
                tasks = listOf(sampleTask("recent_3d", 1, UploadTaskStatus.COMPLETED))
            ),
            sampleBatch(
                batchId = "mid_15d",
                title = "Two Weeks Ago",
                ageDays = 15L,
                tasks = listOf(sampleTask("mid_15d", 1, UploadTaskStatus.FAILED))
            ),
            sampleBatch(
                batchId = "old_60d",
                title = "Old Batch",
                ageDays = 60L,
                tasks = listOf(sampleTask("old_60d", 1, UploadTaskStatus.FAILED))
            )
        )

        val last7 = AnalyticsCalculator.buildSnapshot(channels, batches, AnalyticsTimeframe.LAST_7_DAYS, nowMs)
        assertEquals(1, last7.totalBatches)
        assertEquals(100, last7.deliveryBreakdown.successRatePercent)

        val last30 = AnalyticsCalculator.buildSnapshot(channels, batches, AnalyticsTimeframe.LAST_30_DAYS, nowMs)
        assertEquals(2, last30.totalBatches)
        assertEquals(50, last30.deliveryBreakdown.successRatePercent)

        val allTime = AnalyticsCalculator.buildSnapshot(channels, batches, AnalyticsTimeframe.ALL_TIME, nowMs)
        assertEquals(3, allTime.totalBatches)
        assertEquals(33, allTime.deliveryBreakdown.successRatePercent)
    }

    @Test
    fun studioStrings_providesBilingualAnalyticsLabels() {
        val hi = StudioText(AppLanguage.HINDI)
        val en = StudioText(AppLanguage.ENGLISH)

        assertTrue(hi.tabAnalytics.isNotBlank())
        assertTrue(en.tabAnalytics.isNotBlank())
        assertTrue(hi.analyticsTitle.isNotBlank())
        assertTrue(en.analyticsTitle.isNotBlank())
        assertTrue(hi.analyticsTasksSummary(4, 5).contains("4 / 5"))
        assertTrue(en.analyticsTasksSummary(4, 5).contains("4 / 5"))
        assertTrue(hi.analyticsViewsShareLabel(42, "420K").contains("42%"))
        assertTrue(en.analyticsViewsShareLabel(42, "420K").contains("42%"))
    }
}
