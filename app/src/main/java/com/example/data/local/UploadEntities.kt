package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class UploadTaskStatus {
    QUEUED,
    INITIALIZING,
    UPLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class ThumbnailUploadStatus {
    NONE,
    APPLIED,
    FAILED
}

enum class PlaylistAttachStatus {
    NONE,
    APPLIED,
    FAILED
}

@Immutable
@Entity(tableName = "upload_batches")
data class UploadBatchEntity(
    @PrimaryKey val batchId: String,
    val localFilePath: String,
    val originalFileName: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val durationMs: Long,
    val title: String,
    val description: String,
    val tagsCsv: String,
    val privacyStatus: String, // "public", "unlisted", "private"
    val categoryId: String,
    val madeForKids: Boolean,
    val publishAtEpochMs: Long? = null,
    val thumbnailLocalPath: String? = null,
    val isShort: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "channel_upload_tasks",
    foreignKeys = [
        ForeignKey(
            entity = UploadBatchEntity::class,
            parentColumns = ["batchId"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["batchId"])]
)
data class ChannelUploadTaskEntity(
    @PrimaryKey val taskId: String,
    val batchId: String,
    val slotIndex: Int,
    val channelId: String,
    val channelTitle: String,
    val channelThumbnailUrl: String,
    val status: String = UploadTaskStatus.QUEUED.name,
    val progressPercent: Int = 0,
    val uploadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val uploadedVideoId: String? = null,
    val errorMessage: String? = null,
    val thumbnailStatus: String = ThumbnailUploadStatus.NONE.name,
    val resumableSessionUri: String? = null,
    val targetPlaylistId: String = "",
    val targetPlaylistTitle: String = "",
    val playlistStatus: String = PlaylistAttachStatus.NONE.name,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
data class UploadBatchWithTasks(
    @Embedded val batch: UploadBatchEntity,
    @Relation(
        parentColumn = "batchId",
        entityColumn = "batchId"
    )
    val tasks: List<ChannelUploadTaskEntity>
)

@Immutable
@Entity(tableName = "metadata_templates")
data class MetadataTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val titlePrefix: String,
    val descriptionTemplate: String,
    val tagsCsv: String,
    val categoryId: String,
    val isShort: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
