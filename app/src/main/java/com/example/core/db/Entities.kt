package com.example.core.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val title: String,
    val categoryId: String,
    val categoryLabel: String,
    val clientName: String,
    val clientPhone: String,
    val venue: String,
    val startDate: String,
    val endDate: String,
    val guestCount: Int,
    val status: String,
    val totalBudget: Long,
    val amountCollected: Long,
    val vendorPayable: Long,
    val progressPercent: Float,
    val bannerKey: String,
    val enabledModulesCsv: String,
    val subEventsJson: String,
    val checklistJson: String,
    val subFeatureOverridesJson: String,
    val notes: String
)

@Entity(tableName = "business_modules")
data class BusinessModuleEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val moduleId: String,
    val isEnabled: Boolean
)

@Entity(tableName = "petty_cash")
data class PettyCashEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val supervisorRole: String,
    val title: String,
    val amount: Long,
    val isCredit: Boolean,
    val receiptAttached: Boolean,
    val approved: Boolean,
    val createdAtLabel: String
)

@Entity(tableName = "team_members")
data class TeamMemberEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val name: String,
    val role: String,
    val accessCode: String,
    val phone: String,
    val isTemporary: Boolean,
    val assignedEventId: String?,
    val expiresInLabel: String,
    val isActive: Boolean
)

@Entity(tableName = "master_library")
data class MasterLibraryEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val type: String,
    val name: String,
    val subtitle: String,
    val modulesCsv: String,
    val isDefault: Boolean
)

@Entity(tableName = "sync_outbox_queue")
data class SyncOutboxEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadSummary: String,
    val createdAt: Long
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val action: String,
    val actor: String,
    val details: String,
    val timestamp: Long
)
