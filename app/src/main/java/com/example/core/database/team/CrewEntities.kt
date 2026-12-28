package com.example.core.database.team

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "crew_members",
    indices = [
        Index(value = ["role"]),
        Index(value = ["isActive"])
    ]
)
data class CrewMemberEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val name: String,
    val phone: String,
    val role: String, // Cook | Helper | Waiter | Decorator | Driver | Sound Tech | Supervisor | Team Leader | Other
    val payType: String = "Full-Day", // Full-Day | Half-Day | Hourly | Monthly
    val defaultRate: Double? = null,
    val isActive: Boolean = true,
    val notes: String = ""
)

@Entity(
    tableName = "crew_assignments",
    indices = [
        Index(value = ["eventId"]),
        Index(value = ["crewMemberId", "shiftDate"]),
        Index(value = ["shiftDate"])
    ]
)
data class CrewAssignmentEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val crewMemberId: String,
    val shiftDate: String, // ISO yyyy-MM-dd
    val startTime: String, // HH:mm
    val endTime: String, // HH:mm
    val reportingLocation: String = "",
    val dutyRole: String,
    val isTeamLeader: Boolean = false,
    val status: String = "Assigned", // Assigned | Confirmed | Present | Absent | Completed
    val agreedPay: Double? = null,
    val advancePaid: Double = 0.0,
    val notes: String = ""
)
