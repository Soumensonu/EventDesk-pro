package com.example.core.database.ops

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import java.util.Locale

@Entity(
    tableName = "fuel_trip_logs",
    indices = [
        Index(value = ["eventId"]),
        Index(value = ["logDate"]),
        Index(value = ["logType"])
    ]
)
data class FuelTripLogEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = SeedData.OWNER_WORKSPACE_ID,
    val ownerBusinessId: String = SeedData.OWNER_BUSINESS_ID,
    val updatedAt: Long = System.currentTimeMillis(),
    val updatedBy: String = SeedData.OWNER_WORKSPACE_ID,
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val eventId: String? = null,
    val assetName: String,
    val logType: String = FuelLogType.GENERATOR, // GENERATOR | VEHICLE
    val logDate: String, // ISO yyyy-MM-dd
    val fuelUnit: String = "ltr", // ltr | ml
    val fuelIssued: Double = 0.0,
    val fuelReturned: Double = 0.0,
    val meterStart: Double? = null, // hrs for GENERATOR, km for VEHICLE
    val meterEnd: Double? = null,
    val fuelRatePerUnit: Double? = null, // OWNER ONLY
    val operatorName: String? = null,
    val notes: String = ""
) {
    val netFuelConsumed: Double
        get() = (fuelIssued - fuelReturned).coerceAtLeast(0.0)

    val netFuelLiters: Double
        get() = if (fuelUnit.equals("ml", true)) netFuelConsumed / 1000.0 else netFuelConsumed

    val usageDelta: Double?
        get() = if (meterStart != null && meterEnd != null && meterEnd >= meterStart) {
            meterEnd - meterStart
        } else null

    val estimatedCost: Double?
        get() = fuelRatePerUnit?.takeIf { it > 0.0 }?.let { rate -> netFuelConsumed * rate }
}

@Entity(
    tableName = "guest_passes",
    indices = [
        Index(value = ["eventId"]),
        Index(value = ["qrCodeToken"], unique = true)
    ]
)
data class GuestPassEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = SeedData.OWNER_WORKSPACE_ID,
    val ownerBusinessId: String = SeedData.OWNER_BUSINESS_ID,
    val updatedAt: Long = System.currentTimeMillis(),
    val updatedBy: String = SeedData.OWNER_WORKSPACE_ID,
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val eventId: String,
    val guestName: String,
    val phone: String? = null,
    val passTier: String = PassTier.GUEST, // VIP | Guest | Staff | Vendor
    val tableOrZone: String? = null,
    val qrCodeToken: String,
    val isCheckedIn: Boolean = false,
    val checkedInAt: Long? = null
)

object FuelLogType {
    const val GENERATOR = "GENERATOR"
    const val VEHICLE = "VEHICLE"
    val ALL = listOf(GENERATOR, VEHICLE)
}

object PassTier {
    const val VIP = "VIP"
    const val GUEST = "Guest"
    const val STAFF = "Staff"
    const val VENDOR = "Vendor"
    val ALL = listOf(VIP, GUEST, STAFF, VENDOR)
}

object Batch5Formatters {
    fun formatDecimal(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}
