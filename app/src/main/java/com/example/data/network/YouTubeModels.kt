package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class YouTubeChannelsResponse(
    val items: List<YouTubeChannelItem>? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelItem(
    val id: String,
    val snippet: YouTubeChannelSnippet? = null,
    val statistics: YouTubeChannelStatistics? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelSnippet(
    val title: String? = null,
    val description: String? = null,
    val customUrl: String? = null,
    val thumbnails: YouTubeThumbnails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnails(
    val default: YouTubeThumbnail? = null,
    val medium: YouTubeThumbnail? = null,
    val high: YouTubeThumbnail? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnail(
    val url: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelStatistics(
    val viewCount: String? = null,
    val subscriberCount: String? = null,
    val videoCount: String? = null
)

@JsonClass(generateAdapter = true)
data class VideoInsertRequest(
    val snippet: VideoSnippetPayload,
    val status: VideoStatusPayload
)

@JsonClass(generateAdapter = true)
data class VideoSnippetPayload(
    val title: String,
    val description: String,
    val tags: List<String>? = null,
    val categoryId: String
)

@JsonClass(generateAdapter = true)
data class VideoStatusPayload(
    val privacyStatus: String,
    val selfDeclaredMadeForKids: Boolean,
    val publishAt: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoUploadResponse(
    val id: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleApiErrorEnvelope(
    val error: GoogleApiErrorBody? = null
)

@JsonClass(generateAdapter = true)
data class GoogleApiErrorBody(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistsResponse(
    val items: List<YouTubePlaylistApiItem>? = null
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistApiItem(
    val id: String,
    val snippet: YouTubePlaylistSnippet? = null,
    val contentDetails: YouTubePlaylistContentDetails? = null,
    val status: YouTubePlaylistStatus? = null
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistSnippet(
    val title: String? = null,
    val description: String? = null,
    val thumbnails: YouTubeThumbnails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistContentDetails(
    val itemCount: Int? = null
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistStatus(
    val privacyStatus: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaylistItemInsertRequest(
    val snippet: PlaylistItemSnippetPayload
)

@JsonClass(generateAdapter = true)
data class PlaylistItemSnippetPayload(
    val playlistId: String,
    val resourceId: PlaylistResourceIdPayload
)

@JsonClass(generateAdapter = true)
data class PlaylistResourceIdPayload(
    val kind: String = "youtube#video",
    val videoId: String
)

data class YouTubeChannelProfile(
    val channelId: String,
    val title: String,
    val handle: String,
    val description: String,
    val thumbnailUrl: String,
    val viewCount: String = "0",
    val subscriberCount: String,
    val videoCount: String
)

class YouTubeApiException(
    val httpCode: Int,
    override val message: String
) : Exception(message)
