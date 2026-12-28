package com.example.core.database.proof

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProofDao {
    @Query(
        """
        SELECT * FROM document_signatures
        WHERE isDeleted = 0
        ORDER BY signedAt DESC
        """
    )
    fun observeAllSignatures(): Flow<List<DocumentSignatureEntity>>

    @Query(
        """
        SELECT * FROM document_signatures
        WHERE refType = :refType AND refId = :refId AND isDeleted = 0
        ORDER BY signedAt DESC
        """
    )
    fun observeSignatures(refType: String, refId: String): Flow<List<DocumentSignatureEntity>>

    @Query("SELECT * FROM document_signatures WHERE id = :id LIMIT 1")
    suspend fun getSignatureById(id: String): DocumentSignatureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSignature(entity: DocumentSignatureEntity)

    @Query(
        """
        UPDATE document_signatures
        SET isDeleted = 1, updatedAt = :updatedAt, updatedBy = :actor, syncStatus = 'PENDING'
        WHERE id = :id
        """
    )
    suspend fun softDeleteSignature(id: String, updatedAt: Long, actor: String)

    @Query(
        """
        SELECT * FROM proof_photos
        WHERE isDeleted = 0
        ORDER BY capturedAt DESC
        """
    )
    fun observeAllPhotos(): Flow<List<ProofPhotoEntity>>

    @Query(
        """
        SELECT * FROM proof_photos
        WHERE refType = :refType AND refId = :refId AND isDeleted = 0
        ORDER BY capturedAt DESC
        """
    )
    fun observePhotos(refType: String, refId: String): Flow<List<ProofPhotoEntity>>

    @Query("SELECT * FROM proof_photos WHERE id = :id LIMIT 1")
    suspend fun getPhotoById(id: String): ProofPhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhoto(entity: ProofPhotoEntity)

    @Query(
        """
        UPDATE proof_photos
        SET isDeleted = 1, updatedAt = :updatedAt, updatedBy = :actor, syncStatus = 'PENDING'
        WHERE id = :id
        """
    )
    suspend fun softDeletePhoto(id: String, updatedAt: Long, actor: String)
}
