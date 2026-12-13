package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.YouTubeChannel

@Immutable
@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val slotIndex: Int, // 1..5
    val channelId: String,
    val channelTitle: String,
    val channelHandle: String,
    val channelDescription: String = "",
    val thumbnailUrl: String,
    val viewCount: String = "0",
    val subscriberCount: String,
    val videoCount: String = "0",
    val accountEmail: String,
    val accessToken: String,
    val tokenAcquiredAt: Long,
    val lastSyncedAt: Long = tokenAcquiredAt,
    val isEnabledForUpload: Boolean = true,
    val connectionMethod: String = "GOOGLE_OAUTH",
    val customTagSuffix: String = "",
    val defaultPlaylistId: String = "",
    val defaultPlaylistTitle: String = ""
) {
    fun toDomain(): YouTubeChannel = YouTubeChannel(
        slotIndex = slotIndex,
        channelId = channelId,
        title = channelTitle,
        handle = channelHandle,
        description = channelDescription,
        thumbnailUrl = thumbnailUrl,
        viewCount = viewCount,
        subscriberCount = subscriberCount,
        videoCount = videoCount,
        accountEmail = accountEmail,
        tokenAcquiredAt = tokenAcquiredAt,
        lastSyncedAt = lastSyncedAt,
        isEnabledForUpload = isEnabledForUpload,
        connectionMethod = connectionMethod,
        customTagSuffix = customTagSuffix,
        defaultPlaylistId = defaultPlaylistId,
        defaultPlaylistTitle = defaultPlaylistTitle
    )
}
