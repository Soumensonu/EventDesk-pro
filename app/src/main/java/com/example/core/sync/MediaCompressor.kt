package com.example.core.sync

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.example.core.db.AppDatabase
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class CompressedMediaResult(
    val queueEntity: MediaUploadQueueEntity,
    val bytes: ByteArray,
    val wasDeduplicated: Boolean
)

/**
 * Smart offline image compression pipeline:
 * - Scales long edge to max 1280px
 * - Compresses WebP (API 30+) / JPEG iteratively targeting ~150-200 KB
 * - Computes SHA-256 hash so identical photos across WhatsApp / Wi-Fi / Drive are saved once
 */
object MediaCompressor {
    private const val MAX_LONG_EDGE_PX = 1280
    private const val TARGET_MAX_BYTES = 195 * 1024 // ~195 KB soft ceiling

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun compressAndQueue(
        context: Context,
        sourceUri: Uri,
        entityType: String,
        entityId: String,
        actor: String
    ): CompressedMediaResult? {
        val originalBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: return null
        return compressBytesAndQueue(context, originalBytes, entityType, entityId, actor)
    }

    suspend fun compressBytesAndQueue(
        context: Context,
        rawBytes: ByteArray,
        entityType: String,
        entityId: String,
        actor: String
    ): CompressedMediaResult? {
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        val scaled = scaleDownIfNeeded(decoded)
        val compressedBytes = compressToTargetSize(scaled)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()

        val hash = sha256Hex(compressedBytes)
        val db = AppDatabase.getInstance(context)
        val dao = db.mediaUploadQueueDao()
        val existing = dao.findByHash(hash)
        if (existing != null) {
            return CompressedMediaResult(existing, compressedBytes, wasDeduplicated = true)
        }

        val mime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "image/webp" else "image/jpeg"
        val ext = if (mime == "image/webp") "webp" else "jpg"
        val dir = File(context.filesDir, "sync_media").apply { mkdirs() }
        val file = File(dir, "$hash.$ext")
        if (!file.exists()) {
            FileOutputStream(file).use { it.write(compressedBytes) }
        }

        val now = System.currentTimeMillis()
        val entity = MediaUploadQueueEntity(
            id = "med_${UUID.randomUUID().toString().take(8)}",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            sha256Hash = hash,
            localPath = file.absolutePath,
            entityType = entityType,
            entityId = entityId,
            compressedSizeBytes = compressedBytes.size.toLong(),
            mimeType = mime,
            uploadStatus = "PENDING",
            createdAt = now
        )
        dao.upsert(entity)
        return CompressedMediaResult(entity, compressedBytes, wasDeduplicated = false)
    }

    /**
     * Deduplicates incoming photo bytes arriving from WhatsApp / Wi-Fi / Drive using SHA-256 hash.
     * Returns true if newly stored, false if skipped as duplicate.
     */
    suspend fun storeIncomingDeduplicated(
        context: Context,
        expectedHash: String,
        bytes: ByteArray,
        entityType: String,
        entityId: String,
        mimeType: String,
        actor: String
    ): Boolean {
        val actualHash = sha256Hex(bytes)
        val finalHash = if (expectedHash.isNotBlank() && expectedHash.equals(actualHash, ignoreCase = true)) {
            expectedHash.lowercase()
        } else {
            actualHash
        }
        val dao = AppDatabase.getInstance(context).mediaUploadQueueDao()
        if (dao.findByHash(finalHash) != null) return false

        val ext = if (mimeType.contains("webp")) "webp" else "jpg"
        val dir = File(context.filesDir, "sync_media").apply { mkdirs() }
        val file = File(dir, "$finalHash.$ext")
        if (!file.exists()) {
            FileOutputStream(file).use { it.write(bytes) }
        }
        val now = System.currentTimeMillis()
        dao.upsert(
            MediaUploadQueueEntity(
                id = "med_${UUID.randomUUID().toString().take(8)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                sha256Hash = finalHash,
                localPath = file.absolutePath,
                entityType = entityType,
                entityId = entityId,
                compressedSizeBytes = bytes.size.toLong(),
                mimeType = mimeType,
                uploadStatus = "UPLOADED",
                createdAt = now
            )
        )
        return true
    }

    private fun scaleDownIfNeeded(src: Bitmap): Bitmap {
        val maxSide = max(src.width, src.height)
        if (maxSide <= MAX_LONG_EDGE_PX) return src
        val ratio = MAX_LONG_EDGE_PX.toFloat() / maxSide.toFloat()
        val w = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun compressToTargetSize(bitmap: Bitmap): ByteArray {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.JPEG
        }
        var quality = 82
        val baos = ByteArrayOutputStream()
        do {
            baos.reset()
            bitmap.compress(format, quality, baos)
            quality -= 10
        } while (baos.size() > TARGET_MAX_BYTES && quality >= 35)
        return baos.toByteArray()
    }
}
