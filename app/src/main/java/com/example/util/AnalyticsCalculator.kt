package com.example.util

import androidx.compose.runtime.Immutable
import com.example.data.local.ChannelEntity
import com.example.data.local.PlaylistAttachStatus
import com.example.data.local.ThumbnailUploadStatus
import com.example.data.local.UploadBatchWithTasks
import com.example.data.local.UploadTaskStatus

enum class AnalyticsTimeframe {
    ALL_TIME,
    LAST_7_DAYS,
    LAST_30_DAYS
}

enum class ChannelConnectionHealth {
    ACTIVE,
    PAUSED,
    UNLINKED
}

@Immutable
data class ChannelAnalyticsRow(
    val slotIndex: Int,
    val isConnected: Boolean,
    val channelId: String,
    val channelTitle: String,
    val channelHandle: String,
    val thumbnailUrl: String,
    val health: ChannelConnectionHealth,
    val totalViews: Long,
    val subscribers: Long,
    val publishedVideoCount: Long,
    val viewsSharePercent: Float,
    val completedDeliveries: Int,
    val activeDeliveries: Int,
    val failedDeliveries: Int,
    val cancelledDeliveries: Int,
    val successRatePercent: Int?,
    val thumbnailsAppliedCount: Int,
    val playlistsAppliedCount: Int,
    val defaultPlaylistTitle: String,
    val lastDeliveryAtMs: Long?,
    val lastDeliveryStatus: UploadTaskStatus?
) {
    val totalTasks: Int
        get() = completedDeliveries + activeDeliveries + failedDeliveries + cancelledDeliveries
}

@Immutable
data class DeliveryStatusBreakdown(
    val completed: Int = 0,
    val inProgress: Int = 0,
    val failed: Int = 0,
    val cancelled: Int = 0,
    val total: Int = 0,
    val successRatePercent: Int? = null,
    val thumbnailAppliedCount: Int = 0,
    val thumbnailExpectedCount: Int = 0,
    val playlistAppliedCount: Int = 0,
    val playlistTargetCount: Int = 0
)

@Immutable
data class BatchDeliveryMatrixRow(
    val batchId: String,
    val title: String,
    val createdAt: Long,
    val isShort: Boolean,
    val privacyStatus: String,
    val slotStatuses: Map<Int, UploadTaskStatus?>,
    val completedCount: Int,
    val totalCount: Int
)

@Immutable
data class StudioAnalyticsSnapshot(
    val timeframe: AnalyticsTimeframe = AnalyticsTimeframe.ALL_TIME,
    val linkedSlotsCount: Int = 0,
    val activeSlotsCount: Int = 0,
    val totalViews: Long = 0L,
    val totalSubscribers: Long = 0L,
    val totalChannelVideos: Long = 0L,
    val totalBatches: Int = 0,
    val shortsBatches: Int = 0,
    val scheduledBatches: Int = 0,
    val deliveryBreakdown: DeliveryStatusBreakdown = DeliveryStatusBreakdown(),
    val channelRows: List<ChannelAnalyticsRow> = emptyList(),
    val recentDeliveryMatrix: List<BatchDeliveryMatrixRow> = emptyList(),
    val topChannelByViews: ChannelAnalyticsRow? = null,
    val topChannelBySuccess: ChannelAnalyticsRow? = null
)

object AnalyticsCalculator {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun buildSnapshot(
        channels: List<ChannelEntity>,
        batches: List<UploadBatchWithTasks>,
        timeframe: AnalyticsTimeframe,
        nowMs: Long = System.currentTimeMillis()
    ): StudioAnalyticsSnapshot {
        val cutoffMs = when (timeframe) {
            AnalyticsTimeframe.ALL_TIME -> Long.MIN_VALUE
            AnalyticsTimeframe.LAST_7_DAYS -> nowMs - (7L * DAY_MS)
            AnalyticsTimeframe.LAST_30_DAYS -> nowMs - (30L * DAY_MS)
        }
        val filteredBatches = batches.filter { it.batch.createdAt >= cutoffMs }
            .sortedByDescending { it.batch.createdAt }

        val batchById = filteredBatches.associate { it.batch.batchId to it.batch }
        val allTasks = filteredBatches.flatMap { it.tasks }

        val completedTotal = allTasks.count { it.status == UploadTaskStatus.COMPLETED.name }
        val inProgressTotal = allTasks.count {
            it.status == UploadTaskStatus.QUEUED.name ||
                it.status == UploadTaskStatus.INITIALIZING.name ||
                it.status == UploadTaskStatus.UPLOADING.name
        }
        val failedTotal = allTasks.count { it.status == UploadTaskStatus.FAILED.name }
        val cancelledTotal = allTasks.count { it.status == UploadTaskStatus.CANCELLED.name }
        val finishedTotal = completedTotal + failedTotal
        val overallSuccessRate = if (finishedTotal > 0) (completedTotal * 100) / finishedTotal else null

        val thumbExpected = filteredBatches.sumOf { b ->
            if (!b.batch.thumbnailLocalPath.isNullOrBlank()) b.tasks.size else 0
        }
        val thumbApplied = allTasks.count { it.thumbnailStatus == ThumbnailUploadStatus.APPLIED.name }
        val playlistTargeted = allTasks.count { it.targetPlaylistId.isNotBlank() }
        val playlistApplied = allTasks.count { it.playlistStatus == PlaylistAttachStatus.APPLIED.name }

        val breakdown = DeliveryStatusBreakdown(
            completed = completedTotal,
            inProgress = inProgressTotal,
            failed = failedTotal,
            cancelled = cancelledTotal,
            total = allTasks.size,
            successRatePercent = overallSuccessRate,
            thumbnailAppliedCount = thumbApplied,
            thumbnailExpectedCount = thumbExpected,
            playlistAppliedCount = playlistApplied,
            playlistTargetCount = playlistTargeted
        )

        val channelMap = channels.associateBy { it.slotIndex }
        val totalStudioViews = channels.sumOf { it.viewCount.toLongOrNull() ?: 0L }
        val totalStudioSubs = channels.sumOf { it.subscriberCount.toLongOrNull() ?: 0L }
        val totalStudioVideos = channels.sumOf { it.videoCount.toLongOrNull() ?: 0L }

        val tasksBySlot = allTasks.groupBy { it.slotIndex }

        val channelRows = (1..5).map { slot ->
            val entity = channelMap[slot]
            val slotTasks = tasksBySlot[slot].orEmpty()
            val slotCompleted = slotTasks.count { it.status == UploadTaskStatus.COMPLETED.name }
            val slotActive = slotTasks.count {
                it.status == UploadTaskStatus.QUEUED.name ||
                    it.status == UploadTaskStatus.INITIALIZING.name ||
                    it.status == UploadTaskStatus.UPLOADING.name
            }
            val slotFailed = slotTasks.count { it.status == UploadTaskStatus.FAILED.name }
            val slotCancelled = slotTasks.count { it.status == UploadTaskStatus.CANCELLED.name }
            val slotFinished = slotCompleted + slotFailed
            val slotRate = if (slotFinished > 0) (slotCompleted * 100) / slotFinished else null

            val latestTask = slotTasks.maxByOrNull { task ->
                batchById[task.batchId]?.createdAt ?: task.updatedAt
            }
            val latestStatus = latestTask?.let { t ->
                runCatching { UploadTaskStatus.valueOf(t.status) }.getOrNull()
            }
            val latestTime = latestTask?.let { t ->
                batchById[t.batchId]?.createdAt ?: t.updatedAt
            }

            val views = entity?.viewCount?.toLongOrNull() ?: 0L
            val viewsShare = if (totalStudioViews > 0L && entity != null) {
                (views.toDouble() * 100.0 / totalStudioViews.toDouble()).toFloat().coerceIn(0f, 100f)
            } else {
                0f
            }

            val health = when {
                entity == null -> ChannelConnectionHealth.UNLINKED
                entity.isEnabledForUpload -> ChannelConnectionHealth.ACTIVE
                else -> ChannelConnectionHealth.PAUSED
            }

            ChannelAnalyticsRow(
                slotIndex = slot,
                isConnected = entity != null,
                channelId = entity?.channelId.orEmpty(),
                channelTitle = entity?.channelTitle
                    ?: latestTask?.channelTitle.orEmpty(),
                channelHandle = entity?.channelHandle.orEmpty(),
                thumbnailUrl = entity?.thumbnailUrl
                    ?: latestTask?.channelThumbnailUrl.orEmpty(),
                health = health,
                totalViews = views,
                subscribers = entity?.subscriberCount?.toLongOrNull() ?: 0L,
                publishedVideoCount = entity?.videoCount?.toLongOrNull() ?: 0L,
                viewsSharePercent = viewsShare,
                completedDeliveries = slotCompleted,
                activeDeliveries = slotActive,
                failedDeliveries = slotFailed,
                cancelledDeliveries = slotCancelled,
                successRatePercent = slotRate,
                thumbnailsAppliedCount = slotTasks.count {
                    it.thumbnailStatus == ThumbnailUploadStatus.APPLIED.name
                },
                playlistsAppliedCount = slotTasks.count {
                    it.playlistStatus == PlaylistAttachStatus.APPLIED.name
                },
                defaultPlaylistTitle = entity?.defaultPlaylistTitle.orEmpty(),
                lastDeliveryAtMs = latestTime,
                lastDeliveryStatus = latestStatus
            )
        }

        val matrixRows = filteredBatches.take(6).map { batchWithTasks ->
            val taskBySlot = batchWithTasks.tasks.associateBy { it.slotIndex }
            val slotStatusMap = (1..5).associateWith { slot ->
                taskBySlot[slot]?.let { t ->
                    runCatching { UploadTaskStatus.valueOf(t.status) }.getOrNull()
                }
            }
            BatchDeliveryMatrixRow(
                batchId = batchWithTasks.batch.batchId,
                title = batchWithTasks.batch.title,
                createdAt = batchWithTasks.batch.createdAt,
                isShort = batchWithTasks.batch.isShort,
                privacyStatus = batchWithTasks.batch.privacyStatus,
                slotStatuses = slotStatusMap,
                completedCount = batchWithTasks.tasks.count { it.status == UploadTaskStatus.COMPLETED.name },
                totalCount = batchWithTasks.tasks.size
            )
        }

        val topByViews = channelRows
            .filter { it.isConnected && it.totalViews > 0L }
            .maxByOrNull { it.totalViews }

        val topBySuccess = channelRows
            .filter { it.successRatePercent != null && (it.completedDeliveries + it.failedDeliveries) > 0 }
            .maxWithOrNull(
                compareBy<ChannelAnalyticsRow> { it.successRatePercent ?: -1 }
                    .thenBy { it.completedDeliveries }
            )

        return StudioAnalyticsSnapshot(
            timeframe = timeframe,
            linkedSlotsCount = channels.size,
            activeSlotsCount = channels.count { it.isEnabledForUpload },
            totalViews = totalStudioViews,
            totalSubscribers = totalStudioSubs,
            totalChannelVideos = totalStudioVideos,
            totalBatches = filteredBatches.size,
            shortsBatches = filteredBatches.count { it.batch.isShort },
            scheduledBatches = filteredBatches.count {
                val publishAt = it.batch.publishAtEpochMs
                publishAt != null && publishAt > nowMs
            },
            deliveryBreakdown = breakdown,
            channelRows = channelRows,
            recentDeliveryMatrix = matrixRows,
            topChannelByViews = topByViews,
            topChannelBySuccess = topBySuccess
        )
    }
}
