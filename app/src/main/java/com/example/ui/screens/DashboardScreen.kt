package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.UploadTaskStatus
import com.example.ui.components.KaizenContributorsDialog
import com.example.ui.components.KaizenReviewItemCard
import com.example.ui.components.KaizenShipUpdateDialog
import com.example.ui.components.KaizenSubmitDialog
import com.example.ui.components.ReviewFilterChipsRow
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatSubscriberCount
import com.example.ui.util.formatTimestamp
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.KaizenListUiState
import com.example.ui.viewmodel.ReviewBoardFilter
import com.example.ui.viewmodel.ReviewBoardItem

import com.example.util.UploadMetadataBuilder

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    text: StudioText,
    onRefresh: () -> Unit,
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToChannels: () -> Unit,
    onNavigateToQueue: () -> Unit,
    onSelectReviewFilter: (ReviewBoardFilter) -> Unit,
    onToggleReviewUpvote: (ReviewBoardItem) -> Unit,
    onKaizenNameChange: (String) -> Unit,
    onKaizenPillarChange: (String) -> Unit,
    onKaizenIssueChange: (String) -> Unit,
    onKaizenProposalChange: (String) -> Unit,
    onKaizenBenefitChange: (String) -> Unit,
    onPickReviewImage: (Uri) -> Unit,
    onClearReviewImage: () -> Unit,
    onClearKaizenError: () -> Unit,
    onSubmitKaizen: (() -> Unit) -> Unit,
    onMarkKaizenShipped: (String, String, Boolean) -> Unit,
    onDeleteKaizen: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showKaizenSubmitDialog by remember { mutableStateOf(false) }
    var showKaizenCreditsDialog by remember { mutableStateOf(false) }
    var pendingShipReview by remember { mutableStateOf<ReviewBoardItem?>(null) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_pull_to_refresh")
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
                                onClick = onNavigateToAnalytics,
                                shape = MaterialTheme.shapes.small,
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("switch_to_analytics_tab")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = text.statsTabAnalytics,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = text.statsTabOverview,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Header
                item(key = "header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = text.dashboardTitle,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = text.dashboardSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = text.dashboardPullHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                // Real Metrics KPI Grid (Views, Subscribers, Channels, Uploads, Success Rate)
                item(key = "kpi_grid", contentType = "kpi_grid") {
                    val metrics = state.metrics
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardKpiCard(
                                title = text.kpiCombinedViews,
                                value = formatSubscriberCount(metrics.totalViews.toString()),
                                subtitle = text.videoCountLabel(metrics.totalChannelVideos.toString()),
                                icon = Icons.Filled.Visibility,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardKpiCard(
                                title = text.kpiCombinedSubs,
                                value = formatSubscriberCount(metrics.totalSubscribers.toString()),
                                subtitle = "${metrics.linkedChannelCount}/5 ${text.tabChannels}",
                                icon = Icons.Filled.Groups,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardKpiCard(
                                title = text.kpiPublishedUploads,
                                value = "${metrics.completedTasks}",
                                subtitle = "${text.kpiActiveNow}: ${metrics.activeTasks}",
                                icon = Icons.Filled.CloudDone,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardKpiCard(
                                title = text.kpiSuccessRate,
                                value = metrics.successRatePercent?.let { "$it%" } ?: "—",
                                subtitle = if (metrics.failedTasks > 0) "${metrics.failedTasks} ${text.statusFailed}"
                                else "${metrics.activeChannelCount}/5 ${text.autoUploadOn}",
                                icon = Icons.Filled.TrendingUp,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Daily YouTube API Quota Meter & Broadcast Breakdown
                item(key = "quota_meter", contentType = "quota_meter") {
                    val metrics = state.metrics
                    val quotaFraction = (metrics.dailyQuotaUsedUnits.toFloat() /
                        metrics.dailyQuotaLimitUnits.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    val remainingUnits = (metrics.dailyQuotaLimitUnits - metrics.dailyQuotaUsedUnits)
                        .coerceAtLeast(0)
                    val remainingUploads = remainingUnits / UploadMetadataBuilder.VIDEO_UPLOAD_QUOTA_COST

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_quota_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DataUsage,
                                        contentDescription = text.quotaMeterTitle,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = text.quotaMeterTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = text.quotaUsedSummary(
                                        metrics.dailyQuotaUsedUnits,
                                        metrics.dailyQuotaLimitUnits
                                    ),
                                    style = MonoMetricStyle,
                                    color = if (quotaFraction >= 0.85f) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.secondary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { quotaFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(MaterialTheme.shapes.small),
                                color = if (quotaFraction >= 0.85f) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = text.quotaRemainingUploads(remainingUploads),
                                        style = MonoMetricStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = text.dashboardShortsChip(metrics.shortsCount),
                                        style = MonoMetricStyle,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (metrics.scheduledBatchesCount > 0) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = text.dashboardScheduledChip(metrics.scheduledBatchesCount),
                                            style = MonoMetricStyle,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            // Industry-Style Kaizen Hub & Dynamic Contributor Credits Button
            item(key = "kaizen_hub", contentType = "kaizen_hub") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RateReview,
                                contentDescription = text.kaizenSectionTitle,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = text.kaizenSectionTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Text(
                            text = text.kaizenSectionDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Dynamic Kaizen Contributor Credits Button (shows reviewer names!)
                        Button(
                            onClick = { showKaizenCreditsDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("kaizen_credits_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = text.kaizenCreditsButtonLabel(
                                    contributorNames = state.contributorNames,
                                    shippedCount = state.shippedCount
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                onClearKaizenError()
                                showKaizenSubmitDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_kaizen_form_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text.kaizenSubmitBtn)
                        }

                        if (state.contributorNames.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.contributorNames.take(8).forEach { name ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ReviewFilterChipsRow(
                            selectedFilter = state.reviewFilter,
                            text = text,
                            onSelectFilter = onSelectReviewFilter
                        )

                        when (val kaizen = state.kaizenState) {
                            is KaizenListUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(text.loadingLabel, style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            is KaizenListUiState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = kaizen.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            is KaizenListUiState.Success -> {
                                if (kaizen.reviews.isEmpty()) {
                                    Text(
                                        text = if (state.reviewFilter == ReviewBoardFilter.MY_REVIEWS) {
                                            text.reviewEmptyFilterMine
                                        } else {
                                            text.kaizenEmptyDesc
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        kaizen.reviews.take(3).forEach { item ->
                                            KaizenReviewItemCard(
                                                item = item,
                                                text = text,
                                                isUpvoting = state.upvotingReviewId == item.review.id,
                                                onToggleUpvote = { onToggleReviewUpvote(item) },
                                                onMarkShipped = { pendingShipReview = item },
                                                onDelete = {
                                                    onDeleteKaizen(item.review.id, item.isSharedCommunity)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Channel Pulse Card
            item(key = "channel_pulse", contentType = "channel_pulse") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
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
                            Text(text = text.channelPulseTitle, style = MaterialTheme.typography.titleMedium)
                            TextButton(
                                onClick = onNavigateToChannels,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(text.goToChannels)
                            }
                        }

                        if (state.channels.isEmpty()) {
                            Text(
                                text = text.dashboardNoChannels,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.channels.forEach { ch ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val avatarRequest = remember(context, ch.thumbnailUrl) {
                                        ImageRequest.Builder(context)
                                            .data(ch.thumbnailUrl)
                                            .size(108, 108)
                                            .crossfade(false)
                                            .build()
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = avatarRequest,
                                            contentDescription = ch.channelTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surface)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ch.channelTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${text.viewsCountLabel(formatSubscriberCount(ch.viewCount))} • ${text.subscribersLabel(formatSubscriberCount(ch.subscriberCount))} • ${text.videoCountLabel(ch.videoCount)}",
                                                style = MonoMetricStyle,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (ch.isEnabledForUpload) text.autoUploadOn else text.autoUploadOff,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ch.isEnabledForUpload) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Broadcasts Card
            item(key = "recent_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = text.recentBroadcastsTitle, style = MaterialTheme.typography.titleMedium)
                    if (state.recentBatches.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onNavigateToQueue,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(text.viewAllQueue)
                        }
                    }
                }
            }

            if (state.recentBatches.isEmpty()) {
                item(key = "recent_empty", contentType = "empty_card") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = text.noBroadcastsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(
                    items = state.recentBatches,
                    key = { it.batch.batchId },
                    contentType = { "batch_summary" }
                ) { item ->
                    val completedCount = item.tasks.count { it.status == UploadTaskStatus.COMPLETED.name }
                    val totalCount = item.tasks.size
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.batch.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatTimestamp(item.batch.createdAt),
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (completedCount == totalCount && totalCount > 0) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                }
                            ) {
                                Text(
                                    text = "$completedCount / $totalCount",
                                    style = MonoMetricStyle,
                                    color = if (completedCount == totalCount && totalCount > 0) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(12.dp)) }
        }
    }
    }

    if (showKaizenSubmitDialog) {
        KaizenSubmitDialog(
            state = state,
            text = text,
            onNameChange = onKaizenNameChange,
            onPillarChange = onKaizenPillarChange,
            onIssueChange = onKaizenIssueChange,
            onProposalChange = onKaizenProposalChange,
            onBenefitChange = onKaizenBenefitChange,
            onPickImage = onPickReviewImage,
            onClearImage = onClearReviewImage,
            onDismiss = { showKaizenSubmitDialog = false },
            onSubmit = {
                onSubmitKaizen { showKaizenSubmitDialog = false }
            }
        )
    }

    if (showKaizenCreditsDialog) {
        KaizenContributorsDialog(
            state = state,
            text = text,
            onSelectFilter = onSelectReviewFilter,
            onToggleUpvote = onToggleReviewUpvote,
            onOpenSubmitForm = {
                onClearKaizenError()
                showKaizenSubmitDialog = true
            },
            onMarkShipped = { item -> pendingShipReview = item },
            onDeleteReview = { item ->
                onDeleteKaizen(item.review.id, item.isSharedCommunity)
            },
            onDismiss = { showKaizenCreditsDialog = false }
        )
    }

    val shipTarget = pendingShipReview
    if (shipTarget != null) {
        KaizenShipUpdateDialog(
            item = shipTarget,
            text = text,
            onConfirm = { version ->
                onMarkKaizenShipped(shipTarget.review.id, version, shipTarget.isSharedCommunity)
                pendingShipReview = null
            },
            onDismiss = { pendingShipReview = null }
        )
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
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
