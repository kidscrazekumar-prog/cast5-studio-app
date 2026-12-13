package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UploadTaskStatus
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatSubscriberCount
import com.example.ui.util.formatTimestamp
import com.example.util.BatchDeliveryMatrixRow
import com.example.util.ChannelAnalyticsRow
import com.example.util.DeliveryStatusBreakdown
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeliveryStatusDonutCard(
    breakdown: DeliveryStatusBreakdown,
    text: StudioText,
    modifier: Modifier = Modifier
) {
    val publishedColor = MaterialTheme.colorScheme.tertiary
    val activeColor = MaterialTheme.colorScheme.secondary
    val failedColor = MaterialTheme.colorScheme.error
    val cancelledColor = MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val total = breakdown.total
    val progressAnim by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550),
        label = "donut_reveal"
    )

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_delivery_donut_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = text.analyticsDonutTitle,
                style = MaterialTheme.typography.titleMedium
            )

            if (total == 0) {
                Text(
                    text = text.analyticsDonutEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 18.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(
                                width = (size.width - strokeWidth).coerceAtLeast(1f),
                                height = (size.height - strokeWidth).coerceAtLeast(1f)
                            )
                            val topLeft = Offset(inset, inset)
                            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke
                            )

                            val segments = listOf(
                                breakdown.completed to publishedColor,
                                breakdown.inProgress to activeColor,
                                breakdown.failed to failedColor,
                                breakdown.cancelled to cancelledColor
                            ).filter { it.first > 0 }

                            val gapDeg = if (segments.size > 1) 3f else 0f
                            val totalGap = gapDeg * segments.size
                            val usableDeg = (360f - totalGap).coerceAtLeast(1f)
                            var currentStart = -90f

                            segments.forEach { (count, segColor) ->
                                val sweep = (count.toFloat() / total.toFloat()) * usableDeg * progressAnim
                                if (sweep > 0.5f) {
                                    drawArc(
                                        color = segColor,
                                        startAngle = currentStart,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = stroke
                                    )
                                }
                                currentStart += sweep + gapDeg
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = breakdown.successRatePercent?.let { "$it%" } ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                color = when {
                                    breakdown.successRatePercent == null -> MaterialTheme.colorScheme.onSurface
                                    breakdown.successRatePercent >= 85 -> publishedColor
                                    breakdown.successRatePercent >= 60 -> activeColor
                                    else -> failedColor
                                }
                            )
                            Text(
                                text = text.analyticsKpiSuccess,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DonutLegendRow(
                            label = text.analyticsPublishedLabel,
                            count = breakdown.completed,
                            total = total,
                            color = publishedColor
                        )
                        DonutLegendRow(
                            label = text.analyticsInProgressLabel,
                            count = breakdown.inProgress,
                            total = total,
                            color = activeColor
                        )
                        DonutLegendRow(
                            label = text.analyticsFailedLabel,
                            count = breakdown.failed,
                            total = total,
                            color = failedColor
                        )
                        if (breakdown.cancelled > 0) {
                            DonutLegendRow(
                                label = text.analyticsCancelledLabel,
                                count = breakdown.cancelled,
                                total = total,
                                color = cancelledColor
                            )
                        }
                    }
                }

                if (breakdown.thumbnailExpectedCount > 0 || breakdown.playlistTargetCount > 0) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (breakdown.thumbnailExpectedCount > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = text.analyticsThumbRate(
                                        breakdown.thumbnailAppliedCount,
                                        breakdown.thumbnailExpectedCount
                                    ),
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (breakdown.playlistTargetCount > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = text.analyticsPlaylistRate(
                                        breakdown.playlistAppliedCount,
                                        breakdown.playlistTargetCount
                                    ),
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutLegendRow(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val pct = if (total > 0) ((count * 100f) / total).roundToInt() else 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "$count ($pct%)",
            style = MonoMetricStyle,
            color = color
        )
    }
}

@Composable
fun ViewsDistributionCard(
    channelRows: List<ChannelAnalyticsRow>,
    totalViews: Long,
    topChannel: ChannelAnalyticsRow?,
    text: StudioText,
    onNavigateToChannels: () -> Unit,
    modifier: Modifier = Modifier
) {
    val connected = channelRows.filter { it.isConnected }
    val maxViews = (connected.maxOfOrNull { it.totalViews } ?: 0L).coerceAtLeast(1L)
    val slotColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f)
    )

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_views_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = text.analyticsViewsShareTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatSubscriberCount(totalViews.toString()),
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (connected.isEmpty()) {
                Text(
                    text = text.analyticsViewsNoChannels,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onNavigateToChannels,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("analytics_link_channels_button")
                ) {
                    Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(text.goToChannels)
                }
            } else {
                channelRows.forEach { row ->
                    val barColor = slotColors[(row.slotIndex - 1).coerceIn(0, 4)]
                    val ratio = if (row.isConnected && totalViews > 0L) {
                        (row.totalViews.toFloat() / maxViews.toFloat()).coerceIn(0.03f, 1f)
                    } else {
                        0f
                    }
                    val animRatio by animateFloatAsState(
                        targetValue = ratio,
                        animationSpec = tween(durationMillis = 500),
                        label = "views_bar_${row.slotIndex}"
                    )
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "0${row.slotIndex}",
                                    style = MonoMetricStyle,
                                    color = if (row.isConnected) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (row.isConnected) row.channelTitle else text.analyticsUnlinkedSlotTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (row.isConnected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (topChannel != null && topChannel.slotIndex == row.slotIndex) {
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
                                                imageVector = Icons.Filled.EmojiEvents,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = text.analyticsTopViewsBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (row.isConnected) {
                                    text.analyticsViewsShareLabel(
                                        row.viewsSharePercent.roundToInt(),
                                        formatSubscriberCount(row.totalViews.toString())
                                    )
                                } else {
                                    "—"
                                },
                                style = MonoMetricStyle,
                                color = if (row.isConnected) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(MaterialTheme.shapes.small)
                        ) {
                            drawRect(color = trackColor, size = size)
                            if (animRatio > 0f) {
                                drawRect(
                                    color = barColor,
                                    size = Size(width = size.width * animRatio, height = size.height)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveryMatrixCard(
    matrixRows: List<BatchDeliveryMatrixRow>,
    text: StudioText,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_delivery_matrix_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = text.analyticsMatrixTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = text.analyticsMatrixDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (matrixRows.isNotEmpty()) {
                    TextButton(
                        onClick = onOpenQueue,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(text.viewAllQueue)
                    }
                }
            }

            if (matrixRows.isEmpty()) {
                Text(
                    text = text.analyticsMatrixEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Header row for Slots 01..05
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Spacer(Modifier.weight(1f))
                    (1..5).forEach { slot ->
                        Box(
                            modifier = Modifier.width(30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "0$slot",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                matrixRows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatTimestamp(row.createdAt)} • ${row.completedCount}/${row.totalCount}",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        (1..5).forEach { slot ->
                            MatrixStatusCell(status = row.slotStatuses[slot])
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatrixStatusCell(status: UploadTaskStatus?) {
    val bgColor: Color
    val iconColor: Color
    val iconVector = when (status) {
        UploadTaskStatus.COMPLETED -> {
            bgColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
            iconColor = MaterialTheme.colorScheme.tertiary
            Icons.Filled.Check
        }
        UploadTaskStatus.FAILED -> {
            bgColor = MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
            iconColor = MaterialTheme.colorScheme.error
            Icons.Filled.Close
        }
        UploadTaskStatus.QUEUED, UploadTaskStatus.INITIALIZING, UploadTaskStatus.UPLOADING -> {
            bgColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
            iconColor = MaterialTheme.colorScheme.secondary
            Icons.Filled.Schedule
        }
        UploadTaskStatus.CANCELLED, null -> {
            bgColor = MaterialTheme.colorScheme.surfaceContainerHigh
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            Icons.Filled.HorizontalRule
        }
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        modifier = Modifier.size(30.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = iconVector,
                contentDescription = status?.name ?: "Not targeted",
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
