package com.example.data.network

import com.example.data.model.YouTubePlaylistItem
import com.example.util.UploadMetadataBuilder
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class YouTubeApiClient(
    private val moshi: Moshi = sharedMoshi,
    private val client: OkHttpClient = sharedClient
) {
    companion object {
        private val sharedMoshi: Moshi = Moshi.Builder().build()
        private val sharedClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    private val channelsAdapter = moshi.adapter(YouTubeChannelsResponse::class.java)
    private val playlistsAdapter = moshi.adapter(YouTubePlaylistsResponse::class.java)
    private val playlistItemInsertAdapter = moshi.adapter(PlaylistItemInsertRequest::class.java)
    private val insertRequestAdapter = moshi.adapter(VideoInsertRequest::class.java)
    private val uploadResponseAdapter = moshi.adapter(YouTubeVideoUploadResponse::class.java)
    private val errorAdapter = moshi.adapter(GoogleApiErrorEnvelope::class.java)

    suspend fun fetchMyChannel(accessToken: String): Result<YouTubeChannelProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&mine=true")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw YouTubeApiException(
                            response.code,
                            parseGoogleError(response.code, bodyStr)
                        )
                    }
                    val parsed = channelsAdapter.fromJson(bodyStr)
                        ?: throw YouTubeApiException(500, "Empty response from YouTube API")
                    val first = parsed.items?.firstOrNull()
                        ?: throw YouTubeApiException(
                            404,
                            "No YouTube channel found on this Google account."
                        )
                    val snippet = first.snippet
                    val thumb = snippet?.thumbnails?.medium?.url
                        ?: snippet?.thumbnails?.high?.url
                        ?: snippet?.thumbnails?.default?.url
                        ?: ""
                    YouTubeChannelProfile(
                        channelId = first.id,
                        title = snippet?.title ?: "YouTube Channel",
                        handle = snippet?.customUrl ?: "@${first.id.take(8)}",
                        description = snippet?.description.orEmpty(),
                        thumbnailUrl = thumb,
                        viewCount = first.statistics?.viewCount ?: "0",
                        subscriberCount = first.statistics?.subscriberCount ?: "0",
                        videoCount = first.statistics?.videoCount ?: "0"
                    )
                }
            }
        }

    suspend fun uploadVideoResumable(
        accessToken: String,
        videoFile: File,
        mimeType: String,
        title: String,
        description: String,
        tags: List<String>,
        categoryId: String,
        privacyStatus: String,
        madeForKids: Boolean,
        publishAt: String? = null,
        existingSessionUri: String? = null,
        onSessionCreated: suspend (String) -> Unit = {},
        shouldCancel: suspend () -> Boolean = { false },
        onProgress: suspend (uploadedBytes: Long, totalBytes: Long, percent: Int) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!videoFile.exists() || videoFile.length() <= 0L) {
                throw YouTubeApiException(400, "Selected video file is missing or empty.")
            }
            val totalSize = videoFile.length()
            val cleanMime = mimeType.ifBlank { "video/mp4" }
            val cleanPublishAt = publishAt?.takeIf { it.isNotBlank() }
            val effectivePrivacy = if (cleanPublishAt != null) "private" else privacyStatus

            var sessionUri: String? = null
            var offset = 0L

            if (!existingSessionUri.isNullOrBlank()) {
                val probeRequest = Request.Builder()
                    .url(existingSessionUri)
                    .header("Content-Range", "bytes */$totalSize")
                    .put(ByteArray(0).toRequestBody(null, 0, 0))
                    .build()

                val probeCompletedId = client.newCall(probeRequest).execute().use { probeResp ->
                    val code = probeResp.code
                    val respBody = probeResp.body?.string().orEmpty()
                    when {
                        code in 200..299 -> {
                            onProgress(totalSize, totalSize, 100)
                            uploadResponseAdapter.fromJson(respBody)?.id ?: "uploaded"
                        }
                        code == 308 -> {
                            sessionUri = existingSessionUri
                            val rangeHeader = probeResp.header("Range")
                            offset = UploadMetadataBuilder.parseResumableNextOffset(rangeHeader, 0L)
                                .coerceIn(0L, totalSize)
                            val percent = ((offset * 100L) / totalSize).toInt().coerceIn(0, 99)
                            onProgress(offset, totalSize, percent)
                            null
                        }
                        code == 404 || code == 410 -> {
                            // Session expired on YouTube; fall through to create a fresh session
                            null
                        }
                        else -> {
                            throw YouTubeApiException(
                                code,
                                parseGoogleError(code, respBody)
                            )
                        }
                    }
                }
                if (probeCompletedId != null) {
                    return@runCatching probeCompletedId
                }
            }

            if (sessionUri.isNullOrBlank()) {
                val payload = VideoInsertRequest(
                    snippet = VideoSnippetPayload(
                        title = title.take(100),
                        description = description.take(5000),
                        tags = tags.takeIf { it.isNotEmpty() },
                        categoryId = categoryId
                    ),
                    status = VideoStatusPayload(
                        privacyStatus = effectivePrivacy,
                        selfDeclaredMadeForKids = madeForKids,
                        publishAt = cleanPublishAt
                    )
                )
                val jsonBody = insertRequestAdapter.toJson(payload)
                val initRequest = Request.Builder()
                    .url("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
                    .header("Authorization", "Bearer $accessToken")
                    .header("X-Upload-Content-Length", totalSize.toString())
                    .header("X-Upload-Content-Type", cleanMime)
                    .post(jsonBody.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .build()

                val createdUri = client.newCall(initRequest).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw YouTubeApiException(
                            response.code,
                            parseGoogleError(response.code, bodyStr)
                        )
                    }
                    response.header("Location")
                        ?: throw YouTubeApiException(500, "YouTube did not return an upload session URL.")
                }
                sessionUri = createdUri
                offset = 0L
                onSessionCreated(createdUri)
            }

            val activeSessionUri = sessionUri!!

            // Stream in 2 MB chunks (multiple of 256 KB per YouTube Resumable Upload specification)
            val chunkSize = 2 * 1024 * 1024
            val buffer = ByteArray(chunkSize)

            FileInputStream(videoFile).use { input ->
                if (offset > 0L) {
                    input.channel.position(offset)
                }
                while (offset < totalSize) {
                    if (!coroutineContext.isActive || shouldCancel()) {
                        throw YouTubeApiException(499, "Upload cancelled")
                    }
                    val bytesToRead = minOf(chunkSize.toLong(), totalSize - offset).toInt()
                    var readTotal = 0
                    while (readTotal < bytesToRead) {
                        val read = input.read(buffer, readTotal, bytesToRead - readTotal)
                        if (read == -1) break
                        readTotal += read
                    }
                    if (readTotal <= 0) break

                    val endInclusive = offset + readTotal - 1
                    val chunkRequest = Request.Builder()
                        .url(activeSessionUri)
                        .header("Content-Range", "bytes $offset-$endInclusive/$totalSize")
                        .put(buffer.toRequestBody(cleanMime.toMediaType(), 0, readTotal))
                        .build()

                    val completedVideoId = client.newCall(chunkRequest).execute().use { chunkResp ->
                        val code = chunkResp.code
                        val respBody = chunkResp.body?.string().orEmpty()
                        when {
                            code == 308 -> {
                                val rangeHeader = chunkResp.header("Range")
                                val nextOffset = UploadMetadataBuilder.parseResumableNextOffset(
                                    rangeHeader,
                                    offset + readTotal
                                ).coerceIn(0L, totalSize)
                                if (nextOffset != offset + readTotal) {
                                    input.channel.position(nextOffset)
                                }
                                offset = nextOffset
                                val percent = ((offset * 100L) / totalSize).toInt().coerceIn(0, 99)
                                onProgress(offset, totalSize, percent)
                                null
                            }
                            code in 200..299 -> {
                                onProgress(totalSize, totalSize, 100)
                                val parsed = uploadResponseAdapter.fromJson(respBody)
                                parsed?.id ?: "uploaded"
                            }
                            else -> {
                                throw YouTubeApiException(
                                    code,
                                    parseGoogleError(code, respBody)
                                )
                            }
                        }
                    }

                    if (completedVideoId != null) {
                        return@runCatching completedVideoId
                    }
                }
            }

            throw YouTubeApiException(500, "Upload stream ended before YouTube confirmed completion.")
        }
    }

    suspend fun uploadThumbnail(
        accessToken: String,
        videoId: String,
        thumbnailFile: File
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!thumbnailFile.exists() || thumbnailFile.length() <= 0L) {
                throw YouTubeApiException(400, "Thumbnail file is missing or empty.")
            }
            val mime = if (thumbnailFile.extension.equals("png", ignoreCase = true)) {
                "image/png"
            } else {
                "image/jpeg"
            }
            val request = Request.Builder()
                .url("https://www.googleapis.com/upload/youtube/v3/thumbnails/set?videoId=$videoId&uploadType=media")
                .header("Authorization", "Bearer $accessToken")
                .post(thumbnailFile.asRequestBody(mime.toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw YouTubeApiException(
                        response.code,
                        parseGoogleError(response.code, bodyStr)
                    )
                }
            }
        }
    }

    suspend fun fetchMyPlaylists(accessToken: String): Result<List<YouTubePlaylistItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("https://www.googleapis.com/youtube/v3/playlists?part=snippet,contentDetails,status&mine=true&maxResults=50")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw YouTubeApiException(
                            response.code,
                            parseGoogleError(response.code, bodyStr)
                        )
                    }
                    parsePlaylistsJson(bodyStr)
                }
            }
        }

    fun parsePlaylistsJson(bodyStr: String): List<YouTubePlaylistItem> {
        val parsed = playlistsAdapter.fromJson(bodyStr)
            ?: throw YouTubeApiException(500, "Empty response from YouTube Playlists API")
        return parsed.items.orEmpty()
            .filter { it.id.isNotBlank() }
            .map { item ->
                val snippet = item.snippet
                val thumb = snippet?.thumbnails?.medium?.url
                    ?: snippet?.thumbnails?.default?.url
                    ?: snippet?.thumbnails?.high?.url
                    ?: ""
                YouTubePlaylistItem(
                    id = item.id,
                    title = snippet?.title?.takeIf { it.isNotBlank() } ?: "Untitled Playlist",
                    itemCount = item.contentDetails?.itemCount ?: 0,
                    privacyStatus = item.status?.privacyStatus ?: "public",
                    thumbnailUrl = thumb
                )
            }
    }

    suspend fun addVideoToPlaylist(
        accessToken: String,
        playlistId: String,
        videoId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPlaylistId = playlistId.trim()
            val cleanVideoId = videoId.trim()
            require(cleanPlaylistId.isNotBlank() && cleanVideoId.isNotBlank()) {
                "Playlist ID and Video ID are required."
            }
            val payload = PlaylistItemInsertRequest(
                snippet = PlaylistItemSnippetPayload(
                    playlistId = cleanPlaylistId,
                    resourceId = PlaylistResourceIdPayload(
                        kind = "youtube#video",
                        videoId = cleanVideoId
                    )
                )
            )
            val jsonBody = playlistItemInsertAdapter.toJson(payload)
            val request = Request.Builder()
                .url("https://www.googleapis.com/youtube/v3/playlistItems?part=snippet")
                .header("Authorization", "Bearer $accessToken")
                .post(jsonBody.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw YouTubeApiException(
                        response.code,
                        parseGoogleError(response.code, bodyStr)
                    )
                }
            }
        }
    }

    private fun parseGoogleError(httpCode: Int, body: String): String {
        val parsedMsg = runCatching {
            errorAdapter.fromJson(body)?.error?.message
        }.getOrNull()
        return when {
            httpCode == 401 -> "Token expired or unauthorized (401). Please re-authorize this channel."
            !parsedMsg.isNullOrBlank() -> "YouTube API ($httpCode): $parsedMsg"
            else -> "YouTube API error ($httpCode)"
        }
    }
}
