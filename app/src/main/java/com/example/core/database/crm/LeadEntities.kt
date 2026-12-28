package com.example.core.database.crm

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "leads",
    indices = [
        Index(value = ["stage"]),
        Index(value = ["followUpDate"])
    ]
)
data class LeadEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val clientName: String,
    val phone: String,
    val eventType: String, // Wedding | Reception | Birthday | Corporate | Pooja / Religious | Other
    val preferredDate: String? = null, // ISO yyyy-MM-dd
    val guestCount: Int? = null,
    val venue: String = "",
    val estimatedBudget: Double? = null,
    val stage: String = "New Inquiry", // New Inquiry | Quote Sent | Follow-Up | Confirmed | Lost
    val followUpDate: String? = null, // ISO yyyy-MM-dd
    val source: String = "WhatsApp", // WhatsApp | Phone Call | Referral | Walk-in | Social Media | Other
    val notes: String = "",
    val convertedEventId: String? = null
)

@Entity(
    tableName = "quote_packages",
    indices = [
        Index(value = ["leadId"])
    ]
)
data class QuotePackageEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val leadId: String,
    val tierName: String, // Silver | Gold | Royal
    val perPlateRate: Double? = null,
    val totalPackageAmount: Double = 0.0,
    val includedSummary: String = "",
    val isSelected: Boolean = false
)
