package com.example.core.sync

import com.example.core.types.SyncOutboxItem

data class SyncTransportResult(
    val success: Boolean,
    val transportName: String,
    val message: String,
    val syncedCount: Int = 0
)

enum class SyncTransportType(
    val title: String,
    val subtitle: String,
    val badge: String,
    val isAvailable: Boolean
) {
    WHATSAPP_PACK(
        title = "WhatsApp Pack (.evtsync)",
        subtitle = "AES-256 encrypted offline pack via WhatsApp or Bluetooth",
        badge = "SERVER-FREE",
        isAvailable = true
    ),
    LOCAL_WIFI(
        title = "Local Wi-Fi QR Server",
        subtitle = "0 MB Internet LAN sync between Owner & field phones",
        badge = "SERVER-FREE",
        isAvailable = true
    ),
    GOOGLE_DRIVE(
        title = "Personal Google Drive Backup",
        subtitle = "Your own private Drive (drive.file scope • zero server cost)",
        badge = "DRIVE READY",
        isAvailable = true
    ),
    CLOUD_DATABASE(
        title = "Optional Cloud Sync",
        subtitle = "Optional cloud sync (currently off)",
        badge = if (CloudConfig.ENABLE_CLOUD_BACKEND) "ONLINE" else "OFF",
        isAvailable = CloudConfig.ENABLE_CLOUD_BACKEND
    )
}

/**
 * Plug-and-play transport interface shared by all 3 server-free transports
 * and the dormant CloudDatabaseTransport.
 */
interface SyncTransport {
    val type: SyncTransportType
    suspend fun pushOutbox(items: List<SyncOutboxItem>, businessId: String): SyncTransportResult
    suspend fun pullDelta(businessId: String, sinceEpochMs: Long): SyncTransportResult =
        SyncTransportResult(true, type.title, "No unseen remote deltas.", 0)
    suspend fun uploadMedia(media: MediaUploadQueueEntity, businessId: String): SyncTransportResult =
        SyncTransportResult(true, type.title, "Media queued locally.", 0)
    suspend fun verifySubId(businessId: String, subId: String): Boolean = subId.isNotBlank()
    suspend fun healthCheck(): String
}

/**
 * Dormant cloud backend stub ready to wire to Supabase / PostgreSQL / REST without
 * touching any UI screens, DAOs, or business calculators.
 */
class CloudDatabaseTransport : SyncTransport {
    override val type: SyncTransportType = SyncTransportType.CLOUD_DATABASE

    override suspend fun pushOutbox(items: List<SyncOutboxItem>, businessId: String): SyncTransportResult {
        if (!CloudConfig.ENABLE_CLOUD_BACKEND || CloudConfig.CLOUD_URL.isBlank() || CloudConfig.CLOUD_API_KEY.isBlank()) {
            return SyncTransportResult(
                success = false,
                transportName = type.title,
                message = "Optional cloud sync is currently turned off. Using server-free sync modes."
            )
        }
        return SyncTransportResult(true, type.title, "Ready to push ${items.size} records to ${CloudConfig.CLOUD_URL}", items.size)
    }

    override suspend fun pullDelta(businessId: String, sinceEpochMs: Long): SyncTransportResult {
        if (!CloudConfig.ENABLE_CLOUD_BACKEND || CloudConfig.CLOUD_URL.isBlank()) {
            return SyncTransportResult(false, type.title, "Optional cloud sync is currently off.")
        }
        return SyncTransportResult(true, type.title, "Ready to pull deltas since $sinceEpochMs", 0)
    }

    override suspend fun uploadMedia(media: MediaUploadQueueEntity, businessId: String): SyncTransportResult {
        if (!CloudConfig.ENABLE_CLOUD_BACKEND || CloudConfig.CLOUD_URL.isBlank()) {
            return SyncTransportResult(false, type.title, "Optional cloud sync is currently off.")
        }
        return SyncTransportResult(true, type.title, "Ready to upload media ${media.sha256Hash.take(8)}", 1)
    }

    override suspend fun verifySubId(businessId: String, subId: String): Boolean {
        if (!CloudConfig.ENABLE_CLOUD_BACKEND) return subId.startsWith("EDP-") || subId.startsWith("EV-")
        return subId.isNotBlank()
    }

    override suspend fun healthCheck(): String =
        if (CloudConfig.ENABLE_CLOUD_BACKEND && CloudConfig.CLOUD_URL.isNotBlank()) "Online" else "Off (Local-Only)"
}

object SyncTransportRegistry {
    val all: List<SyncTransport> = listOf(
        WhatsAppPackTransport(),
        LocalWifiServerTransport(),
        GoogleDriveTransport(),
        CloudDatabaseTransport()
    )

    fun byType(type: SyncTransportType): SyncTransport =
        all.first { it.type == type }
}
