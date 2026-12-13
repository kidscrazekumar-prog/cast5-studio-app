package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY slotIndex ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels ORDER BY slotIndex ASC")
    suspend fun getAllChannelsOnce(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE slotIndex = :slotIndex LIMIT 1")
    suspend fun getChannelBySlot(slotIndex: Int): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Query("UPDATE channels SET isEnabledForUpload = :enabled WHERE slotIndex = :slotIndex")
    suspend fun setChannelEnabled(slotIndex: Int, enabled: Boolean)

    @Query("UPDATE channels SET accessToken = :token, tokenAcquiredAt = :acquiredAt WHERE slotIndex = :slotIndex")
    suspend fun updateToken(slotIndex: Int, token: String, acquiredAt: Long)

    @Query("UPDATE channels SET customTagSuffix = :suffix WHERE slotIndex = :slotIndex")
    suspend fun updateCustomTagSuffix(slotIndex: Int, suffix: String)

    @Query(
        "UPDATE channels SET defaultPlaylistId = :playlistId, defaultPlaylistTitle = :playlistTitle " +
            "WHERE slotIndex = :slotIndex"
    )
    suspend fun updateDefaultPlaylist(slotIndex: Int, playlistId: String, playlistTitle: String)

    @Query("DELETE FROM channels WHERE slotIndex = :slotIndex")
    suspend fun deleteChannelBySlot(slotIndex: Int)
}

@Dao
interface UploadDao {
    @Transaction
    @Query("SELECT * FROM upload_batches ORDER BY createdAt DESC")
    fun observeBatchesWithTasks(): Flow<List<UploadBatchWithTasks>>

    @Transaction
    @Query("SELECT * FROM upload_batches WHERE batchId = :batchId LIMIT 1")
    suspend fun getBatchWithTasks(batchId: String): UploadBatchWithTasks?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: UploadBatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<ChannelUploadTaskEntity>)

    @Query(
        "UPDATE channel_upload_tasks SET status = :status, progressPercent = :progressPercent, " +
            "uploadedBytes = :uploadedBytes, totalBytes = :totalBytes, uploadedVideoId = :uploadedVideoId, " +
            "errorMessage = :errorMessage, thumbnailStatus = :thumbnailStatus, " +
            "playlistStatus = :playlistStatus, updatedAt = :updatedAt " +
            "WHERE taskId = :taskId"
    )
    suspend fun updateTaskState(
        taskId: String,
        status: String,
        progressPercent: Int,
        uploadedBytes: Long,
        totalBytes: Long,
        uploadedVideoId: String?,
        errorMessage: String?,
        thumbnailStatus: String = ThumbnailUploadStatus.NONE.name,
        playlistStatus: String = PlaylistAttachStatus.NONE.name,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE channel_upload_tasks SET thumbnailStatus = :thumbnailStatus, errorMessage = :errorMessage, " +
            "updatedAt = :updatedAt WHERE taskId = :taskId"
    )
    suspend fun updateThumbnailState(
        taskId: String,
        thumbnailStatus: String,
        errorMessage: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE channel_upload_tasks SET playlistStatus = :playlistStatus, errorMessage = :errorMessage, " +
            "updatedAt = :updatedAt WHERE taskId = :taskId"
    )
    suspend fun updatePlaylistState(
        taskId: String,
        playlistStatus: String,
        errorMessage: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE channel_upload_tasks SET resumableSessionUri = :sessionUri, updatedAt = :updatedAt " +
            "WHERE taskId = :taskId"
    )
    suspend fun updateSessionUri(
        taskId: String,
        sessionUri: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE channel_upload_tasks SET status = 'CANCELLED', errorMessage = :reason, updatedAt = :updatedAt " +
            "WHERE taskId = :taskId AND status IN ('QUEUED', 'INITIALIZING', 'UPLOADING')"
    )
    suspend fun markTaskCancelled(
        taskId: String,
        reason: String? = null,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE channel_upload_tasks SET status = 'CANCELLED', errorMessage = :reason, updatedAt = :updatedAt " +
            "WHERE batchId = :batchId AND status IN ('QUEUED', 'INITIALIZING', 'UPLOADING')"
    )
    suspend fun markBatchTasksCancelled(
        batchId: String,
        reason: String? = null,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("SELECT * FROM channel_upload_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): ChannelUploadTaskEntity?

    @Query("DELETE FROM upload_batches WHERE batchId = :batchId")
    suspend fun deleteBatch(batchId: String)

    @Query(
        "SELECT * FROM upload_batches WHERE batchId NOT IN " +
            "(SELECT DISTINCT batchId FROM channel_upload_tasks WHERE status IN ('QUEUED', 'INITIALIZING', 'UPLOADING'))"
    )
    suspend fun getInactiveBatchesOnce(): List<UploadBatchEntity>

    @Query(
        "DELETE FROM upload_batches WHERE batchId NOT IN " +
            "(SELECT DISTINCT batchId FROM channel_upload_tasks WHERE status IN ('QUEUED', 'INITIALIZING', 'UPLOADING'))"
    )
    suspend fun clearCompletedBatches()
}

@Dao
interface MetadataTemplateDao {
    @Query("SELECT * FROM metadata_templates ORDER BY createdAt DESC")
    fun observeAllTemplates(): Flow<List<MetadataTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: MetadataTemplateEntity)

    @Query("DELETE FROM metadata_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: String)
}
