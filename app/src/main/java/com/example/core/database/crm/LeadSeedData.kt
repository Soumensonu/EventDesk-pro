package com.example.core.database.crm

import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object LeadSeedData {
    private fun offsetIso(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun starterLeads(now: Long): List<LeadEntity> = listOf(
        LeadEntity(
            id = "lead_01",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 60_000L,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            clientName = "Ananya Chatterjee",
            phone = "+91 98300 44120",
            eventType = "Wedding",
            preferredDate = offsetIso(28),
            guestCount = 450,
            venue = "Royal Garden Banquet, Kolkata",
            estimatedBudget = 680000.0,
            stage = "Quote Sent",
            followUpDate = offsetIso(0), // Due today — shows Follow-Up alert badge!
            source = "WhatsApp",
            notes = "Wants Bengali + Mughlai live counter & floral mandap."
        ),
        LeadEntity(
            id = "lead_02",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 300_000L,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            clientName = "Vikram Malhotra",
            phone = "+91 98111 77234",
            eventType = "Corporate",
            preferredDate = offsetIso(16),
            guestCount = 180,
            venue = "TechPark Convention Hall",
            estimatedBudget = 240000.0,
            stage = "Follow-Up",
            followUpDate = offsetIso(-1), // Overdue by 1 day
            source = "Referral",
            notes = "Annual dealer meet lunch + stage LED backdrop."
        ),
        LeadEntity(
            id = "lead_03",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 900_000L,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            clientName = "Priya & Rohit Verma",
            phone = "+91 97400 88211",
            eventType = "Reception",
            preferredDate = offsetIso(42),
            guestCount = 300,
            venue = "",
            estimatedBudget = null,
            stage = "New Inquiry",
            followUpDate = offsetIso(2),
            source = "Instagram",
            notes = "Asked for evening buffet + lighting package."
        )
    )

    fun starterPackages(now: Long): List<QuotePackageEntity> = listOf(
        QuotePackageEntity(
            id = "qpkg_01_s",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            leadId = "lead_01",
            tierName = "Silver",
            perPlateRate = 950.0,
            totalPackageAmount = 520000.0,
            includedSummary = "Classic Veg/Non-Veg Buffet\nBasic Stage Backdrop & Fairy Lights\nStandard Crockery & Service Team",
            isSelected = false
        ),
        QuotePackageEntity(
            id = "qpkg_01_g",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            leadId = "lead_01",
            tierName = "Gold",
            perPlateRate = 1350.0,
            totalPackageAmount = 680000.0,
            includedSummary = "Premium Bengali & Mughlai Spread\n2 Live Counters (Chaat + Tandoor)\nDesigner Floral Mandap & Ambient Lighting\nUniformed Hospitality Team",
            isSelected = true
        ),
        QuotePackageEntity(
            id = "qpkg_01_r",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            leadId = "lead_01",
            tierName = "Royal",
            perPlateRate = 1850.0,
            totalPackageAmount = 920000.0,
            includedSummary = "Grand Royal Feast + 4 Live Counters\nLuxury Orchid Mandap, LED Wall & DJ Truss\nVIP Sit-Down Dining & Welcome Drinks\nDedicated Floor Supervisors & Valet",
            isSelected = false
        )
    )
}
