package com.example.core.sync

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.util.Base64
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class SyncScope(val label: String) {
    FULL_EVENT_ASSIGNMENT("Supervisor Assignment"),
    SUPERVISOR_DELTA("Field Delta"),
    OWNER_FULL_BACKUP("Owner Full Backup")
}

class SyncCryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class SyncPacketPreview(
    val packetId: String,
    val schemaVersion: Int,
    val ownerBusinessId: String,
    val eventId: String?,
    val eventName: String,
    val senderRole: String,
    val senderSubId: String,
    val targetScope: SyncScope,
    val createdAt: Long,
    val totalRecords: Int,
    val newRecordsEstimate: Int,
    val updatedRecordsEstimate: Int,
    val mediaCount: Int,
    val decryptedEnvelopeJson: JSONObject
)

data class SyncMergeReport(
    val insertedCount: Int,
    val updatedCount: Int,
    val skippedDuplicates: Int,
    val mediaAdded: Int,
    val mediaSkipped: Int,
    val forcedPendingExpenses: Int,
    val summaryMessage: String
)

/**
 * Unified, transport-agnostic Sync Core Engine shared by:
 * - WhatsApp .evtsync Packs
 * - Local Wi-Fi QR Server (NanoHTTPD)
 * - Own Google Drive (BYOC)
 * - Dormant CloudDatabaseTransport stub
 */
object SyncCoreEngine {
    private val MAGIC_HEADER = "EVTSYNC1".toByteArray(StandardCharsets.US_ASCII) // 8 bytes
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 65_000

    /** Strictly append-only tables: INSERT OR IGNORE by unique UUID id */
    private val APPEND_ONLY_TABLES = setOf(
        "plate_count_logs",
        "ledger_entries",
        "petty_cash_wallets",
        "audit_logs"
    )

    /** Tables completely stripped when exporting an assignment pack to a Supervisor */
    private val OWNER_ONLY_TABLES = setOf(
        "client_quotations",
        "payment_slabs",
        "finance_sync_records",
        "sync_outbox_queue",
        "audit_logs"
    )

    /** Sensitive owner-only numeric pricing columns zeroed out for Supervisor exports */
    private val SENSITIVE_PRICING_FIELDS = setOf(
        "clientPlateRate",
        "vendorPlateRate",
        "laborContractRate",
        "defaultRentalRate",
        "vendorPenaltyRate",
        "clientRecoveryRate",
        "defaultRoomRate",
        "extraMattressRate",
        "baseFare",
        "extraKmOrHrCharge",
        "vendorUnitRate",
        "clientUnitRate",
        "designCharge",
        "agreedVendorRate",
        "vendorPenaltyAmount",
        "clientRecoveryAmount",
        "estimatedCost",
        "totalBudget",
        "amountCollected",
        "vendorPayable",
        "staffWagesLogged"
    )

    /** All Room v7 tables included in unified sync envelopes */
    val ALL_SYNC_TABLES: List<String> = listOf(
        "events",
        "business_modules",
        "petty_cash",
        "team_members",
        "master_library",
        "audit_logs",
        "catering_sessions",
        "recipe_master",
        "recipe_ingredients",
        "session_dishes",
        "live_counters",
        "grocery_batches",
        "grocery_items",
        "plate_count_logs",
        "leftover_settlements",
        "own_pantry_stock",
        "catering_rules",
        "inventory_master",
        "vendors",
        "event_stock_allocations",
        "challans",
        "challan_items",
        "finance_sync_records",
        "guests",
        "lodging_properties",
        "room_allocations",
        "vehicle_bookings",
        "trip_schedules",
        "printing_orders",
        "event_checklists",
        "client_quotations",
        "payment_slabs",
        "ledger_entries",
        "petty_cash_wallets",
        "staff_attendance",
        "media_upload_queue"
    )

    /**
     * Serializes local Room tables into a unified .evtsync JSON envelope, applies strict
     * RBAC stripping when exporting to a Supervisor, and encrypts with AES-256-GCM.
     */
    suspend fun exportEncryptedPacket(
        context: Context,
        ownerBusinessId: String,
        senderRole: String,
        senderSubId: String,
        scope: SyncScope,
        passcode: String,
        eventId: String? = null,
        targetSupervisorRole: String? = null,
        includeMediaBytes: Boolean = true
    ): ByteArray {
        val db = AppDatabase.getInstance(context)
        val sqlite = db.openHelper.readableDatabase
        val now = System.currentTimeMillis()
        val entitiesJson = JSONObject()
        val isSupervisorAssignment = scope == SyncScope.FULL_EVENT_ASSIGNMENT

        for (table in ALL_SYNC_TABLES) {
            if (isSupervisorAssignment && table in OWNER_ONLY_TABLES) continue
            if (!tableExists(sqlite, table)) continue

            val rows = queryTableAsJsonArray(sqlite, table, eventId, scope, targetSupervisorRole, senderSubId)
            val filteredRows = if (isSupervisorAssignment) {
                stripSensitiveFields(table, rows, targetSupervisorRole)
            } else {
                rows
            }
            if (filteredRows.length() > 0) {
                entitiesJson.put(table, filteredRows)
            }
        }

        val mediaArray = JSONArray()
        if (includeMediaBytes) {
            val mediaRows = db.mediaUploadQueueDao().getPending().take(12)
            mediaRows.forEach { m ->
                val f = File(m.localPath)
                if (f.exists() && f.length() <= 250 * 1024L) {
                    val b64 = Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
                    mediaArray.put(JSONObject().apply {
                        put("sha256Hash", m.sha256Hash)
                        put("entityType", m.entityType)
                        put("entityId", m.entityId)
                        put("mimeType", m.mimeType)
                        put("compressedSizeBytes", m.compressedSizeBytes)
                        put("dataBase64", b64)
                    })
                }
            }
        }

        val envelope = JSONObject().apply {
            put("schemaVersion", CloudConfig.SYNC_SCHEMA_VERSION)
            put("packetId", UUID.randomUUID().toString())
            put("ownerBusinessId", ownerBusinessId)
            if (!eventId.isNullOrBlank()) put("eventId", eventId)
            put("senderRole", senderRole)
            put("senderSubId", senderSubId)
            put("createdAt", now)
            put("targetScope", scope.name)
            put("entities", entitiesJson)
            put("mediaAttachments", mediaArray)
        }

        val effectiveKey = passcode.trim().ifBlank { ownerBusinessId }
        return encryptPayload(envelope.toString().toByteArray(StandardCharsets.UTF_8), effectiveKey)
    }

    /**
     * Decrypts and inspects an incoming .evtsync packet WITHOUT modifying the database yet.
     */
    fun decryptAndPreview(
        context: Context,
        encryptedBytes: ByteArray,
        passcode: String,
        fallbackBusinessId: String = SeedData.OWNER_BUSINESS_ID
    ): SyncPacketPreview {
        val effectiveKey = passcode.trim().ifBlank { fallbackBusinessId }
        val plainBytes = decryptPayload(encryptedBytes, effectiveKey)
        val json = try {
            JSONObject(String(plainBytes, StandardCharsets.UTF_8))
        } catch (e: Exception) {
            throw SyncCryptoException("Corrupted sync pack format.", e)
        }

        val entities = json.optJSONObject("entities") ?: JSONObject()
        val sqlite = AppDatabase.getInstance(context).openHelper.readableDatabase
        var total = 0
        var newCount = 0
        var updatedCount = 0

        val keys = entities.keys()
        while (keys.hasNext()) {
            val table = keys.next()
            val arr = entities.optJSONArray(table) ?: continue
            total += arr.length()
            if (!tableExists(sqlite, table)) {
                newCount += arr.length()
                continue
            }
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val incomingUpdated = obj.optLong("updatedAt", 0L)
                val existingUpdated = getExistingUpdatedAt(sqlite, table, id)
                if (existingUpdated == null) {
                    newCount++
                } else if (table !in APPEND_ONLY_TABLES && incomingUpdated > existingUpdated) {
                    updatedCount++
                }
            }
        }

        val eventId = json.optString("eventId").takeIf { it.isNotBlank() }
        var eventName = "All Events Backup"
        if (eventId != null) {
            val evArr = entities.optJSONArray("events")
            if (evArr != null) {
                for (i in 0 until evArr.length()) {
                    val row = evArr.optJSONObject(i) ?: continue
                    if (row.optString("id") == eventId) {
                        eventName = row.optString("title", eventId)
                        break
                    }
                }
            }
        }

        val mediaCount = json.optJSONArray("mediaAttachments")?.length() ?: 0
        val scope = runCatching { SyncScope.valueOf(json.optString("targetScope")) }
            .getOrDefault(SyncScope.SUPERVISOR_DELTA)

        return SyncPacketPreview(
            packetId = json.optString("packetId", UUID.randomUUID().toString()),
            schemaVersion = json.optInt("schemaVersion", CloudConfig.SYNC_SCHEMA_VERSION),
            ownerBusinessId = json.optString("ownerBusinessId", fallbackBusinessId),
            eventId = eventId,
            eventName = eventName,
            senderRole = json.optString("senderRole", "UNKNOWN"),
            senderSubId = json.optString("senderSubId", "UNKNOWN"),
            targetScope = scope,
            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            totalRecords = total,
            newRecordsEstimate = newCount,
            updatedRecordsEstimate = updatedCount,
            mediaCount = mediaCount,
            decryptedEnvelopeJson = json
        )
    }

    /**
     * Merges a previewed envelope safely inside a SQLite transaction:
     * - Append-Only tables: INSERT OR IGNORE by UUID id
     * - Mutable tables: Last-Write-Wins by updatedAt (epoch ms), respecting isDeleted tombstones
     * - Supervisor Import Guard: Incoming ledger expenses from Supervisors ALWAYS land as PENDING_APPROVAL
     * - Media Deduplication: SHA-256 content hash check
     */
    suspend fun mergePreviewedPacket(
        context: Context,
        preview: SyncPacketPreview,
        receiverIsOwner: Boolean,
        actor: String
    ): SyncMergeReport {
        val db = AppDatabase.getInstance(context)
        val sqlite = db.openHelper.writableDatabase
        val entities = preview.decryptedEnvelopeJson.optJSONObject("entities") ?: JSONObject()
        val fromSupervisor = preview.senderRole != "OWNER"

        var inserted = 0
        var updated = 0
        var skipped = 0
        var forcedPending = 0

        sqlite.beginTransaction()
        try {
            val tableNames = entities.keys()
            while (tableNames.hasNext()) {
                val table = tableNames.next()
                if (!tableExists(sqlite, table)) continue
                val columns = getTableColumns(sqlite, table)
                val rows = entities.optJSONArray(table) ?: continue
                val isAppendOnly = table in APPEND_ONLY_TABLES

                for (i in 0 until rows.length()) {
                    val obj = rows.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue

                    val existingUpdated = getExistingUpdatedAt(sqlite, table, id)
                    val incomingUpdated = obj.optLong("updatedAt", 0L)

                    if (isAppendOnly && existingUpdated != null) {
                        skipped++
                        continue
                    }
                    if (!isAppendOnly && existingUpdated != null && incomingUpdated <= existingUpdated) {
                        skipped++
                        continue
                    }

                    val cv = ContentValues()
                    for (col in columns) {
                        if (!obj.has(col)) continue
                        if (obj.isNull(col)) {
                            cv.putNull(col)
                        } else {
                            when (val v = obj.get(col)) {
                                is Boolean -> cv.put(col, if (v) 1 else 0)
                                is Int -> cv.put(col, v)
                                is Long -> cv.put(col, v)
                                is Double -> cv.put(col, v)
                                is Number -> cv.put(col, v.toLong())
                                else -> cv.put(col, v.toString())
                            }
                        }
                    }

                    // HARD SUPERVISOR IMPORT GUARD: All supervisor expenses land PENDING_APPROVAL on Owner device
                    if (receiverIsOwner && fromSupervisor && table == "ledger_entries") {
                        val category = obj.optString("category")
                        if (category == "PETTY_CASH_SPEND" || obj.optString("direction") == "EXPENSE") {
                            cv.put("approvalStatus", "PENDING_APPROVAL")
                            forcedPending++
                        }
                    }
                    if (receiverIsOwner && fromSupervisor && table == "petty_cash") {
                        cv.put("approved", 0)
                    }

                    cv.put("syncStatus", SyncStatus.SYNCED.name)

                    if (existingUpdated == null) {
                        sqlite.insert(table, android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE, cv)
                        inserted++
                    } else {
                        sqlite.update(table, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, cv, "id = ?", arrayOf(id))
                        updated++
                    }
                }
            }
            sqlite.setTransactionSuccessful()
        } finally {
            sqlite.endTransaction()
        }

        // Media deduplication outside DB row merge transaction
        var mediaAdded = 0
        var mediaSkipped = 0
        val mediaArr = preview.decryptedEnvelopeJson.optJSONArray("mediaAttachments") ?: JSONArray()
        for (i in 0 until mediaArr.length()) {
            val m = mediaArr.optJSONObject(i) ?: continue
            val b64 = m.optString("dataBase64")
            if (b64.isBlank()) continue
            val bytes = runCatching { Base64.decode(b64, Base64.NO_WRAP) }.getOrNull() ?: continue
            val added = MediaCompressor.storeIncomingDeduplicated(
                context = context,
                expectedHash = m.optString("sha256Hash"),
                bytes = bytes,
                entityType = m.optString("entityType", "SYNC"),
                entityId = m.optString("entityId", preview.packetId),
                mimeType = m.optString("mimeType", "image/jpeg"),
                actor = actor
            )
            if (added) mediaAdded++ else mediaSkipped++
        }

        val summary = "Merged ${preview.targetScope.label} from ${preview.senderSubId}: +$inserted new, $updated updated, $skipped skipped, $mediaAdded photos."
        db.auditLogDao().insert(
            AuditLogEntity(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = preview.ownerBusinessId,
                updatedAt = System.currentTimeMillis(),
                updatedBy = actor,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                action = "SYNC:MERGE",
                actor = actor,
                details = summary,
                timestamp = System.currentTimeMillis()
            )
        )

        return SyncMergeReport(
            insertedCount = inserted,
            updatedCount = updated,
            skippedDuplicates = skipped,
            mediaAdded = mediaAdded,
            mediaSkipped = mediaSkipped,
            forcedPendingExpenses = forcedPending,
            summaryMessage = summary
        )
    }

    /** AES-256-GCM Encryption with PBKDF2WithHmacSHA256 + unencrypted magic header & version tag */
    fun encryptPayload(plainBytes: ByteArray, passcode: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
        val key = deriveAes256Key(passcode, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherText = cipher.doFinal(plainBytes)

        val buffer = ByteBuffer.allocate(MAGIC_HEADER.size + 1 + SALT_LEN + IV_LEN + cipherText.size)
        buffer.put(MAGIC_HEADER)
        buffer.put(FORMAT_VERSION)
        buffer.put(salt)
        buffer.put(iv)
        buffer.put(cipherText)
        return buffer.array()
    }

    /** AES-256-GCM Decryption with graceful errors on wrong passcode or corrupted header */
    fun decryptPayload(packetBytes: ByteArray, passcode: String): ByteArray {
        val minSize = MAGIC_HEADER.size + 1 + SALT_LEN + IV_LEN + 16
        if (packetBytes.size < minSize) {
            throw SyncCryptoException("Invalid or incomplete .evtsync file.")
        }
        val header = packetBytes.copyOfRange(0, MAGIC_HEADER.size)
        if (!header.contentEquals(MAGIC_HEADER)) {
            throw SyncCryptoException("Unrecognized file format. Expected EventDesk .evtsync pack.")
        }
        val version = packetBytes[MAGIC_HEADER.size]
        if (version != FORMAT_VERSION) {
            throw SyncCryptoException("Unsupported sync format version ($version). Please update the app.")
        }
        var offset = MAGIC_HEADER.size + 1
        val salt = packetBytes.copyOfRange(offset, offset + SALT_LEN)
        offset += SALT_LEN
        val iv = packetBytes.copyOfRange(offset, offset + IV_LEN)
        offset += IV_LEN
        val cipherText = packetBytes.copyOfRange(offset, packetBytes.size)

        return try {
            val key = deriveAes256Key(passcode, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(cipherText)
        } catch (e: AEADBadTagException) {
            throw SyncCryptoException("Wrong sync passcode or corrupted .evtsync pack.", e)
        } catch (e: Exception) {
            throw SyncCryptoException("Could not decrypt .evtsync pack: ${e.message}", e)
        }
    }

    private fun deriveAes256Key(passcode: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passcode.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun stripSensitiveFields(
        table: String,
        rows: JSONArray,
        targetSupervisorRole: String?
    ): JSONArray {
        val out = JSONArray()
        for (i in 0 until rows.length()) {
            val obj = rows.optJSONObject(i) ?: continue
            // For ledger_entries & petty_cash_wallets, strictly keep only this supervisor's own rows
            if (table == "ledger_entries") {
                val category = obj.optString("category")
                val roleMatch = targetSupervisorRole.isNullOrBlank() || obj.optString("loggedByRole") == targetSupervisorRole
                if (category != "PETTY_CASH_SPEND" || !roleMatch) continue
            }
            if (table == "petty_cash_wallets") {
                val roleMatch = targetSupervisorRole.isNullOrBlank() || obj.optString("supervisorId") == targetSupervisorRole
                if (!roleMatch) continue
            }

            val clean = JSONObject(obj.toString())
            SENSITIVE_PRICING_FIELDS.forEach { field ->
                if (clean.has(field)) {
                    clean.put(field, 0L)
                }
            }
            out.put(clean)
        }
        return out
    }

    private fun queryTableAsJsonArray(
        sqlite: SupportSQLiteDatabase,
        table: String,
        eventId: String?,
        scope: SyncScope,
        targetSupervisorRole: String?,
        senderSubId: String
    ): JSONArray {
        val cols = getTableColumns(sqlite, table)
        val whereParts = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (!eventId.isNullOrBlank() && "eventId" in cols) {
            whereParts.add("eventId = ?")
            args.add(eventId)
        } else if (!eventId.isNullOrBlank() && table == "events") {
            whereParts.add("id = ?")
            args.add(eventId)
        }

        if (scope == SyncScope.SUPERVISOR_DELTA && "syncStatus" in cols && table != "events") {
            whereParts.add("syncStatus = ?")
            args.add("PENDING")
        }

        val whereClause = if (whereParts.isEmpty()) "" else " WHERE ${whereParts.joinToString(" AND ")}"
        val sql = "SELECT * FROM $table$whereClause"
        val arr = JSONArray()
        sqlite.query(sql, args.toTypedArray()).use { cursor ->
            while (cursor.moveToNext()) {
                val obj = JSONObject()
                for (c in 0 until cursor.columnCount) {
                    val name = cursor.getColumnName(c)
                    when (cursor.getType(c)) {
                        Cursor.FIELD_TYPE_NULL -> obj.put(name, JSONObject.NULL)
                        Cursor.FIELD_TYPE_INTEGER -> obj.put(name, cursor.getLong(c))
                        Cursor.FIELD_TYPE_FLOAT -> obj.put(name, cursor.getDouble(c))
                        Cursor.FIELD_TYPE_STRING -> obj.put(name, cursor.getString(c))
                        Cursor.FIELD_TYPE_BLOB -> obj.put(name, Base64.encodeToString(cursor.getBlob(c), Base64.NO_WRAP))
                    }
                }
                // Extra scope hint: supervisor delta keeps only their own petty cash logs
                if (scope == SyncScope.SUPERVISOR_DELTA && table == "ledger_entries") {
                    if (obj.optString("category") != "PETTY_CASH_SPEND") continue
                    if (targetSupervisorRole != null && obj.optString("loggedByRole") != targetSupervisorRole && obj.optString("updatedBy") != senderSubId) continue
                }
                arr.put(obj)
            }
        }
        return arr
    }

    private fun tableExists(sqlite: SupportSQLiteDatabase, table: String): Boolean {
        sqlite.query("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use {
            return it.moveToFirst()
        }
    }

    private fun getTableColumns(sqlite: SupportSQLiteDatabase, table: String): List<String> {
        val list = mutableListOf<String>()
        sqlite.query("PRAGMA table_info($table)").use { cursor ->
            val idx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (idx >= 0) list.add(cursor.getString(idx))
            }
        }
        return list
    }

    private fun getExistingUpdatedAt(sqlite: SupportSQLiteDatabase, table: String, id: String): Long? {
        sqlite.query("SELECT updatedAt FROM $table WHERE id = ? LIMIT 1", arrayOf(id)).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
    }
}
