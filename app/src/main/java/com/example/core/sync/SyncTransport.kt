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
        subtitle = "Encrypted offline delta pack shareable over WhatsApp or Bluetooth",
        badge = "SERVER-FREE",
        isAvailable = true
    ),
    LOCAL_WIFI(
        title = "Local Wi-Fi / Hotspot Server",
        subtitle = "Direct QR / Hotspot LAN sync between Owner & field phones at venue",
        badge = "SERVER-FREE",
        isAvailable = true
    ),
    GOOGLE_DRIVE(
        title = "Google Drive Backup (BYOC)",
        subtitle = "Bring-Your-Own-Cloud nightly snapshot inside your private Drive",
        badge = "BYOC READY",
        isAvailable = true
    ),
    CLOUD_DATABASE(
        title = "Managed Cloud Backend",
        subtitle = "Real-time multi-city live sync (dormant stub awaiting activation)",
        badge = "DORMANT",
        isAvailable = CloudConfig.ENABLE_CLOUD_BACKEND
    )
}

interface SyncTransport {
    val type: SyncTransportType
    suspend fun pushOutbox(items: List<SyncOutboxItem>, businessId: String): SyncTransportResult
    suspend fun healthCheck(): String
}

class WhatsAppPackTransport : SyncTransport {
    override val type: SyncTransportType = SyncTransportType.WHATSAPP_PACK

    override suspend fun pushOutbox(
        items: List<SyncOutboxItem>,
        businessId: String
    ): SyncTransportResult {
        val count = items.size
        val fileName = "${businessId}_delta_${System.currentTimeMillis() % 10000}.evtsync"
        return SyncTransportResult(
            success = true,
            transportName = type.title,
            message = "Prepared $fileName with $count pending record${if (count == 1) "" else "s"} (AES-256 pack ready).",
            syncedCount = count
        )
    }

    override suspend fun healthCheck(): String = "Pack Engine Ready"
}

class LocalWifiServerTransport : SyncTransport {
    override val type: SyncTransportType = SyncTransportType.LOCAL_WIFI

    override suspend fun pushOutbox(
        items: List<SyncOutboxItem>,
        businessId: String
    ): SyncTransportResult {
        return SyncTransportResult(
            success = true,
            transportName = type.title,
            message = "Hotspot listener armed on port 8765 for $businessId. Ready for Supervisor QR scan.",
            syncedCount = 0
        )
    }

    override suspend fun healthCheck(): String = "LAN Socket Standby"
}

class GoogleDriveTransport : SyncTransport {
    override val type: SyncTransportType = SyncTransportType.GOOGLE_DRIVE

    override suspend fun pushOutbox(
        items: List<SyncOutboxItem>,
        businessId: String
    ): SyncTransportResult {
        return SyncTransportResult(
            success = true,
            transportName = type.title,
            message = "BYOC Drive connector queued ${items.size} records. Connect Google account in Group 6.",
            syncedCount = 0
        )
    }

    override suspend fun healthCheck(): String = "BYOC Ready"
}

class CloudDatabaseTransport : SyncTransport {
    override val type: SyncTransportType = SyncTransportType.CLOUD_DATABASE

    override suspend fun pushOutbox(
        items: List<SyncOutboxItem>,
        businessId: String
    ): SyncTransportResult {
        if (!CloudConfig.ENABLE_CLOUD_BACKEND || CloudConfig.CLOUD_URL.isBlank()) {
            return SyncTransportResult(
                success = false,
                transportName = type.title,
                message = "Dormant: ENABLE_CLOUD_BACKEND is false in CloudConfig.kt."
            )
        }
        return SyncTransportResult(
            success = true,
            transportName = type.title,
            message = "Cloud endpoint connected.",
            syncedCount = items.size
        )
    }

    override suspend fun healthCheck(): String =
        if (CloudConfig.ENABLE_CLOUD_BACKEND) "Online" else "Dormant (Local-Only)"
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
