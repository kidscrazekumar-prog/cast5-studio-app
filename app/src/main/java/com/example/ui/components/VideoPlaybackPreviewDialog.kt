package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.repository.PickedThumbnailMeta
import com.example.data.repository.PickedVideoMeta
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import kotlinx.coroutines.delay

enum class PreviewDialogTab {
    PLAYBACK,
    THUMBNAIL
}

@Composable
fun VideoPlaybackPreviewDialog(
    video: PickedVideoMeta?,
    videoPreviewBitmap: Bitmap?,
    thumbnail: PickedThumbnailMeta?,
    thumbnailPreviewBitmap: Bitmap?,
    title: String,
    isShortMode: Boolean,
    privacyStatus: String,
    enabledChannelCount: Int,
    channelName: String,
    text: StudioText,
    initialTab: PreviewDialogTab,
    onChangeVideo: () -> Unit,
    onChangeThumbnail: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .testTag("video_preview_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = text.previewDialogTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = text.previewReadinessSummary(enabledChannelCount, privacyStatus),
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_video_preview_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = text.closeLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Tab Selector (Video Playback vs Thumbnail Check)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == PreviewDialogTab.PLAYBACK,
                        onClick = { selectedTab = PreviewDialogTab.PLAYBACK },
                        label = {
                            Text(
                                text = text.tabVideoPlayback,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("preview_tab_playback")
                    )
                    FilterChip(
                        selected = selectedTab == PreviewDialogTab.THUMBNAIL,
                        onClick = { selectedTab = PreviewDialogTab.THUMBNAIL },
                        label = {
                            Text(
                                text = text.tabThumbnailPreview,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f),
                            selectedLabelColor = MaterialTheme.colorScheme.tertiary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("preview_tab_thumbnail")
                    )
                }

                if (selectedTab == PreviewDialogTab.PLAYBACK) {
                    VideoPlaybackStage(
                        video = video,
                        videoPreviewBitmap = videoPreviewBitmap,
                        isShortMode = isShortMode,
                        text = text
                    )
                } else {
                    ThumbnailReviewStage(
                        video = video,
                        videoPreviewBitmap = videoPreviewBitmap,
                        thumbnail = thumbnail,
                        thumbnailPreviewBitmap = thumbnailPreviewBitmap,
                        title = title,
                        isShortMode = isShortMode,
                        channelName = channelName,
                        text = text,
                        onChangeThumbnail = {
                            onDismiss()
                            onChangeThumbnail()
                        }
                    )
                }

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            if (selectedTab == PreviewDialogTab.THUMBNAIL && video == null) {
                                onChangeThumbnail()
                            } else {
                                onChangeVideo()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_change_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (selectedTab == PreviewDialogTab.THUMBNAIL && video == null) {
                                text.changeThumbnailBtn
                            } else {
                                text.changeVideo
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_video_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = text.previewDoneBtn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPlaybackStage(
    video: PickedVideoMeta?,
    videoPreviewBitmap: Bitmap?,
    isShortMode: Boolean,
    text: StudioText
) {
    if (video == null) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = text.previewNoVideoSelected,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var videoViewRef by remember(video.uri) { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember(video.uri) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(video.uri) { mutableStateOf(false) }
    var isPlaying by remember(video.uri) { mutableStateOf(false) }
    var hasCompleted by remember(video.uri) { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var hasError by remember(video.uri) { mutableStateOf(false) }
    var totalDurationMs by remember(video.uri) { mutableLongStateOf(video.durationMs.coerceAtLeast(0L)) }
    var currentPositionMs by remember(video.uri) { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember(video.uri) { mutableLongStateOf(0L) }

    val togglePlayPause = {
        val vv = videoViewRef
        if (vv != null && isPrepared && !hasError) {
            if (isPlaying) {
                vv.pause()
                isPlaying = false
            } else {
                if (hasCompleted) {
                    vv.seekTo(0)
                    currentPositionMs = 0L
                    hasCompleted = false
                }
                vv.start()
                isPlaying = true
            }
        }
    }

    val toggleMute: () -> Unit = {
        val nextMuted = !isMuted
        isMuted = nextMuted
        runCatching {
            val vol = if (nextMuted) 0f else 1f
            mediaPlayerRef?.setVolume(vol, vol)
        }
    }

    DisposableEffect(lifecycleOwner, video.uri) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                videoViewRef?.let { vv ->
                    if (vv.isPlaying) {
                        vv.pause()
                        isPlaying = false
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mediaPlayerRef = null
            runCatching {
                videoViewRef?.stopPlayback()
            }
            videoViewRef = null
        }
    }

    LaunchedEffect(isPlaying, isPrepared, video.uri) {
        while (isPlaying && isPrepared) {
            val vv = videoViewRef
            if (vv != null && !isScrubbing) {
                runCatching {
                    currentPositionMs = vv.currentPosition.toLong().coerceAtLeast(0L)
                }
            }
            delay(250L)
        }
    }

    val aspectRatio = remember(video.width, video.height) {
        if (video.width > 0 && video.height > 0) {
            (video.width.toFloat() / video.height.toFloat()).coerceIn(0.5f, 2.2f)
        } else {
            16f / 9f
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 360.dp)
                .clip(MaterialTheme.shapes.large)
                .background(Color(0xFF07080D))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = togglePlayPause
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!hasError) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            videoViewRef = this
                            setVideoURI(video.uri)
                            setOnPreparedListener { mp ->
                                mediaPlayerRef = mp
                                isPrepared = true
                                hasError = false
                                val dur = mp.duration.toLong()
                                if (dur > 0L) totalDurationMs = dur
                                val vol = if (isMuted) 0f else 1f
                                runCatching { mp.setVolume(vol, vol) }
                                start()
                                isPlaying = true
                            }
                            setOnCompletionListener {
                                isPlaying = false
                                hasCompleted = true
                                currentPositionMs = totalDurationMs
                            }
                            setOnErrorListener { _, _, _ ->
                                isPlaying = false
                                isPrepared = false
                                hasError = true
                                true
                            }
                        }
                    },
                    update = { vv ->
                        if (videoViewRef !== vv) {
                            videoViewRef = vv
                        }
                    },
                    modifier = Modifier
                        .aspectRatio(aspectRatio)
                        .heightIn(max = 360.dp)
                )
            }

            if ((!isPrepared || hasError) && videoPreviewBitmap != null) {
                val frameImg = remember(videoPreviewBitmap) { videoPreviewBitmap.asImageBitmap() }
                Image(
                    bitmap = frameImg,
                    contentDescription = video.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (hasError) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color.Black.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                ) {
                    Text(
                        text = text.previewPlaybackError,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else if (!isPlaying) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hasCompleted) Icons.Filled.Replay else Icons.Filled.PlayArrow,
                            contentDescription = if (hasCompleted) text.replayDesc else text.playDesc,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            if (isShortMode) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.90f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = text.shortsBadgeLabel,
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Player Controls Bar
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val displayPosMs = if (isScrubbing) scrubPositionMs else currentPositionMs
                val maxSliderMs = totalDurationMs.coerceAtLeast(1000L)
                Slider(
                    value = displayPosMs.coerceIn(0L, maxSliderMs).toFloat(),
                    onValueChange = { next ->
                        isScrubbing = true
                        scrubPositionMs = next.toLong()
                    },
                    onValueChangeFinished = {
                        val target = scrubPositionMs.coerceIn(0L, maxSliderMs)
                        currentPositionMs = target
                        hasCompleted = false
                        runCatching {
                            videoViewRef?.seekTo(target.toInt())
                        }
                        isScrubbing = false
                    },
                    valueRange = 0f..maxSliderMs.toFloat(),
                    enabled = isPrepared && !hasError,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_seek_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = togglePlayPause,
                            enabled = isPrepared && !hasError,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("video_play_pause_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    isPlaying -> Icons.Filled.Pause
                                    hasCompleted -> Icons.Filled.Replay
                                    else -> Icons.Filled.PlayArrow
                                },
                                contentDescription = when {
                                    isPlaying -> text.pauseDesc
                                    hasCompleted -> text.replayDesc
                                    else -> text.playDesc
                                },
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${formatDuration(displayPosMs)} / ${formatDuration(totalDurationMs)}",
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = toggleMute,
                        enabled = !hasError,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("video_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (isMuted) text.unmuteDesc else text.muteDesc,
                            tint = if (isMuted) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        // Video File Metadata Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = video.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val resPart = if (video.width > 0 && video.height > 0) "${video.width}×${video.height} • " else ""
            Text(
                text = "$resPart${formatFileSize(video.sizeBytes)}",
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun ThumbnailReviewStage(
    video: PickedVideoMeta?,
    videoPreviewBitmap: Bitmap?,
    thumbnail: PickedThumbnailMeta?,
    thumbnailPreviewBitmap: Bitmap?,
    title: String,
    isShortMode: Boolean,
    channelName: String,
    text: StudioText,
    onChangeThumbnail: () -> Unit
) {
    val activeBitmap = thumbnailPreviewBitmap ?: videoPreviewBitmap
    val displayTitle = title.trim().ifBlank { text.feedPreviewUntitled }
    val durationLabel = when {
        isShortMode -> text.shortsBadgeLabel
        video != null && video.durationMs > 0L -> formatDuration(video.durationMs)
        else -> "00:00"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.large)
                .background(Color(0xFF07080D)),
            contentAlignment = Alignment.Center
        ) {
            if (activeBitmap != null) {
                val img = remember(activeBitmap) { activeBitmap.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = thumbnail?.displayName ?: displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (thumbnail != null) {
                val context = LocalContext.current
                val req = remember(thumbnail.uri) {
                    ImageRequest.Builder(context)
                        .data(thumbnail.uri)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = thumbnail.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = text.previewNoThumbnailYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = Color.Black.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = durationLabel,
                    style = MonoMetricStyle,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (thumbnail != null) {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.90f)
                } else {
                    Color.Black.copy(alpha = 0.72f)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = if (thumbnail != null) text.previewThumbnailSourceCustom else text.previewThumbnailSourceFrame,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (thumbnail != null) MaterialTheme.colorScheme.onTertiary else Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // Title & Channel Look Check + Swap Thumbnail CTA
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isShortMode && !displayTitle.contains("#short", ignoreCase = true) && title.isNotBlank()) {
                        "$displayTitle #Shorts"
                    } else {
                        displayTitle
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = channelName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (thumbnail != null && (thumbnail.width > 0 || thumbnail.sizeBytes > 0L)) {
                        Text(
                            text = text.thumbSpecsLabel(
                                thumbnail.width,
                                thumbnail.height,
                                if (thumbnail.sizeBytes > 0L) formatFileSize(thumbnail.sizeBytes) else ""
                            ),
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onChangeThumbnail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("preview_change_thumbnail_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (thumbnail != null) text.changeThumbnailBtn else text.addThumbnailBtn)
                }
            }
        }
    }
}
