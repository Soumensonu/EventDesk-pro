package com.example.core.database.events

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import java.util.Locale

@Entity(
    tableName = "sub_events",
    indices = [
        Index(value = ["parentEventId"]),
        Index(value = ["eventDate"])
    ]
)
data class SubEventEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = SeedData.OWNER_WORKSPACE_ID,
    val ownerBusinessId: String = SeedData.OWNER_BUSINESS_ID,
    val updatedAt: Long = System.currentTimeMillis(),
    val updatedBy: String = SeedData.OWNER_WORKSPACE_ID,
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val parentEventId: String,
    val title: String,
    val eventDate: String, // ISO yyyy-MM-dd
    val startTime: String, // HH:mm
    val endTime: String,   // HH:mm
    val venueHall: String = "",
    val guestCount: Int? = null,
    val packageAmount: Double? = null, // OWNER ONLY
    val notes: String = "",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "timeline_cues",
    indices = [
        Index(value = ["eventId"]),
        Index(value = ["subEventId"]),
        Index(value = ["sortOrder"])
    ]
)
data class TimelineCueEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = SeedData.OWNER_WORKSPACE_ID,
    val ownerBusinessId: String = SeedData.OWNER_BUSINESS_ID,
    val updatedAt: Long = System.currentTimeMillis(),
    val updatedBy: String = SeedData.OWNER_WORKSPACE_ID,
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val eventId: String,
    val subEventId: String? = null,
    val title: String,
    val startTimeMinutes: Int, // 0..1439 (e.g. 600 = 10:00 AM)
    val durationMinutes: Int = 30,
    val assignedVendorOrRole: String = "Venue",
    val locationNote: String? = null,
    val status: String = CueStatus.PENDING,
    val autoShiftEnabled: Boolean = true,
    val sortOrder: Int = 0
)

object CueStatus {
    const val PENDING = "Pending"
    const val IN_PROGRESS = "In Progress"
    const val DONE = "Done"
    const val DELAYED = "Delayed"

    val ALL = listOf(PENDING, IN_PROGRESS, DONE, DELAYED)

    fun nextStatus(current: String): String = when (current) {
        PENDING -> IN_PROGRESS
        IN_PROGRESS -> DONE
        DONE -> DELAYED
        else -> PENDING
    }
}

object ScheduleConstants {
    val FUNCTION_PRESETS = listOf(
        "Haldi",
        "Mehendi",
        "Sangeet",
        "Wedding",
        "Reception",
        "Conference Day 1"
    )

    val VENDOR_TEAMS = listOf(
        "Catering",
        "Decorator",
        "DJ / Sound",
        "Photo/Video",
        "Venue",
        "Other"
    )
}

object TimelineTimeUtils {
    /**
     * Converts minutes-from-midnight (e.g. 600) to 12-hour label ("10:00 AM").
     */
    fun formatMinutes12h(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val min = clamped % 60
        val suffix = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, suffix)
    }

    /**
     * Converts minutes-from-midnight to 24-hour "HH:mm" string.
     */
    fun formatMinutes24h(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 1439)
        val h = clamped / 60
        val m = clamped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    /**
     * Formats cue range, e.g., "10:00 AM – 10:30 AM".
     */
    fun formatRange(startMinutes: Int, durationMinutes: Int): String {
        val endMinutes = (startMinutes + durationMinutes.coerceAtLeast(5)).coerceAtMost(1439)
        return "${formatMinutes12h(startMinutes)} – ${formatMinutes12h(endMinutes)}"
    }

    /**
     * Parses "HH:mm" or "10:30 AM" into minutes-from-midnight, or null if invalid.
     */
    fun parseToMinutes(input: String): Int? {
        val clean = input.trim().uppercase(Locale.US)
        if (clean.isEmpty()) return null
        val isPm = clean.endsWith("PM")
        val isAm = clean.endsWith("AM")
        val timePart = clean.removeSuffix("AM").removeSuffix("PM").trim()
        val pieces = timePart.split(":")
        val hRaw = pieces.getOrNull(0)?.trim()?.toIntOrNull() ?: return null
        val mRaw = pieces.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
        if (mRaw !in 0..59) return null
        val hour24 = when {
            isPm && hRaw in 1..11 -> hRaw + 12
            isPm && hRaw == 12 -> 12
            isAm && hRaw == 12 -> 0
            isAm && hRaw in 1..11 -> hRaw
            hRaw in 0..23 -> hRaw
            else -> return null
        }
        return (hour24 * 60 + mRaw).coerceIn(0, 1439)
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h} hr"
            else -> "${m} min"
        }
    }

    fun formatDelta(deltaMinutes: Int): String {
        return if (deltaMinutes >= 0) "+$deltaMinutes min" else "$deltaMinutes min"
    }
}
