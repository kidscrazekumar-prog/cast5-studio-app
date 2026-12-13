package com.example.data.repository

import android.content.Context
import com.example.auth.YouTubeAuthManager
import com.example.data.local.AppDatabase
import com.example.data.local.ChannelDao
import com.example.data.local.ChannelEntity
import com.example.data.model.YouTubeChannel
import com.example.data.model.YouTubePlaylistItem
import com.example.data.network.YouTubeApiClient
import com.example.data.network.YouTubeApiException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChannelRepository(
    private val context: Context,
    private val channelDao: ChannelDao = AppDatabase.getInstance(context).channelDao(),
    private val apiClient: YouTubeApiClient = YouTubeApiClient()
) {
    val connectedChannels: Flow<List<YouTubeChannel>> =
        channelDao.observeAllChannels().map { entities -> entities.map { it.toDomain() } }

    suspend fun linkChannelWithToken(
        slotIndex: Int,
        accountEmail: String,
        accessToken: String,
        connectionMethod: String
    ): Result<YouTubeChannel> {
        val cleanToken = accessToken.trim()
        val existing = channelDao.getChannelBySlot(slotIndex)
        return apiClient.fetchMyChannel(cleanToken).map { profile ->
            val now = System.currentTimeMillis()
            val sameChannel = existing != null && existing.channelId == profile.channelId
            val entity = ChannelEntity(
                slotIndex = slotIndex,
                channelId = profile.channelId,
                channelTitle = profile.title,
                channelHandle = profile.handle,
                channelDescription = profile.description,
                thumbnailUrl = profile.thumbnailUrl,
                viewCount = profile.viewCount,
                subscriberCount = profile.subscriberCount,
                videoCount = profile.videoCount,
                accountEmail = accountEmail.ifBlank { profile.handle },
                accessToken = cleanToken,
                tokenAcquiredAt = now,
                lastSyncedAt = now,
                isEnabledForUpload = existing?.isEnabledForUpload ?: true,
                connectionMethod = connectionMethod,
                customTagSuffix = if (sameChannel) existing?.customTagSuffix.orEmpty() else "",
                defaultPlaylistId = if (sameChannel) existing?.defaultPlaylistId.orEmpty() else "",
                defaultPlaylistTitle = if (sameChannel) existing?.defaultPlaylistTitle.orEmpty() else ""
            )
            channelDao.upsertChannel(entity)
            entity.toDomain()
        }
    }

    suspend fun refreshChannelMetadata(slotIndex: Int): Result<YouTubeChannel> {
        val existing = channelDao.getChannelBySlot(slotIndex)
            ?: return Result.failure(IllegalStateException("Channel slot $slotIndex is empty."))

        val refreshedToken = YouTubeAuthManager.trySilentTokenRefresh(
            context = context,
            accountEmail = existing.accountEmail
        )
        val activeToken = refreshedToken ?: existing.accessToken
        val acquiredAt = if (refreshedToken != null) System.currentTimeMillis() else existing.tokenAcquiredAt

        return apiClient.fetchMyChannel(activeToken).map { profile ->
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                channelId = profile.channelId,
                channelTitle = profile.title,
                channelHandle = profile.handle,
                channelDescription = profile.description,
                thumbnailUrl = profile.thumbnailUrl,
                viewCount = profile.viewCount,
                subscriberCount = profile.subscriberCount,
                videoCount = profile.videoCount,
                accessToken = activeToken,
                tokenAcquiredAt = acquiredAt,
                lastSyncedAt = now
            )
            channelDao.upsertChannel(updated)
            updated.toDomain()
        }
    }

    suspend fun refreshAllChannelsMetadata(): Result<Int> {
        val channels = channelDao.getAllChannelsOnce()
        if (channels.isEmpty()) return Result.success(0)

        val results = coroutineScope {
            channels.map { ch ->
                async { refreshChannelMetadata(ch.slotIndex) }
            }.awaitAll()
        }
        val succeeded = results.count { it.isSuccess }
        return if (succeeded > 0) {
            Result.success(succeeded)
        } else {
            val firstError = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                ?: IllegalStateException("Unable to refresh channel stats.")
            Result.failure(firstError)
        }
    }

    suspend fun setChannelEnabled(slotIndex: Int, enabled: Boolean) {
        channelDao.setChannelEnabled(slotIndex, enabled)
    }

    suspend fun updateCustomTagSuffix(slotIndex: Int, suffix: String) {
        channelDao.updateCustomTagSuffix(slotIndex, suffix.trim().take(120))
    }

    suspend fun fetchChannelPlaylists(slotIndex: Int): Result<List<YouTubePlaylistItem>> {
        val existing = channelDao.getChannelBySlot(slotIndex)
            ?: return Result.failure(IllegalStateException("Channel slot $slotIndex is empty."))

        var activeToken = existing.accessToken
        var refreshedNow = false
        val ageMs = System.currentTimeMillis() - existing.tokenAcquiredAt
        if (ageMs > 40 * 60 * 1000L) {
            val refreshed = YouTubeAuthManager.trySilentTokenRefresh(
                context = context,
                accountEmail = existing.accountEmail
            )
            if (!refreshed.isNullOrBlank()) {
                activeToken = refreshed
                refreshedNow = true
                channelDao.updateToken(
                    slotIndex = existing.slotIndex,
                    token = refreshed,
                    acquiredAt = System.currentTimeMillis()
                )
            }
        }

        val initialResult = apiClient.fetchMyPlaylists(activeToken)
        val err = initialResult.exceptionOrNull()
        if (!refreshedNow && err is YouTubeApiException && err.httpCode == 401) {
            val refreshed = YouTubeAuthManager.trySilentTokenRefresh(
                context = context,
                accountEmail = existing.accountEmail
            )
            if (!refreshed.isNullOrBlank()) {
                channelDao.updateToken(
                    slotIndex = existing.slotIndex,
                    token = refreshed,
                    acquiredAt = System.currentTimeMillis()
                )
                return apiClient.fetchMyPlaylists(refreshed)
            }
        }
        return initialResult
    }

    suspend fun updateDefaultPlaylist(slotIndex: Int, playlistId: String, playlistTitle: String) {
        val cleanId = playlistId.trim()
        val cleanTitle = if (cleanId.isBlank()) "" else playlistTitle.trim().take(120)
        channelDao.updateDefaultPlaylist(slotIndex, cleanId, cleanTitle)
    }

    suspend fun verifyAndRefreshTokens(slotIndices: List<Int>): List<YouTubeChannel> {
        val channels = channelDao.getAllChannelsOnce().filter { it.slotIndex in slotIndices }
        val expiredChannels = mutableListOf<YouTubeChannel>()
        val now = System.currentTimeMillis()
        for (channel in channels) {
            var activeToken = channel.accessToken
            val ageMs = now - channel.tokenAcquiredAt
            if (ageMs > 40 * 60 * 1000L) {
                val refreshed = YouTubeAuthManager.trySilentTokenRefresh(
                    context = context,
                    accountEmail = channel.accountEmail
                )
                if (!refreshed.isNullOrBlank()) {
                    activeToken = refreshed
                    channelDao.updateToken(
                        slotIndex = channel.slotIndex,
                        token = refreshed,
                        acquiredAt = System.currentTimeMillis()
                    )
                    continue
                }
                // Check if existing token is still accepted by YouTube before staging a large file
                val check = apiClient.fetchMyChannel(activeToken)
                val err = check.exceptionOrNull()
                if (err is com.example.data.network.YouTubeApiException && err.httpCode == 401) {
                    expiredChannels += channel.toDomain()
                }
            }
        }
        return expiredChannels
    }

    suspend fun disconnectChannel(slotIndex: Int) {
        channelDao.deleteChannelBySlot(slotIndex)
    }
}
