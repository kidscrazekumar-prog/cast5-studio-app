package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.UploadTaskStatus
import com.example.ui.components.DeliveryMatrixCard
import com.example.ui.components.DeliveryStatusDonutCard
import com.example.ui.components.ViewsDistributionCard
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatSubscriberCount
import com.example.ui.util.formatTimestamp
import com.example.ui.viewmodel.AnalyticsUiState
import com.example.util.AnalyticsTimeframe
import com.example.util.ChannelAnalyticsRow
import com.example.util.ChannelConnectionHealth

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    state: AnalyticsUiState,
    text: StudioText,
    onSelectTimeframe: (AnalyticsTimeframe) -> Unit,
    onRefresh: () -> Unit,
    onNavigateToOverview: () -> Unit = {},
    onNavigateToChannels: () -> Unit,
    onNavigateToQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    val breakdown = snapshot.deliveryBreakdown

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_pull_to_refresh")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "stats_switcher", contentType = "switcher") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = text.statsTabAnalytics,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                onClick = onNavigateToOverview,
                                shape = MaterialTheme.shapes.small,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("switch_to_overview_tab")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = text.statsTabOverview,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "analytics_header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = text.analyticsTitle,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = text.analyticsSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onRefresh,
                                enabled = !state.isRefreshing,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("analytics_sync_button")
                            ) {
                                if (state.isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = text.analyticsRefreshBtn,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(text.analyticsRefreshBtn)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                AnalyticsTimeframe.ALL_TIME to Pair(text.analyticsFilterAll, "analytics_filter_all"),
                                AnalyticsTimeframe.LAST_7_DAYS to Pair(text.analyticsFilter7d, "analytics_filter_7d"),
                                AnalyticsTimeframe.LAST_30_DAYS to Pair(text.analyticsFilter30d, "analytics_filter_30d")
                            ).forEach { (tf, labelAndTag) ->
                                FilterChip(
                                    selected = state.timeframe == tf,
                                    onClick = { onSelectTimeframe(tf) },
                                    label = { Text(labelAndTag.first) },
                                    modifier = Modifier.testTag(labelAndTag.second)
                                )
                            }
                        }
                    }
                }

                // 2x2 Summary KPI Strip
                item(key = "analytics_kpis", contentType = "kpis") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnalyticsKpiTile(
                                title = text.analyticsKpiSuccess,
                                value = breakdown.successRatePercent?.let { "$it%" } ?: "—",
                                subtitle = text.analyticsTasksSummary(
                                    breakdown.completed,
                                    breakdown.completed + breakdown.failed
                                ),
                                icon = Icons.Filled.TrendingUp,
                                accentColor = when {
                                    breakdown.successRatePercent == null -> MaterialTheme.colorScheme.primary
                                    breakdown.successRatePercent >= 85 -> MaterialTheme.colorScheme.tertiary
                                    breakdown.successRatePercent >= 60 -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsKpiTile(
                                title = text.analyticsKpiViews,
                                value = formatSubscriberCount(snapshot.totalViews.toString()),
                                subtitle = "${formatSubscriberCount(snapshot.totalSubscribers.toString())} • ${text.videoCountLabel(snapshot.totalChannelVideos.toString())}",
                                icon = Icons.Filled.Visibility,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnalyticsKpiTile(
                                title = text.analyticsKpiDeliveries,
                                value = "${breakdown.completed}/${breakdown.total}",
                                subtitle = text.analyticsBatchesCount(snapshot.totalBatches),
                                icon = Icons.Filled.CloudDone,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsKpiTile(
                                title = text.analyticsKpiActiveSlots,
                                value = "${snapshot.activeSlotsCount}/5",
                                subtitle = text.channelsReadyCount(snapshot.linkedSlotsCount),
                                icon = Icons.Filled.Tv,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Delivery Status Donut Ring Chart
                item(key = "delivery_donut", contentType = "donut") {
                    DeliveryStatusDonutCard(
                        breakdown = breakdown,
                        text = text
                    )
                }

                // Total Views Across All 5 Channels Chart
                item(key = "views_distribution", contentType = "views_chart") {
                    ViewsDistributionCard(
                        channelRows = snapshot.channelRows,
                        totalViews = snapshot.totalViews,
                        topChannel = snapshot.topChannelByViews,
                        text = text,
                        onNavigateToChannels = onNavigateToChannels
                    )
                }

                // Per-Channel Success Rate & Delivery Health (Slots 01..05)
                item(key = "channels_breakdown_header", contentType = "section_header") {
                    Text(
                        text = text.analyticsChannelBreakdownTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(
                    items = snapshot.channelRows,
                    key = { "channel_analytics_${it.slotIndex}" },
                    contentType = { "channel_analytics_row" }
                ) { row ->
                    ChannelAnalyticsCard(
                        row = row,
                        isTopSuccess = snapshot.topChannelBySuccess?.slotIndex == row.slotIndex,
                        text = text,
                        onNavigateToChannels = onNavigateToChannels
                    )
                }

                // 5-Channel Delivery Matrix
                item(key = "delivery_matrix", contentType = "matrix") {
                    DeliveryMatrixCard(
                        matrixRows = snapshot.recentDeliveryMatrix,
                        text = text,
                        onOpenQueue = onNavigateToQueue
                    )
                }

                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MonoMetricStyle,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelAnalyticsCard(
    row: ChannelAnalyticsRow,
    isTopSuccess: Boolean,
    text: StudioText,
    onNavigateToChannels: () -> Unit
) {
    val context = LocalContext.current
    val healthLabel = when (row.health) {
        ChannelConnectionHealth.ACTIVE -> text.analyticsHealthActive
        ChannelConnectionHealth.PAUSED -> text.analyticsHealthPaused
        ChannelConnectionHealth.UNLINKED -> text.analyticsHealthUnlinked
    }
    val healthColor = when (row.health) {
        ChannelConnectionHealth.ACTIVE -> MaterialTheme.colorScheme.tertiary
        ChannelConnectionHealth.PAUSED -> MaterialTheme.colorScheme.secondary
        ChannelConnectionHealth.UNLINKED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (row.isConnected) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = MaterialTheme.shapes.large
            )
            .testTag("analytics_channel_card_${row.slotIndex}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (row.thumbnailUrl.isNotBlank()) {
                    val req = remember(context, row.thumbnailUrl) {
                        ImageRequest.Builder(context)
                            .data(row.thumbnailUrl)
                            .size(108, 108)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = row.channelTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "0${row.slotIndex}",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = if (row.channelTitle.isNotBlank()) row.channelTitle
                            else text.analyticsUnlinkedSlotTitle,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (row.channelHandle.isNotBlank()) {
                        Text(
                            text = "${row.channelHandle} • ${text.subscribersLabel(formatSubscriberCount(row.subscribers.toString()))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = healthColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = healthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = healthColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (row.isConnected || row.totalTasks > 0) {
                val successRate = row.successRatePercent
                val rateFraction = (successRate?.toFloat() ?: 0f) / 100f
                val rateColor = when {
                    successRate == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    successRate >= 85 -> MaterialTheme.colorScheme.tertiary
                    successRate >= 60 -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = text.analyticsKpiSuccess,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isTopSuccess) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = text.analyticsTopSuccessBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = successRate?.let { "$it%" } ?: "—",
                            style = MonoMetricStyle,
                            color = rateColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { rateFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(MaterialTheme.shapes.small),
                        color = rateColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }

                // 4-Metric Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelMetricMiniBox(
                        label = text.analyticsPublishedLabel,
                        value = row.completedDeliveries.toString(),
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    ChannelMetricMiniBox(
                        label = text.analyticsInProgressLabel,
                        value = row.activeDeliveries.toString(),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    ChannelMetricMiniBox(
                        label = text.analyticsFailedLabel,
                        value = row.failedDeliveries.toString(),
                        color = if (row.failedDeliveries > 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    ChannelMetricMiniBox(
                        label = text.analyticsKpiViews,
                        value = if (row.isConnected) formatSubscriberCount(row.totalViews.toString()) else "—",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val lastTs = row.lastDeliveryAtMs
                    val lastStatus = row.lastDeliveryStatus
                    val statusText = when (lastStatus) {
                        UploadTaskStatus.COMPLETED -> text.statusCompleted
                        UploadTaskStatus.FAILED -> text.statusFailed
                        UploadTaskStatus.CANCELLED -> text.statusCancelled
                        UploadTaskStatus.UPLOADING, UploadTaskStatus.INITIALIZING -> text.statusUploading
                        UploadTaskStatus.QUEUED -> text.statusQueued
                        null -> text.analyticsNoDeliveriesYet
                    }
                    Text(
                        text = if (lastTs != null) {
                            "${text.analyticsLastDeliveryPrefix}: $statusText (${formatTimestamp(lastTs)})"
                        } else {
                            text.analyticsNoDeliveriesYet
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (row.defaultPlaylistTitle.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = row.defaultPlaylistTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onNavigateToChannels,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("analytics_connect_slot_${row.slotIndex}")
                ) {
                    Text(text.goToChannels)
                }
            }
        }
    }
}

@Composable
private fun ChannelMetricMiniBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MonoMetricStyle,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
