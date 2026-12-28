package com.example.core.database.proof

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.sync.MediaCompressor
import com.example.core.types.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ProofRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val proofDao = db.proofDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val signaturesDir: File
        get() = File(appContext.filesDir, "signatures").apply { mkdirs() }

    val proofsDir: File
        get() = File(appContext.filesDir, "proofs").apply { mkdirs() }

    val allSignatures: Flow<List<DocumentSignatureEntity>> = proofDao.observeAllSignatures()
    val allPhotos: Flow<List<ProofPhotoEntity>> = proofDao.observeAllPhotos()

    fun observeSignatures(refType: String, refId: String): Flow<List<DocumentSignatureEntity>> =
        proofDao.observeSignatures(refType, refId)

    fun observePhotos(refType: String, refId: String): Flow<List<ProofPhotoEntity>> =
        proofDao.observePhotos(refType, refId)

    /**
     * Saves a signature Bitmap as a crisp PNG inside `filesDir/signatures/` and records
     * its metadata in Room. Replaces an existing signature for the same (refType, refId, signerRole)
     * when [replaceRoleSignature] is true so re-signing stays clean.
     */
    suspend fun saveSignature(
        refType: String,
        refId: String,
        signerRole: String,
        signerName: String,
        bitmap: Bitmap,
        notes: String? = null,
        replaceExistingId: String? = null,
        actor: String
    ): DocumentSignatureEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val id = replaceExistingId?.takeIf { it.isNotBlank() }
            ?: "sig_${UUID.randomUUID().toString().take(8)}"
        val previous = replaceExistingId?.takeIf { it.isNotBlank() }?.let { proofDao.getSignatureById(it) }

        val outFile = File(signaturesDir, "${id}_${now}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        val entity = DocumentSignatureEntity(
            id = id,
            workspaceId = previous?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = previous?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            refType = refType,
            refId = refId,
            signerRole = signerRole.trim().ifBlank { "Client" },
            signerName = signerName.trim().ifBlank { signerRole },
            imagePath = outFile.absolutePath,
            signedAt = now,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() }
        )
        proofDao.upsertSignature(entity)

        // Clean up superseded signature PNG file if replaced
        previous?.imagePath?.let { oldPath ->
            if (oldPath != outFile.absolutePath) {
                runCatching { File(oldPath).delete() }
            }
        }

        enqueueAndAudit(
            entityType = "SIGNATURE",
            entityId = id,
            op = if (previous == null) "CREATE" else "UPDATE",
            summary = "Signed $refType ($refId) by ${entity.signerName} [${entity.signerRole}]",
            actor = actor
        )
        entity
    }

    suspend fun deleteSignature(id: String, actor: String) = withContext(Dispatchers.IO) {
        val existing = proofDao.getSignatureById(id) ?: return@withContext
        val now = System.currentTimeMillis()
        proofDao.softDeleteSignature(id, now, actor)
        runCatching { File(existing.imagePath).delete() }
        enqueueAndAudit(
            entityType = "SIGNATURE",
            entityId = id,
            op = "DELETE",
            summary = "Removed signature by ${existing.signerName} from ${existing.refType}",
            actor = actor
        )
    }

    /**
     * Compresses a captured/picked photo via the existing MediaCompressor (~195 KB WebP/JPEG, max 1280px),
     * saves a durable copy in `filesDir/proofs/`, queues it for sync, and inserts a ProofPhotoEntity.
     */
    suspend fun saveProofPhoto(
        sourceUri: Uri,
        refType: String,
        refId: String,
        phase: String,
        caption: String? = null,
        actor: String
    ): ProofPhotoEntity = withContext(Dispatchers.IO) {
        val compressed = MediaCompressor.compressAndQueue(
            context = appContext,
            sourceUri = sourceUri,
            entityType = "${refType}_${phase}",
            entityId = refId,
            actor = actor
        ) ?: error("Unable to read or compress image from source URI")
        val now = System.currentTimeMillis()
        val id = "prf_${UUID.randomUUID().toString().take(8)}"
        val ext = if (compressed.queueEntity.mimeType.contains("webp")) "webp" else "jpg"
        val destFile = File(proofsDir, "${id}.$ext")
        FileOutputStream(destFile).use { fos ->
            fos.write(compressed.bytes)
        }

        val entity = ProofPhotoEntity(
            id = id,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            refType = refType,
            refId = refId,
            phase = phase,
            imagePath = destFile.absolutePath,
            caption = caption?.trim()?.takeIf { it.isNotEmpty() },
            capturedBy = actor,
            capturedAt = now
        )
        proofDao.upsertPhoto(entity)
        enqueueAndAudit(
            entityType = "PROOF_PHOTO",
            entityId = id,
            op = "CREATE",
            summary = "Attached $phase proof photo for $refType ($refId)",
            actor = actor
        )
        entity
    }

    suspend fun deleteProofPhoto(id: String, actor: String) = withContext(Dispatchers.IO) {
        val existing = proofDao.getPhotoById(id) ?: return@withContext
        val now = System.currentTimeMillis()
        proofDao.softDeletePhoto(id, now, actor)
        runCatching { File(existing.imagePath).delete() }
        enqueueAndAudit(
            entityType = "PROOF_PHOTO",
            entityId = id,
            op = "DELETE",
            summary = "Deleted ${existing.phase} proof photo for ${existing.refType}",
            actor = actor
        )
    }

    private suspend fun enqueueAndAudit(
        entityType: String,
        entityId: String,
        op: String,
        summary: String,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        outboxDao.enqueue(
            SyncOutboxEntity(
                id = "out_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                entityType = entityType,
                entityId = entityId,
                operation = op,
                payloadSummary = summary,
                createdAt = now
            )
        )
        auditDao.insert(
            AuditLogEntity(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                action = "$entityType:$op",
                actor = actor,
                details = summary,
                timestamp = now
            )
        )
    }
}
