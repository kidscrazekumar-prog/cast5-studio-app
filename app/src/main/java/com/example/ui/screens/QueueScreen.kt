package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.ChannelUploadTaskEntity
import com.example.data.local.PlaylistAttachStatus
import com.example.data.local.ThumbnailUploadStatus
import com.example.data.local.UploadBatchWithTasks
import com.example.data.local.UploadTaskStatus
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatTimestamp
import com.example.util.FacebookShareHelper
import java.io.File

private enum class QueueFilterMode {
    ALL,
    ACTIVE,
    FAILED,
    SHORTS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QueueScreen(
    batches: List<UploadBatchWithTasks>,
    text: StudioText,
    onRetryTask: (String) -> Unit,
    onRetryThumbnail: (String) -> Unit,
    onRetryPlaylist: (String) -> Unit = {},
    onCancelTask: (String) -> Unit,
    onCancelBatch: (String) -> Unit,
    onDeleteBatch: (String) -> Unit,
    onClearCompleted: () -> Unit,
    onScheduleFbReminder: (UploadBatchWithTasks) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(QueueFilterMode.ALL) }

    val filteredBatches = remember(batches, searchQuery, selectedFilter) {
        val cleanQuery = searchQuery.trim()
        batches.filter { item ->
            val matchesFilter = when (selectedFilter) {
                QueueFilterMode.ALL -> true
                QueueFilterMode.ACTIVE -> item.tasks.any {
                    it.status == UploadTaskStatus.QUEUED.name ||
                        it.status == UploadTaskStatus.INITIALIZING.name ||
                        it.status == UploadTaskStatus.UPLOADING.name
                }
                QueueFilterMode.FAILED -> item.tasks.any {
                    it.status == UploadTaskStatus.FAILED.name ||
                        it.status == UploadTaskStatus.CANCELLED.name ||
                        it.thumbnailStatus == ThumbnailUploadStatus.FAILED.name ||
                        it.playlistStatus == PlaylistAttachStatus.FAILED.name
                }
                QueueFilterMode.SHORTS -> item.batch.isShort
            }
            val matchesQuery = if (cleanQuery.isBlank()) {
                true
            } else {
                item.batch.title.contains(cleanQuery, ignoreCase = true) ||
                    item.tasks.any { it.channelTitle.contains(cleanQuery, ignoreCase = true) }
            }
            matchesFilter && matchesQuery
        }
    }
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = text.queueTitle,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (batches.isNotEmpty()) {
                        TextButton(
                            onClick = onClearCompleted,
                            modifier = Modifier.testTag("clear_completed_button")
                        ) {
                            Text(text.clearCompleted)
                        }
                    }
                }
            }

            if (batches.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.RocketLaunch,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(
                                text = text.queueEmptyTitle,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = text.queueEmptyDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item(key = "search_and_filters", contentType = "filters") {
                    val allTasks = remember(batches) { batches.flatMap { it.tasks } }
                    val activeTasksCount = remember(allTasks) {
                        allTasks.count {
                            it.status == UploadTaskStatus.QUEUED.name ||
                                it.status == UploadTaskStatus.INITIALIZING.name ||
                                it.status == UploadTaskStatus.UPLOADING.name
                        }
                    }
                    val doneTasksCount = remember(allTasks) {
                        allTasks.count { it.status == UploadTaskStatus.COMPLETED.name }
                    }
                    val failedTasksCount = remember(allTasks) {
                        allTasks.count { it.status == UploadTaskStatus.FAILED.name }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${text.queueSummaryActive}: $activeTasksCount",
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${text.queueSummaryDone}: $doneTasksCount",
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${text.queueSummaryFailed}: $failedTasksCount",
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(text.queueSearchHint) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = text.queueSearchHint) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = text.closeLabel)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("queue_search_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                QueueFilterMode.ALL to text.queueFilterAll,
                                QueueFilterMode.ACTIVE to text.queueFilterActive,
                                QueueFilterMode.FAILED to text.queueFilterFailed,
                                QueueFilterMode.SHORTS to text.queueFilterShorts
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = selectedFilter == mode,
                                    onClick = { selectedFilter = mode },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("queue_filter_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (filteredBatches.isEmpty()) {
                    item(key = "filter_empty", contentType = "empty") {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = text.queueFilterEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredBatches,
                        key = { it.batch.batchId },
                        contentType = { "batch" }
                    ) { batchWithTasks ->
                        BatchCard(
                            item = batchWithTasks,
                            text = text,
                            onRetryTask = onRetryTask,
                            onRetryThumbnail = onRetryThumbnail,
                            onRetryPlaylist = onRetryPlaylist,
                            onCancelTask = onCancelTask,
                            onCancelBatch = { onCancelBatch(batchWithTasks.batch.batchId) },
                            onDeleteBatch = { onDeleteBatch(batchWithTasks.batch.batchId) },
                            onScheduleFbReminder = { onScheduleFbReminder(batchWithTasks) },
                            onShareVideoToFb = {
                                val batch = batchWithTasks.batch
                                val file = File(batch.localFilePath)
                                if (!file.exists()) {
                                    onShowMessage(text.fbFileMissingMsg)
                                } else {
                                    val caption = FacebookShareHelper.buildFacebookCaption(
                                        title = batch.title,
                                        description = batch.description,
                                        tagsCsv = batch.tagsCsv,
                                        isShortOrReel = batch.isShort
                                    )
                                    val launched = FacebookShareHelper.shareVideoToFacebook(
                                        context = context,
                                        videoUri = Uri.fromFile(file),
                                        mimeType = batch.mimeType,
                                        caption = caption,
                                        chooserTitle = text.shareToFacebookTitle
                                    )
                                    onShowMessage(if (launched) text.fbOpenedCaptionCopiedMsg else text.fbShareFailedMsg)
                                }
                            },
                            onShareLinkToFb = { url, batchTitle, batchDesc, batchTags, isShort ->
                                val caption = FacebookShareHelper.buildFacebookCaption(
                                    title = batchTitle,
                                    description = batchDesc,
                                    tagsCsv = batchTags,
                                    isShortOrReel = isShort
                                )
                                val launched = FacebookShareHelper.shareLinkToFacebook(
                                    context = context,
                                    url = url,
                                    caption = caption,
                                    chooserTitle = text.shareToFacebookTitle
                                )
                                onShowMessage(if (launched) text.fbOpenedCaptionCopiedMsg else text.fbShareFailedMsg)
                            },
                            onCopyAllLinks = { linksText, count ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("YouTube Links", linksText))
                                onShowMessage(text.copiedAllLinksMsg(count))
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchCard(
    item: UploadBatchWithTasks,
    text: StudioText,
    onRetryTask: (String) -> Unit,
    onRetryThumbnail: (String) -> Unit,
    onRetryPlaylist: (String) -> Unit,
    onCancelTask: (String) -> Unit,
    onCancelBatch: () -> Unit,
    onDeleteBatch: () -> Unit,
    onScheduleFbReminder: () -> Unit,
    onShareVideoToFb: () -> Unit,
    onShareLinkToFb: (url: String, title: String, desc: String, tags: String, isShort: Boolean) -> Unit,
    onCopyAllLinks: (String, Int) -> Unit
) {
    val batch = item.batch
    val sortedTasks = remember(item.tasks) { item.tasks.sortedBy { it.slotIndex } }
    val doneCount = remember(sortedTasks) {
        sortedTasks.count { it.status == UploadTaskStatus.COMPLETED.name }
    }
    val hasActiveTasks = remember(sortedTasks) {
        sortedTasks.any {
            it.status == UploadTaskStatus.QUEUED.name ||
                it.status == UploadTaskStatus.INITIALIZING.name ||
                it.status == UploadTaskStatus.UPLOADING.name
        }
    }
    val completedLinks = remember(sortedTasks) {
        sortedTasks.filter {
            it.status == UploadTaskStatus.COMPLETED.name &&
                !it.uploadedVideoId.isNullOrBlank() &&
                it.uploadedVideoId != "uploaded"
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = batch.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${formatFileSize(batch.fileSizeBytes)} • ${batch.privacyStatus.uppercase()} • ${formatTimestamp(batch.createdAt)}",
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (batch.publishAtEpochMs != null) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = text.scheduledBadgePrefix,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${text.scheduledBadgePrefix}: ${formatTimestamp(batch.publishAtEpochMs)}",
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    if (batch.isShort) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = text.shortsBadgeLabel,
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (!batch.thumbnailLocalPath.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = text.thumbnailBadgeLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = text.thumbnailBadgeLabel,
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "$doneCount/${sortedTasks.size}",
                            style = MonoMetricStyle,
                            color = if (doneCount == sortedTasks.size) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (hasActiveTasks) {
                        IconButton(
                            onClick = onCancelBatch,
                            modifier = Modifier.testTag("cancel_batch_${batch.batchId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cancel,
                                contentDescription = text.cancelBatchDesc,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(onClick = onDeleteBatch) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete batch",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            sortedTasks.forEach { task ->
                key(task.taskId) {
                    ChannelTaskRow(
                        task = task,
                        hasStagedThumbnail = !batch.thumbnailLocalPath.isNullOrBlank(),
                        text = text,
                        onRetry = { onRetryTask(task.taskId) },
                        onRetryThumbnail = { onRetryThumbnail(task.taskId) },
                        onRetryPlaylist = { onRetryPlaylist(task.taskId) },
                        onCancel = { onCancelTask(task.taskId) }
                    )
                }
            }

            val hasLocalFile = remember(batch.localFilePath) {
                batch.localFilePath.isNotBlank() && File(batch.localFilePath).exists()
            }
            val canScheduleFbRemind = hasLocalFile &&
                batch.publishAtEpochMs != null &&
                batch.publishAtEpochMs > System.currentTimeMillis() + 60_000L

            if (hasLocalFile || completedLinks.isNotEmpty() || canScheduleFbRemind) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasLocalFile) {
                        OutlinedButton(
                            onClick = onShareVideoToFb,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("share_fb_video_${batch.batchId}")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text.shareFbVideoQueueBtn)
                        }
                    }
                    if (canScheduleFbRemind) {
                        OutlinedButton(
                            onClick = onScheduleFbReminder,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("remind_fb_batch_${batch.batchId}")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text.remindFbBatchBtn)
                        }
                    }
                    if (completedLinks.isNotEmpty()) {
                        val primaryVideoId = completedLinks.first().uploadedVideoId
                        OutlinedButton(
                            onClick = {
                                onShareLinkToFb(
                                    "https://youtu.be/$primaryVideoId",
                                    batch.title,
                                    batch.description,
                                    batch.tagsCsv,
                                    batch.isShort
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("share_fb_link_${batch.batchId}")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text.shareFbLinkQueueBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                val formatted = completedLinks.joinToString("\n") { t ->
                                    "${t.channelTitle}: https://youtu.be/${t.uploadedVideoId}"
                                }
                                onCopyAllLinks(formatted, completedLinks.size)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("copy_all_links_${batch.batchId}")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${text.copyAllLinksBtn} (${completedLinks.size})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelTaskRow(
    task: ChannelUploadTaskEntity,
    hasStagedThumbnail: Boolean,
    text: StudioText,
    onRetry: () -> Unit,
    onRetryThumbnail: () -> Unit,
    onRetryPlaylist: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val statusEnum = runCatching { UploadTaskStatus.valueOf(task.status) }
        .getOrDefault(UploadTaskStatus.QUEUED)

    val statusLabel = when (statusEnum) {
        UploadTaskStatus.QUEUED -> text.statusQueued
        UploadTaskStatus.INITIALIZING -> text.statusInitializing
        UploadTaskStatus.UPLOADING -> text.statusUploading
        UploadTaskStatus.COMPLETED -> text.statusCompleted
        UploadTaskStatus.FAILED -> text.statusFailed
        UploadTaskStatus.CANCELLED -> text.statusCancelled
    }

    val statusColor = when (statusEnum) {
        UploadTaskStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
        UploadTaskStatus.FAILED -> MaterialTheme.colorScheme.primary
        UploadTaskStatus.UPLOADING, UploadTaskStatus.INITIALIZING -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val avatarRequest = remember(context, task.channelThumbnailUrl) {
                ImageRequest.Builder(context)
                    .data(task.channelThumbnailUrl)
                    .size(102, 102)
                    .crossfade(false)
                    .build()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = avatarRequest,
                    contentDescription = task.channelTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "0${task.slotIndex} • ${task.channelTitle}",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor
                    )
                }

                when (statusEnum) {
                    UploadTaskStatus.COMPLETED -> {
                        val videoId = task.uploadedVideoId
                        val canRetryThumb = hasStagedThumbnail &&
                            task.thumbnailStatus == ThumbnailUploadStatus.FAILED.name &&
                            !videoId.isNullOrBlank() &&
                            videoId != "uploaded"
                        val canRetryPlaylist = task.targetPlaylistId.isNotBlank() &&
                            task.playlistStatus == PlaylistAttachStatus.FAILED.name &&
                            !videoId.isNullOrBlank() &&
                            videoId != "uploaded"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (canRetryThumb) {
                                OutlinedButton(
                                    onClick = onRetryThumbnail,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("retry_thumb_${task.taskId}")
                                ) {
                                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(text.retryThumbnailBtn)
                                }
                            }
                            if (canRetryPlaylist) {
                                OutlinedButton(
                                    onClick = onRetryPlaylist,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("retry_playlist_${task.taskId}")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.PlaylistAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(text.retryPlaylistBtn)
                                }
                            }
                            if (!videoId.isNullOrBlank() && videoId != "uploaded") {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            "https://youtu.be/$videoId".toUri()
                                        )
                                        runCatching {
                                            context.startActivity(intent)
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                "https://youtu.be/$videoId",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text(text.openOnYoutube)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = statusLabel,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                    UploadTaskStatus.FAILED, UploadTaskStatus.CANCELLED -> {
                        OutlinedButton(
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("retry_task_${task.taskId}")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(text.retry)
                        }
                    }
                    UploadTaskStatus.QUEUED, UploadTaskStatus.INITIALIZING, UploadTaskStatus.UPLOADING -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${task.progressPercent}%",
                                style = MonoMetricStyle,
                                color = statusColor
                            )
                            OutlinedButton(
                                onClick = onCancel,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("cancel_task_${task.taskId}")
                            ) {
                                Text(text.cancelUploadBtn)
                            }
                        }
                    }
                }
            }

            if (statusEnum == UploadTaskStatus.UPLOADING || statusEnum == UploadTaskStatus.INITIALIZING) {
                LinearProgressIndicator(
                    progress = { (task.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.small),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            }

            if (task.targetPlaylistTitle.isNotBlank()) {
                val pStatus = runCatching { PlaylistAttachStatus.valueOf(task.playlistStatus) }
                    .getOrDefault(PlaylistAttachStatus.NONE)
                val pText = when (pStatus) {
                    PlaylistAttachStatus.APPLIED -> text.playlistAppliedBadge(task.targetPlaylistTitle)
                    PlaylistAttachStatus.FAILED -> text.playlistFailedBadge(task.targetPlaylistTitle)
                    PlaylistAttachStatus.NONE -> text.playlistPendingBadge(task.targetPlaylistTitle)
                }
                val pColor = when (pStatus) {
                    PlaylistAttachStatus.APPLIED -> MaterialTheme.colorScheme.tertiary
                    PlaylistAttachStatus.FAILED -> MaterialTheme.colorScheme.secondary
                    PlaylistAttachStatus.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (pStatus == PlaylistAttachStatus.APPLIED) {
                            Icons.AutoMirrored.Filled.PlaylistAddCheck
                        } else {
                            Icons.AutoMirrored.Filled.PlaylistAdd
                        },
                        contentDescription = null,
                        tint = pColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = pText,
                        style = MaterialTheme.typography.labelSmall,
                        color = pColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if ((statusEnum == UploadTaskStatus.FAILED || statusEnum == UploadTaskStatus.CANCELLED) &&
                !task.resumableSessionUri.isNullOrBlank() &&
                task.progressPercent > 0
            ) {
                Text(
                    text = text.resumingCheckpointNote(task.progressPercent),
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if ((statusEnum == UploadTaskStatus.FAILED || statusEnum == UploadTaskStatus.COMPLETED) &&
                !task.errorMessage.isNullOrBlank()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = if (statusEnum == UploadTaskStatus.FAILED) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = task.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statusEnum == UploadTaskStatus.FAILED) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
