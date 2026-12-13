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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.R
import com.example.data.model.YouTubeChannel
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatSubscriberCount
import com.example.ui.viewmodel.ChannelsUiState

@Composable
fun ChannelsScreen(
    state: ChannelsUiState,
    text: StudioText,
    onOpenSlotLink: (Int) -> Unit,
    onRefreshMetadata: (Int) -> Unit,
    onToggleChannel: (Int, Boolean) -> Unit,
    onUpdateCustomSuffix: (Int, String) -> Unit,
    onOpenPlaylistPicker: (Int) -> Unit = {},
    onRemoveChannel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val channelMap = remember(state.channels) { state.channels.associateBy { it.slotIndex } }
    var editingSuffixChannel by remember { mutableStateOf<YouTubeChannel?>(null) }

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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = text.channelsHeaderTitle,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = text.channelsHeaderDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.channels.isEmpty()) {
                item(key = "empty_banner", contentType = "empty_banner") {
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
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tv,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = text.emptyChannelsTip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            items(
                count = 5,
                key = { it },
                contentType = { "channel_slot" }
            ) { idx ->
                val slot = idx + 1
                val channel = channelMap[slot]
                ChannelSlotCard(
                    slotIndex = slot,
                    channel = channel,
                    isRefreshing = state.refreshingSlot == slot,
                    text = text,
                    onConnect = { onOpenSlotLink(slot) },
                    onRefresh = { onRefreshMetadata(slot) },
                    onToggle = { enabled -> onToggleChannel(slot, enabled) },
                    onEditSuffix = { if (channel != null) editingSuffixChannel = channel },
                    onPickPlaylist = { onOpenPlaylistPicker(slot) },
                    onRemove = { onRemoveChannel(slot) }
                )
            }

            item(key = "bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(12.dp)) }
        }
    }

    val suffixTarget = editingSuffixChannel
    if (suffixTarget != null) {
        var suffixInput by remember(suffixTarget.slotIndex) { mutableStateOf(suffixTarget.customTagSuffix) }
        AlertDialog(
            onDismissRequest = { editingSuffixChannel = null },
            title = { Text("${text.channelSuffixTitle} • 0${suffixTarget.slotIndex}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = suffixTarget.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(
                        value = suffixInput,
                        onValueChange = { suffixInput = it.take(120) },
                        label = { Text(text.channelSuffixHint) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_suffix_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCustomSuffix(suffixTarget.slotIndex, suffixInput)
                        editingSuffixChannel = null
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(text.saveLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSuffixChannel = null }) {
                    Text(text.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelSlotCard(
    slotIndex: Int,
    channel: YouTubeChannel?,
    isRefreshing: Boolean,
    text: StudioText,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onEditSuffix: () -> Unit,
    onPickPlaylist: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (channel != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.large
            )
    ) {
        if (channel == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "0$slotIndex",
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = text.emptySlotTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = text.emptySlotSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onConnect,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("connect_slot_button_$slotIndex"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.connectBtn)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val context = LocalContext.current
                    val avatarRequest = remember(context, channel.thumbnailUrl) {
                        ImageRequest.Builder(context)
                            .data(channel.thumbnailUrl)
                            .size(144, 144)
                            .crossfade(false)
                            .build()
                    }
                    Box {
                        AsyncImage(
                            model = avatarRequest,
                            contentDescription = channel.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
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
                                    text = text.slotLabel(slotIndex),
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${text.viewsCountLabel(formatSubscriberCount(channel.viewCount))} • ${text.subscribersLabel(formatSubscriberCount(channel.subscriberCount))} • ${text.videoCountLabel(channel.videoCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = channel.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${channel.handle} • ${channel.accountEmail}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (channel.customTagSuffix.isNotBlank()) {
                            Text(
                                text = channel.customTagSuffix,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val hasPlaylist = channel.defaultPlaylistId.isNotBlank() &&
                    channel.defaultPlaylistTitle.isNotBlank()
                Surface(
                    onClick = onPickPlaylist,
                    shape = MaterialTheme.shapes.small,
                    color = if (hasPlaylist) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("channel_playlist_button_$slotIndex")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = channel.isEnabledForUpload,
                            onCheckedChange = onToggle,
                            modifier = Modifier.testTag("slot_active_switch_$slotIndex")
                        )
                        Text(
                            text = if (channel.isEnabledForUpload) text.autoUploadOn else text.autoUploadOff,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (channel.isEnabledForUpload) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_slot_button_$slotIndex")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Disconnect channel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditSuffix,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("suffix_slot_button_$slotIndex")
                    ) {
                        Icon(Icons.Filled.Tag, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(text.editSuffixBtn)
                    }
                    OutlinedButton(
                        onClick = onRefresh,
                        enabled = !isRefreshing,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("sync_slot_button_$slotIndex")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(text.syncStatsBtn)
                    }
                    OutlinedButton(
                        onClick = onConnect,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("reauth_slot_button_$slotIndex")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(text.reauthBtn)
                    }
                }
            }
        }
    }
}
