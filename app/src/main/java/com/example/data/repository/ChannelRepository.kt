package com.example.data.repository

import android.content.Context
import com.example.auth.YouTubeAuthManager
import com.example.data.local.AppDatabase
import com.example.data.local.ChannelDao
import com.example.data.local.ChannelEntity
import com.example.data.model.YouTubeChannel
import com.example.data.network.YouTubeApiClient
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
        return apiClient.fetchMyChannel(cleanToken).map { profile ->
            val now = System.currentTimeMillis()
            val entity = ChannelEntity(
                slotIndex = slotIndex,
                channelId = profile.channelId,
                channelTitle = profile.title,
                channelHandle = profile.handle,
                channelDescription = profile.description,
                thumbnailUrl = profile.thumbnailUrl,
                subscriberCount = profile.subscriberCount,
                videoCount = profile.videoCount,
                accountEmail = accountEmail.ifBlank { profile.handle },
                accessToken = cleanToken,
                tokenAcquiredAt = now,
                lastSyncedAt = now,
                isEnabledForUpload = true,
                connectionMethod = connectionMethod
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

    suspend fun setChannelEnabled(slotIndex: Int, enabled: Boolean) {
        channelDao.setChannelEnabled(slotIndex, enabled)
    }

    suspend fun disconnectChannel(slotIndex: Int) {
        channelDao.deleteChannelBySlot(slotIndex)
    }
}
