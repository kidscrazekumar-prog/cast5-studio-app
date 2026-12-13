package com.example

import com.example.auth.YouTubeAuthManager
import com.example.data.local.AppLanguage
import com.example.data.local.ChannelEntity
import com.example.data.network.PlaylistItemInsertRequest
import com.example.data.network.PlaylistItemSnippetPayload
import com.example.data.network.PlaylistResourceIdPayload
import com.example.data.network.YouTubeApiClient
import com.example.ui.model.StudioText
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistFeatureUnitTest {

    @Test
    fun parsePlaylistsJson_parsesItemsAndSkipsBlankIds() {
        val sampleJson = """
            {
              "items": [
                {
                  "id": "PL12345",
                  "snippet": {
                    "title": "Tech Reviews",
                    "thumbnails": {
                      "medium": { "url": "https://example.com/med.jpg" }
                    }
                  },
                  "contentDetails": { "itemCount": 14 },
                  "status": { "privacyStatus": "public" }
                },
                {
                  "id": "",
                  "snippet": { "title": "Ignored Empty" }
                },
                {
                  "id": "PL99999",
                  "snippet": { "title": "" },
                  "contentDetails": { "itemCount": 0 },
                  "status": { "privacyStatus": "unlisted" }
                }
              ]
            }
        """.trimIndent()

        val client = YouTubeApiClient()
        val parsed = client.parsePlaylistsJson(sampleJson)

        assertEquals(2, parsed.size)
        assertEquals("PL12345", parsed[0].id)
        assertEquals("Tech Reviews", parsed[0].title)
        assertEquals(14, parsed[0].itemCount)
        assertEquals("public", parsed[0].privacyStatus)
        assertEquals("https://example.com/med.jpg", parsed[0].thumbnailUrl)

        assertEquals("PL99999", parsed[1].id)
        assertEquals("Untitled Playlist", parsed[1].title)
        assertEquals("unlisted", parsed[1].privacyStatus)
    }

    @Test
    fun playlistItemInsertRequest_serializesExpectedYouTubeSchema() {
        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter(PlaylistItemInsertRequest::class.java)
        val json = adapter.toJson(
            PlaylistItemInsertRequest(
                snippet = PlaylistItemSnippetPayload(
                    playlistId = "PLabc123",
                    resourceId = PlaylistResourceIdPayload(
                        kind = "youtube#video",
                        videoId = "vid_xyz789"
                    )
                )
            )
        )
        assertTrue(json.contains("\"playlistId\":\"PLabc123\""))
        assertTrue(json.contains("\"kind\":\"youtube#video\""))
        assertTrue(json.contains("\"videoId\":\"vid_xyz789\""))
    }

    @Test
    fun youtubeAuthScopes_includesPlaylistWriteScope() {
        val scopeUris = YouTubeAuthManager.YOUTUBE_SCOPE_URIS
        assertTrue(scopeUris.contains("https://www.googleapis.com/auth/youtube.upload"))
        assertTrue(scopeUris.contains("https://www.googleapis.com/auth/youtube.readonly"))
        assertTrue(scopeUris.contains("https://www.googleapis.com/auth/youtube.force-ssl"))
    }

    @Test
    fun channelEntity_toDomainPreservesDefaultPlaylist() {
        val entity = ChannelEntity(
            slotIndex = 1,
            channelId = "UC123",
            channelTitle = "Tech Hindi",
            channelHandle = "@techhindi",
            thumbnailUrl = "https://example.com/avatar.png",
            subscriberCount = "1000",
            accountEmail = "creator@gmail.com",
            accessToken = "tok",
            tokenAcquiredAt = 1000L,
            defaultPlaylistId = "PL_TECH_1",
            defaultPlaylistTitle = "Phone Reviews"
        )
        val domain = entity.toDomain()
        assertEquals("PL_TECH_1", domain.defaultPlaylistId)
        assertEquals("Phone Reviews", domain.defaultPlaylistTitle)
    }

    @Test
    fun studioStrings_hasBilingualPlaylistLabels() {
        val hi = StudioText(AppLanguage.HINDI)
        val en = StudioText(AppLanguage.ENGLISH)
        assertTrue(hi.playlistPickerTitle("Tech").contains("Tech"))
        assertTrue(en.playlistPickerTitle("Tech").contains("Tech"))
        assertTrue(hi.playlistAppliedBadge("Vlogs").contains("Vlogs"))
        assertTrue(en.playlistAppliedBadge("Vlogs").contains("Vlogs"))
        assertTrue(hi.playlistReauthNotice.contains("Re-auth"))
        assertTrue(en.playlistReauthNotice.contains("Re-auth"))
    }
}
