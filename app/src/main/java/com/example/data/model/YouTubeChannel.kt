package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class YouTubeChannel(
    val slotIndex: Int,
    val channelId: String,
    val title: String,
    val handle: String,
    val description: String = "",
    val thumbnailUrl: String = "",
    val viewCount: String = "0",
    val subscriberCount: String = "0",
    val videoCount: String = "0",
    val accountEmail: String = "",
    val tokenAcquiredAt: Long = 0L,
    val lastSyncedAt: Long = 0L,
    val isEnabledForUpload: Boolean = true,
    val connectionMethod: String = "GOOGLE_OAUTH",
    val customTagSuffix: String = "",
    val defaultPlaylistId: String = "",
    val defaultPlaylistTitle: String = ""
) {
    val isTokenFresh: Boolean
        get() = tokenAcquiredAt > 0L && (System.currentTimeMillis() - tokenAcquiredAt) < 55 * 60 * 1000L
}

@Immutable
data class YouTubePlaylistItem(
    val id: String,
    val title: String,
    val itemCount: Int = 0,
    val privacyStatus: String = "public",
    val thumbnailUrl: String = ""
)
