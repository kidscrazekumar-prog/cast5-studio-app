package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ai.PreFlightEvaluation
import com.example.data.local.ChannelEntity
import com.example.data.local.MetadataTemplateEntity
import com.example.ui.components.MetadataTemplatesDialog
import com.example.ui.components.PlaylistPickerDialog
import com.example.ui.components.PreviewDialogTab
import com.example.ui.components.VideoPlaybackPreviewDialog
import com.example.ui.model.StudioText
import com.example.ui.model.YOUTUBE_CATEGORIES
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatScheduledDateTime
import com.example.util.FacebookShareHelper
import com.example.ui.viewmodel.PreFlightUiState
import com.example.ui.viewmodel.StudioUiState
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UploadHubScreen(
    state: StudioUiState,
    text: StudioText,
    onVideoPicked: (android.net.Uri) -> Unit,
    onThumbnailPicked: (android.net.Uri) -> Unit,
    onClearThumbnail: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onPrivacyChange: (String) -> Unit,
    onScheduledAtChange: (Long) -> Unit,
    onCategoryChange: (String) -> Unit,
    onMadeForKidsChange: (Boolean) -> Unit,
    onShortModeChange: (Boolean) -> Unit,
    onScheduleFbReminderChange: (Boolean) -> Unit,
    onScheduleFbOnly: () -> Unit,
    onShowMessage: (String) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onClearDraft: () -> Unit,
    onSaveTemplate: (String) -> Unit,
    onApplyTemplate: (MetadataTemplateEntity) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismissDuplicateWarning: () -> Unit,
    onConfirmDuplicateUpload: () -> Unit,
    onDismissExpiredTokenDialog: () -> Unit,
    onToggleChannel: (Int, Boolean) -> Unit,
    onOpenSlotLink: (Int) -> Unit,
    onOpenPlaylistPicker: (Int) -> Unit = {},
    onRefreshPlaylists: (Int) -> Unit = {},
    onSelectPlaylist: (Int, String, String) -> Unit = { _, _, _ -> },
    onDismissPlaylistPicker: () -> Unit = {},
    onNavigateToChannels: () -> Unit,
    onRunPreFlightCheck: () -> Unit,
    onApplyAiSuggestions: (PreFlightEvaluation) -> Unit,
    onReportPreFlight: (String) -> Unit,
    onStartUpload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onVideoPicked(uri)
    }
    val thumbnailPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onThumbnailPicked(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Proceed with upload regardless of notification grant
        onStartUpload()
    }
    val fbReminderNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onScheduleFbOnly()
    }

    val channelMap = remember(state.channels) { state.channels.associateBy { it.slotIndex } }
    val enabledCount = remember(state.channels) { state.channels.count { it.isEnabledForUpload } }
    var categoryExpanded by remember { mutableStateOf(false) }
    var showFeedPreview by remember { mutableStateOf(false) }
    var showMoreOptions by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var previewDialogTab by remember { mutableStateOf<PreviewDialogTab?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Compact Studio Readiness Strip (replaces tall image hero so video upload is immediate)
            item(key = "hero_banner", contentType = "banner") {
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = text.heroBadge,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                (1..5).forEach { slot ->
                                    val ch = channelMap[slot]
                                    val dotColor = when {
                                        ch == null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        ch.isEnabledForUpload -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.secondary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = text.channelsReadyCount(state.channels.size),
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (state.channels.size < 5) {
                            TextButton(
                                onClick = onNavigateToChannels,
                                modifier = Modifier.height(40.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(text.connectBtn)
                            }
                        }
                    }
                }
            }

            // STEP 01: Media & Format (Video Picker + Format Chips + Thumbnail + Optional Feed Preview)
            item(key = "step_media_format", contentType = "step_media") {
                val video = state.selectedVideo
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = text.stepMediaTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (state.isShortMode) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = if (state.isShortMode) text.shortsBadgeLabel else "16:9",
                                    style = MonoMetricStyle,
                                    color = if (state.isShortMode) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Video Dropzone
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.5.dp,
                                    color = if (video != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    if (video == null) {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    } else {
                                        previewDialogTab = PreviewDialogTab.PLAYBACK
                                    }
                                }
                                .testTag("pick_video_card")
                        ) {
                            if (video == null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 22.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.VideoFile,
                                                contentDescription = text.pickVideoTitle,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = text.pickVideoTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = text.pickVideoSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(108.dp)
                                                .height(68.dp)
                                                .clip(MaterialTheme.shapes.small)
                                                .background(MaterialTheme.colorScheme.surface)
                                                .clickable { previewDialogTab = PreviewDialogTab.PLAYBACK }
                                                .testTag("video_preview_play_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val bmp = state.videoPreviewBitmap
                                            if (bmp != null) {
                                                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                                                Image(
                                                    bitmap = imageBitmap,
                                                    contentDescription = video.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.Movie,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.72f),
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PlayArrow,
                                                        contentDescription = text.playDesc,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = video.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${formatFileSize(video.sizeBytes)} • ${formatDuration(video.durationMs)}",
                                                style = MonoMetricStyle,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            if (video.isAutoShortEligible) {
                                                Surface(
                                                    shape = MaterialTheme.shapes.small,
                                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "${text.shortDetectedBadge} (${video.width}×${video.height})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { previewDialogTab = PreviewDialogTab.PLAYBACK },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("preview_video_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = text.previewVideoBtn,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                videoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("change_video_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = text.changeVideo,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val caption = FacebookShareHelper.buildFacebookCaption(
                                                title = state.title.ifBlank { video.displayName.substringBeforeLast('.') },
                                                description = state.description,
                                                tagsCsv = state.tagsCsv,
                                                isShortOrReel = state.isShortMode
                                            )
                                            val launched = FacebookShareHelper.shareVideoToFacebook(
                                                context = context,
                                                videoUri = video.uri,
                                                mimeType = video.mimeType,
                                                caption = caption,
                                                chooserTitle = text.shareToFacebookTitle
                                            )
                                            onShowMessage(if (launched) text.fbOpenedCaptionCopiedMsg else text.fbShareFailedMsg)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .testTag("share_facebook_now_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = text.shareFacebookBtn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Format Selector (Standard Video vs Shorts)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = text.uploadModeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !state.isShortMode,
                                    onClick = { onShortModeChange(false) },
                                    label = { Text(text.modeStandardVideo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_standard_chip")
                                )
                                FilterChip(
                                    selected = state.isShortMode,
                                    onClick = { onShortModeChange(true) },
                                    label = { Text(text.modeYoutubeShort, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Smartphone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f),
                                        selectedLabelColor = MaterialTheme.colorScheme.tertiary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_short_chip")
                                )
                            }
                            if (state.isShortMode) {
                                Text(
                                    text = text.shortHelperNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                val picked = state.selectedVideo
                                if (picked != null && picked.width > 0 && !picked.isPortraitOrSquare) {
                                    Text(
                                        text = text.shortRatioWarning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (picked != null && picked.exceedsShortDuration) {
                                    Text(
                                        text = text.shortDurationWarning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                        // Inline Custom Thumbnail Selector
                        CustomThumbnailCard(
                            thumb = state.selectedThumbnail,
                            thumbnailPreviewBitmap = state.thumbnailPreviewBitmap,
                            isShortMode = state.isShortMode,
                            text = text,
                            onPickThumbnail = {
                                thumbnailPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPreviewThumbnail = { previewDialogTab = PreviewDialogTab.THUMBNAIL },
                            onClearThumbnail = onClearThumbnail
                        )

                        if (state.selectedVideo != null || state.title.isNotBlank() || state.thumbnailPreviewBitmap != null) {
                            TextButton(
                                onClick = { showFeedPreview = !showFeedPreview },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .testTag("toggle_feed_preview_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (showFeedPreview) text.hideFeedPreviewBtn else text.showFeedPreviewBtn)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (showFeedPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            AnimatedVisibility(visible = showFeedPreview) {
                                YouTubeFeedPreviewCard(
                                    state = state,
                                    text = text,
                                    onPreviewMedia = {
                                        previewDialogTab = if (state.selectedVideo != null) {
                                            PreviewDialogTab.PLAYBACK
                                        } else {
                                            PreviewDialogTab.THUMBNAIL
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // STEP 02: Video Details, Visibility, Schedule & Collapsible More Options
            item(key = "metadata_text_fields", contentType = "metadata_fields") {
                val selectedCategory = YOUTUBE_CATEGORIES.firstOrNull { it.id == state.categoryId }
                    ?: YOUTUBE_CATEGORIES.first()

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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = text.stepDetailsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.title.isNotBlank() || state.description.isNotBlank() || state.selectedVideo != null) {
                                TextButton(
                                    onClick = onClearDraft,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.testTag("clear_draft_button")
                                ) {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(text.clearDraftBtn)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = text.draftAutoSavedBadge,
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { showTemplatesDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("open_templates_button")
                            ) {
                                Icon(Icons.Filled.Bookmarks, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${text.templatesBtn} (${state.templates.size})")
                            }
                        }

                        val focusManager = LocalFocusManager.current
                        AdaptiveExpandingTextField(
                            value = state.title,
                            onValueChange = onTitleChange,
                            label = text.labelTitle,
                            maxLength = 100,
                            allowNewLines = false,
                            minLines = 1,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            supportingText = { currentText ->
                                Text("${currentText.length}/100", style = MonoMetricStyle)
                            },
                            testTag = "video_title_input"
                        )

                        AdaptiveExpandingTextField(
                            value = state.description,
                            onValueChange = onDescriptionChange,
                            label = text.labelDescription,
                            maxLength = 5000,
                            allowNewLines = true,
                            minLines = 2,
                            maxLines = 8,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Default
                            ),
                            supportingText = { currentText ->
                                Text("${currentText.length}/5000", style = MonoMetricStyle)
                            },
                            testTag = "video_description_input"
                        )

                        AdaptiveExpandingTextField(
                            value = state.tagsCsv,
                            onValueChange = onTagsChange,
                            label = text.labelTags,
                            maxLength = 500,
                            allowNewLines = false,
                            minLines = 1,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            testTag = "video_tags_input"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                        Text(
                            text = text.labelPrivacy,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("public", text.privacyPublic, Icons.Outlined.Public),
                                Triple("unlisted", text.privacyUnlisted, Icons.Outlined.VisibilityOff),
                                Triple("private", text.privacyPrivate, Icons.Outlined.Lock),
                                Triple("scheduled", text.privacyScheduled, Icons.Outlined.Schedule)
                            ).forEach { (key, label, icon) ->
                                FilterChip(
                                    selected = state.privacyStatus == key,
                                    onClick = { onPrivacyChange(key) },
                                    label = { Text(label) },
                                    leadingIcon = {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("privacy_chip_$key")
                                )
                            }
                        }

                        AnimatedVisibility(visible = state.privacyStatus == "scheduled") {
                            val defaultScheduledMs = remember(state.scheduledAtEpochMs) {
                                state.scheduledAtEpochMs ?: (System.currentTimeMillis() + 2 * 60 * 60 * 1000L)
                            }
                            SchedulePickerPanel(
                                scheduledAtEpochMs = defaultScheduledMs,
                                scheduleFbReminderWithUpload = state.scheduleFbReminderWithUpload,
                                hasSelectedVideo = state.selectedVideo != null,
                                isStaging = state.isStagingUpload,
                                text = text,
                                onScheduledAtChange = onScheduledAtChange,
                                onScheduleFbReminderChange = onScheduleFbReminderChange,
                                onScheduleFbOnly = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        fbReminderNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onScheduleFbOnly()
                                    }
                                }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                        // Collapsible More Options (Category, Made for Kids, Wi-Fi Only)
                        Surface(
                            onClick = { showMoreOptions = !showMoreOptions },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_more_options_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = text.moreOptionsTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = buildString {
                                            append(selectedCategory.label(state.language))
                                            if (state.madeForKids) append(" • Kids")
                                            if (state.wifiOnlyUpload) append(" • ${text.wifiOnlyChip}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (showMoreOptions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = text.moreOptionsTitle,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(visible = showMoreOptions) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                ExposedDropdownMenuBox(
                                    expanded = categoryExpanded,
                                    onExpandedChange = { categoryExpanded = it }
                                ) {
                                    OutlinedTextField(
                                        value = selectedCategory.label(state.language),
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(text.labelCategory) },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = categoryExpanded,
                                        onDismissRequest = { categoryExpanded = false }
                                    ) {
                                        YOUTUBE_CATEGORIES.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat.label(state.language)) },
                                                onClick = {
                                                    onCategoryChange(cat.id)
                                                    categoryExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = text.labelMadeForKids,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                                    )
                                    Switch(
                                        checked = state.madeForKids,
                                        onCheckedChange = onMadeForKidsChange,
                                        modifier = Modifier.testTag("made_for_kids_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Wifi,
                                            contentDescription = text.wifiOnlyChip,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = text.wifiOnlyTitle,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Switch(
                                        checked = state.wifiOnlyUpload,
                                        onCheckedChange = onWifiOnlyChange,
                                        modifier = Modifier.testTag("upload_wifi_only_switch")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // STEP 03 Header + AI Pre-Flight Check
            item(key = "ai_preflight", contentType = "ai_preflight") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = text.stepPublishTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    AiPreFlightScorerCard(
                        preFlightState = state.preFlightState,
                        text = text,
                        onRunCheck = onRunPreFlightCheck,
                        onApplySuggestions = onApplyAiSuggestions,
                        onReportPreFlight = onReportPreFlight
                    )
                }
            }

            // 5-Channel Auto Target Selector
            item(key = "target_channels", contentType = "target_channels") {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = text.targetChannelsTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${enabledCount}/5",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        if (state.channels.isEmpty()) {
                            Text(
                                text = text.noChannelsPrompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onNavigateToChannels,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("go_to_channels_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(text.goToChannels)
                            }
                        } else {
                            (1..5).forEach { slot ->
                                key(slot) {
                                    val channel = channelMap[slot]
                                    TargetChannelRow(
                                        slotIndex = slot,
                                        channel = channel,
                                        text = text,
                                        onToggle = { enabled -> onToggleChannel(slot, enabled) },
                                        onLinkSlot = { onOpenSlotLink(slot) },
                                        onPickPlaylist = { onOpenPlaylistPicker(slot) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Broadcast CTA Button
            item(key = "broadcast_cta", contentType = "cta_button") {
                Button(
                    onClick = {
                        if (enabledCount == 0) {
                            onNavigateToChannels()
                            return@Button
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onStartUpload()
                        }
                    },
                    enabled = !state.isStagingUpload && !state.isCheckingTokens,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("upload_all_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (state.isCheckingTokens || state.isStagingUpload) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(if (state.isCheckingTokens) text.checkingTokensMsg else text.preparingVideo)
                    } else {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = text.uploadNowCta(enabledCount),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showTemplatesDialog) {
        MetadataTemplatesDialog(
            templates = state.templates,
            text = text,
            onSaveTemplate = onSaveTemplate,
            onApplyTemplate = onApplyTemplate,
            onDeleteTemplate = onDeleteTemplate,
            onDismiss = { showTemplatesDialog = false }
        )
    }

    val activePreviewTab = previewDialogTab
    if (activePreviewTab != null) {
        val primaryChannelName = remember(state.channels) {
            state.channels.firstOrNull { it.isEnabledForUpload }?.channelTitle
                ?: state.channels.firstOrNull()?.channelTitle
                ?: text.feedPreviewChannelFallback
        }
        VideoPlaybackPreviewDialog(
            video = state.selectedVideo,
            videoPreviewBitmap = state.videoPreviewBitmap,
            thumbnail = state.selectedThumbnail,
            thumbnailPreviewBitmap = state.thumbnailPreviewBitmap,
            title = state.title,
            isShortMode = state.isShortMode,
            privacyStatus = state.privacyStatus,
            enabledChannelCount = enabledCount,
            channelName = primaryChannelName,
            text = text,
            initialTab = activePreviewTab,
            onChangeVideo = {
                videoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            onChangeThumbnail = {
                thumbnailPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { previewDialogTab = null }
        )
    }

    if (state.showDuplicateWarning) {
        AlertDialog(
            onDismissRequest = onDismissDuplicateWarning,
            title = { Text(text.duplicateTitle) },
            text = { Text(text.duplicateDesc(state.title.ifBlank { state.selectedVideo?.displayName.orEmpty() })) },
            confirmButton = {
                Button(
                    onClick = onConfirmDuplicateUpload,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(text.uploadAnywayBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDuplicateWarning) {
                    Text(text.cancel)
                }
            }
        )
    }

    if (state.expiredTokenChannels.isNotEmpty()) {
        val expiredListText = remember(state.expiredTokenChannels) {
            state.expiredTokenChannels.joinToString("\n") { ch ->
                "• Slot 0${ch.slotIndex}: ${ch.title} (${ch.accountEmail})"
            }
        }
        AlertDialog(
            onDismissRequest = onDismissExpiredTokenDialog,
            title = { Text(text.tokenIssueTitle) },
            text = { Text(text.tokenIssueDesc(expiredListText)) },
            confirmButton = {
                Button(
                    onClick = onDismissExpiredTokenDialog,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(text.goToChannels)
                }
            }
        )
    }

    if (state.playlistPicker.slotIndex != null) {
        PlaylistPickerDialog(
            pickerState = state.playlistPicker,
            text = text,
            onRefresh = onRefreshPlaylists,
            onSelectPlaylist = onSelectPlaylist,
            onOpenReauth = onOpenSlotLink,
            onDismiss = onDismissPlaylistPicker
        )
    }
}

@Composable
private fun CustomThumbnailCard(
    thumb: com.example.data.repository.PickedThumbnailMeta?,
    thumbnailPreviewBitmap: android.graphics.Bitmap?,
    isShortMode: Boolean,
    text: StudioText,
    onPickThumbnail: () -> Unit,
    onPreviewThumbnail: () -> Unit,
    onClearThumbnail: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (thumb == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = text.pickThumbnailTitle,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = text.pickThumbnailTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = text.pickThumbnailSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onPickThumbnail,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("pick_thumbnail_button")
                ) {
                    Text(text.addThumbnailBtn, maxLines = 1)
                }
            }
        } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(68.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onPreviewThumbnail)
                            .testTag("preview_custom_thumbnail_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = thumbnailPreviewBitmap
                        if (bmp != null) {
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = thumb.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val context = LocalContext.current
                            val thumbRequest = remember(thumb.uri) {
                                ImageRequest.Builder(context)
                                    .data(thumb.uri)
                                    .size(360, 204)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = thumbRequest,
                                contentDescription = thumb.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = thumb.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (thumb.sizeBytes > 0L || thumb.width > 0) {
                            Text(
                                text = text.thumbSpecsLabel(
                                    thumb.width,
                                    thumb.height,
                                    if (thumb.sizeBytes > 0L) formatFileSize(thumb.sizeBytes) else ""
                                ),
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (thumb.isOverTwoMb) {
                            Text(
                                text = text.thumbOverLimitNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (!isShortMode && !thumb.isApproximately16By9) {
                            Text(
                                text = text.thumbRatioWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = text.thumbnailReadyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onClearThumbnail,
                        modifier = Modifier.testTag("remove_thumbnail_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = text.removeThumbnailDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onPickThumbnail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("change_thumbnail_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text.changeThumbnailBtn)
                }
            }
        }
}

@Composable
private fun YouTubeFeedPreviewCard(
    state: StudioUiState,
    text: StudioText,
    onPreviewMedia: () -> Unit
) {
    val firstEnabledChannel = remember(state.channels) {
        state.channels.firstOrNull { it.isEnabledForUpload } ?: state.channels.firstOrNull()
    }
    val previewBmp = state.thumbnailPreviewBitmap ?: state.videoPreviewBitmap
    val displayTitle = state.title.trim().ifBlank { text.feedPreviewUntitled }
    val durationLabel = remember(state.selectedVideo, state.isShortMode) {
        when {
            state.isShortMode -> text.shortsBadgeLabel
            state.selectedVideo != null && state.selectedVideo.durationMs > 0L ->
                formatDuration(state.selectedVideo.durationMs)
            else -> "00:00"
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("youtube_feed_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = text.feedPreviewTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = state.privacyStatus.uppercase(),
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(
                        enabled = state.selectedVideo != null || previewBmp != null,
                        onClick = onPreviewMedia
                    )
                    .testTag("feed_preview_media_box"),
                contentAlignment = Alignment.Center
            ) {
                if (previewBmp != null) {
                    val img = remember(previewBmp) { previewBmp.asImageBitmap() }
                    Image(
                        bitmap = img,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    )
                }
                if (state.selectedVideo != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = text.playDesc,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = Color.Black.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = durationLabel,
                        style = MonoMetricStyle,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val context = LocalContext.current
                val avatarUrl = firstEnabledChannel?.thumbnailUrl.orEmpty()
                if (avatarUrl.isNotBlank()) {
                    val avatarReq = remember(context, avatarUrl) {
                        ImageRequest.Builder(context)
                            .data(avatarUrl)
                            .size(96, 96)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = avatarReq,
                        contentDescription = firstEnabledChannel?.channelTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isShortMode && !displayTitle.contains("#short", ignoreCase = true) && state.title.isNotBlank()) {
                            "$displayTitle #Shorts"
                        } else {
                            displayTitle
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = firstEnabledChannel?.channelTitle ?: text.feedPreviewChannelFallback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AdaptiveExpandingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxLength: Int,
    allowNewLines: Boolean,
    minLines: Int = 1,
    maxLines: Int = 5,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    supportingText: (@Composable (String) -> Unit)? = null,
    testTag: String
) {
    val pendingDispatches = remember { ArrayDeque<String>() }
    var fieldValue by remember {
        val initial = value.take(maxLength)
        mutableStateOf(TextFieldValue(text = initial, selection = TextRange(initial.length)))
    }

    LaunchedEffect(value) {
        val normalized = value.take(maxLength)
        if (pendingDispatches.contains(normalized)) {
            while (pendingDispatches.isNotEmpty()) {
                if (pendingDispatches.removeFirst() == normalized) break
            }
            return@LaunchedEffect
        }
        pendingDispatches.clear()
        if (normalized != fieldValue.text) {
            fieldValue = TextFieldValue(
                text = normalized,
                selection = TextRange(normalized.length)
            )
        }
    }

    OutlinedTextField(
        value = fieldValue,
        onValueChange = { incoming ->
            val cleanedText = if (allowNewLines) {
                incoming.text
            } else {
                incoming.text
                    .replace("\r\n", " ")
                    .replace('\n', ' ')
                    .replace('\r', ' ')
            }
            val boundedText = if (cleanedText.length > maxLength) {
                cleanedText.take(maxLength)
            } else {
                cleanedText
            }
            val clampedSelection = TextRange(
                start = incoming.selection.start.coerceIn(0, boundedText.length),
                end = incoming.selection.end.coerceIn(0, boundedText.length)
            )
            val clampedComposition = if (boundedText == incoming.text) {
                incoming.composition
            } else {
                null
            }
            val nextValue = incoming.copy(
                text = boundedText,
                selection = clampedSelection,
                composition = clampedComposition
            )
            val textChanged = nextValue.text != fieldValue.text
            fieldValue = nextValue
            if (textChanged) {
                if (pendingDispatches.size >= 24) {
                    pendingDispatches.removeFirst()
                }
                pendingDispatches.addLast(nextValue.text)
                onValueChange(nextValue.text)
            }
        },
        label = { Text(label) },
        supportingText = supportingText?.let { block -> { block(fieldValue.text) } },
        singleLine = false,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun TargetChannelRow(
    slotIndex: Int,
    channel: ChannelEntity?,
    text: StudioText,
    onToggle: (Boolean) -> Unit,
    onLinkSlot: () -> Unit,
    onPickPlaylist: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (channel != null) 1f else 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (channel != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "0$slotIndex",
                        style = MonoMetricStyle,
                        color = if (channel != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (channel != null) {
                    val context = LocalContext.current
                    val avatarReq = remember(channel.thumbnailUrl) {
                        ImageRequest.Builder(context)
                            .data(channel.thumbnailUrl)
                            .size(108, 108)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = avatarReq,
                        contentDescription = channel.channelTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.channelTitle,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = channel.channelHandle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = channel.isEnabledForUpload,
                        onCheckedChange = onToggle,
                        modifier = Modifier.testTag("toggle_slot_$slotIndex")
                    )
                } else {
                    Text(
                        text = text.emptySlotTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onLinkSlot,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("quick_link_slot_$slotIndex")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(text.connectBtn)
                    }
                }
            }

            if (channel != null && channel.isEnabledForUpload) {
                val hasPlaylist = channel.defaultPlaylistId.isNotBlank() &&
                    channel.defaultPlaylistTitle.isNotBlank()
                Surface(
                    onClick = onPickPlaylist,
                    shape = MaterialTheme.shapes.small,
                    color = if (hasPlaylist) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_playlist_slot_$slotIndex")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasPlaylist) {
                                Icons.AutoMirrored.Filled.PlaylistAddCheck
                            } else {
                                Icons.AutoMirrored.Filled.PlaylistAdd
                            },
                            contentDescription = text.playlistBtnLabel,
                            tint = if (hasPlaylist) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hasPlaylist) {
                                "${text.playlistChipPrefix}: ${channel.defaultPlaylistTitle}"
                            } else {
                                "${text.playlistChipPrefix}: ${text.playlistNoneLabel}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasPlaylist) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = text.changeThumbnailBtn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiPreFlightScorerCard(
    preFlightState: PreFlightUiState,
    text: StudioText,
    onRunCheck: () -> Unit,
    onApplySuggestions: (PreFlightEvaluation) -> Unit,
    onReportPreFlight: (String) -> Unit
) {
    val isLoading = preFlightState is PreFlightUiState.Loading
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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = text.aiPreflightTitle,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = text.aiPreflightTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (preFlightState is PreFlightUiState.Success) {
                    val eval = preFlightState.evaluation
                    TextButton(
                        onClick = {
                            val excerpt = buildString {
                                if (eval.improvedTitle.isNotBlank()) append(eval.improvedTitle)
                                if (eval.summaryNote.isNotBlank()) {
                                    if (isNotEmpty()) append(" | ")
                                    append(eval.summaryNote)
                                }
                            }.ifBlank { "Overall Score: ${eval.overallScore}/100" }
                            onReportPreFlight(excerpt)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("report_preflight_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = text.reportBtnLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = text.reportBtnLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = text.aiPreflightDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onRunCheck,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_preflight_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text.aiChecking)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(text.aiRunCheckBtn)
                }
            }

            when (preFlightState) {
                is PreFlightUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = preFlightState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is PreFlightUiState.Success -> {
                    val eval = preFlightState.evaluation
                    // 0-100 Score Triad
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoreMetricTile(
                            label = text.aiOverallScore,
                            score = eval.overallScore,
                            modifier = Modifier.weight(1f)
                        )
                        ScoreMetricTile(
                            label = text.aiHookScore,
                            score = eval.hookScore,
                            modifier = Modifier.weight(1f)
                        )
                        ScoreMetricTile(
                            label = text.aiSeoScore,
                            score = eval.seoScore,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Yes/No Decision Checks
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        YesNoDecisionPill(label = text.aiCheckHook, passed = eval.titleHookStrong, text = text)
                        YesNoDecisionPill(label = text.aiCheckSeo, passed = eval.seoTagsReady, text = text)
                        YesNoDecisionPill(label = text.aiCheckReady, passed = eval.readyToBroadcast, text = text)
                    }

                    if (eval.summaryNote.isNotBlank()) {
                        Text(
                            text = eval.summaryNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Suggested Title, Tags & Privacy
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${text.aiRecommendedPrivacy}: ${eval.recommendedPrivacy.uppercase()}",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            if (eval.improvedTitle.isNotBlank()) {
                                Text(
                                    text = text.aiSuggestedTitleLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = eval.improvedTitle,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (eval.thumbnailHookText.isNotBlank()) {
                                Text(
                                    text = text.aiThumbnailHookLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = eval.thumbnailHookText,
                                        style = MonoMetricStyle,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (eval.suggestedTags.isNotEmpty()) {
                                Text(
                                    text = text.aiSuggestedTagsLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = eval.suggestedTags.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Button(
                                onClick = { onApplySuggestions(eval) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("apply_ai_suggestions_button")
                            ) {
                                Text(text.aiApplySuggestionsBtn)
                            }
                        }
                    }

                    // Ranked Channels List (sorted highest fitScore first)
                    if (eval.rankedChannels.isNotEmpty()) {
                        Text(
                            text = text.aiChannelFitTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            eval.rankedChannels.forEach { ranked ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = if (ranked.shouldUpload) {
                                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                            }
                                        ) {
                                            Text(
                                                text = "0${ranked.slotIndex}",
                                                style = MonoMetricStyle,
                                                color = if (ranked.shouldUpload) {
                                                    MaterialTheme.colorScheme.tertiary
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ranked.channelTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (ranked.reason.isNotBlank()) {
                                                Text(
                                                    text = ranked.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${ranked.fitScore}%",
                                            style = MonoMetricStyle,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun ScoreMetricTile(
    label: String,
    score: Int,
    modifier: Modifier = Modifier
) {
    val accent = when {
        score >= 75 -> MaterialTheme.colorScheme.tertiary
        score >= 50 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$score/100",
                style = MonoMetricStyle,
                color = accent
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

@Composable
private fun YesNoDecisionPill(
    label: String,
    passed: Boolean,
    text: StudioText
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (passed) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                contentDescription = if (passed) text.aiYes else text.aiNo,
                tint = if (passed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "$label: ${if (passed) text.aiYes else text.aiNo}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchedulePickerPanel(
    scheduledAtEpochMs: Long,
    scheduleFbReminderWithUpload: Boolean,
    hasSelectedVideo: Boolean,
    isStaging: Boolean,
    text: StudioText,
    onScheduledAtChange: (Long) -> Unit,
    onScheduleFbReminderChange: (Boolean) -> Unit,
    onScheduleFbOnly: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = text.scheduleDateTimeLabel,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = text.scheduleDateTimeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = formatScheduledDateTime(scheduledAtEpochMs),
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("scheduled_datetime_display")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("schedule_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(text.schedulePickDateBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("schedule_time_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(text.schedulePickTimeBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {
                        onScheduledAtChange(System.currentTimeMillis() + 2 * 60 * 60 * 1000L)
                    },
                    label = { Text(text.schedulePreset2Hrs) },
                    modifier = Modifier.testTag("schedule_preset_2h")
                )
                AssistChip(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 1)
                            set(Calendar.HOUR_OF_DAY, 18)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onScheduledAtChange(cal.timeInMillis)
                    },
                    label = { Text(text.schedulePresetTomorrow6Pm) },
                    modifier = Modifier.testTag("schedule_preset_tomorrow")
                )
            }

            Text(
                text = text.scheduleHelperNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = text.fbScheduleToggleTitle,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = text.fbScheduleToggleTitle,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = text.fbScheduleToggleDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = scheduleFbReminderWithUpload,
                            onCheckedChange = onScheduleFbReminderChange,
                            modifier = Modifier.testTag("schedule_fb_reminder_switch")
                        )
                    }

                    if (hasSelectedVideo) {
                        OutlinedButton(
                            onClick = onScheduleFbOnly,
                            enabled = !isStaging,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("schedule_fb_only_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text.scheduleFbOnlyBtn)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val localCal = remember(scheduledAtEpochMs) {
            Calendar.getInstance().apply { timeInMillis = scheduledAtEpochMs }
        }
        val initialUtcMillis = remember(scheduledAtEpochMs) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCal.get(Calendar.YEAR),
                    localCal.get(Calendar.MONTH),
                    localCal.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val todayUtcMidnight = remember {
            val now = Calendar.getInstance()
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis >= todayUtcMidnight
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedUtc = datePickerState.selectedDateMillis
                        if (selectedUtc != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = selectedUtc
                            }
                            val updatedLocal = Calendar.getInstance().apply {
                                timeInMillis = scheduledAtEpochMs
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onScheduledAtChange(updatedLocal.timeInMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(text.confirmSet)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentCal = remember(scheduledAtEpochMs) {
            Calendar.getInstance().apply { timeInMillis = scheduledAtEpochMs }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(text.schedulePickTimeBtn) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updatedLocal = Calendar.getInstance().apply {
                            timeInMillis = scheduledAtEpochMs
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onScheduledAtChange(updatedLocal.timeInMillis)
                        showTimePicker = false
                    }
                ) {
                    Text(text.confirmSet)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(text.cancel)
                }
            }
        )
    }
}
