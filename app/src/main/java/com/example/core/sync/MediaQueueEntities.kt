package com.example.core.sync

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Separate media upload queue so compressed ~150-200 KB bill/damage/proof photos
 * never block urgent text/number sync deltas.
 */
@Entity(tableName = "media_upload_queue")
data class MediaUploadQueueEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val sha256Hash: String,
    val localPath: String,
    val entityType: String,
    val entityId: String,
    val compressedSizeBytes: Long,
    val mimeType: String,
    val uploadStatus: String, // PENDING | UPLOADED | FAILED
    val createdAt: Long
)

@Dao
interface MediaUploadQueueDao {
    @Query("SELECT * FROM media_upload_queue WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MediaUploadQueueEntity>>

    @Query("SELECT * FROM media_upload_queue WHERE sha256Hash = :hash AND isDeleted = 0 LIMIT 1")
    suspend fun findByHash(hash: String): MediaUploadQueueEntity?

    @Query("SELECT * FROM media_upload_queue WHERE uploadStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPending(): List<MediaUploadQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MediaUploadQueueEntity)

    @Query("UPDATE media_upload_queue SET uploadStatus = :status, syncStatus = :syncStatus, updatedAt = :now WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, syncStatus: String, now: Long)
}
