package com.example.core.database.finance

import com.example.core.db.SeedData
import com.example.core.types.AppRole
import com.example.core.types.SyncStatus

object FinanceSeedData {

    fun starterQuotations(now: Long): List<ClientQuotationEntity> = listOf(
        ClientQuotationEntity(
            id = "qt_wedding_001",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            quotationNumber = "QT-2026-001",
            invoiceNumber = "INV-2026-001",
            clientName = "Arvind Chatterjee",
            clientPhone = "+91 98300 44120",
            clientAddress = "Ballygunge Circular Rd, Kolkata, WB",
            basePackageAmount = 14_50_000L,
            extraPlateRate = 1_150L,
            discountAmount = 25_000L,
            gstEnabled = true,
            gstPercent = 18.0,
            termsAndNotes = "30% booking advance non-refundable. Extra plates & damage recovery billed on actuals post-event.",
            status = "CONFIRMED"
        ),
        ClientQuotationEntity(
            id = "qt_corp_002",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID,
            quotationNumber = "QT-2026-002",
            invoiceNumber = "INV-2026-002",
            clientName = "Priya Deshmukh (Nexon Tech)",
            clientPhone = "+91 98201 77654",
            clientAddress = "Hitec City, Hyderabad, TS",
            basePackageAmount = 8_20_000L,
            extraPlateRate = 850L,
            discountAmount = 0L,
            gstEnabled = true,
            gstPercent = 18.0,
            termsAndNotes = "Corporate PO net-15 terms. TDS certificate to be shared within 7 working days.",
            status = "SENT"
        ),
        ClientQuotationEntity(
            id = "qt_bday_003",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = SeedData.EVENT_BIRTHDAY_ID,
            quotationNumber = "QT-2026-003",
            invoiceNumber = "INV-2026-003",
            clientName = "Meera & Rohan Das",
            clientPhone = "+91 94370 55890",
            clientAddress = "Saheed Nagar, Bhubaneswar, OD",
            basePackageAmount = 3_40_000L,
            extraPlateRate = 650L,
            discountAmount = 10_000L,
            gstEnabled = false,
            gstPercent = 18.0,
            termsAndNotes = "Full balance payable before evening cake cutting.",
            status = "FINALIZED"
        )
    )

    fun starterPaymentSlabs(now: Long): List<PaymentSlabEntity> = listOf(
        PaymentSlabEntity(
            id = "slab_w_1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, quotationId = "qt_wedding_001",
            slabTitle = "Booking Advance", percent = 30.0, expectedAmount = 5_00_000L, dueDate = "15 Nov 2026", isPaid = true
        ),
        PaymentSlabEntity(
            id = "slab_w_2", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, quotationId = "qt_wedding_001",
            slabTitle = "Haldi & Pre-Event Milestone", percent = 40.0, expectedAmount = 5_20_000L, dueDate = "18 Dec 2026", isPaid = true
        ),
        PaymentSlabEntity(
            id = "slab_w_3", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, quotationId = "qt_wedding_001",
            slabTitle = "Final Settlement (Actuals)", percent = 30.0, expectedAmount = 4_30_000L, dueDate = "26 Dec 2026", isPaid = false
        ),
        PaymentSlabEntity(
            id = "slab_c_1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, quotationId = "qt_corp_002",
            slabTitle = "PO Confirmation Advance", percent = 50.0, expectedAmount = 4_10_000L, dueDate = "20 Dec 2026", isPaid = true
        ),
        PaymentSlabEntity(
            id = "slab_c_2", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, quotationId = "qt_corp_002",
            slabTitle = "Post-Summit Final Bill", percent = 50.0, expectedAmount = 4_10_000L, dueDate = "15 Jan 2027", isPaid = false
        ),
        PaymentSlabEntity(
            id = "slab_b_1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_BIRTHDAY_ID, quotationId = "qt_bday_003",
            slabTitle = "Full Settled Package", percent = 100.0, expectedAmount = 3_30_000L, dueDate = "10 Dec 2026", isPaid = true
        )
    )

    fun starterLedgerEntries(now: Long): List<LedgerEntryEntity> = listOf(
        // Client payments
        LedgerEntryEntity(
            id = "ldg_w_c1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L * 10, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "CLIENT", partyId = "cli_chatterjee", partyName = "Arvind Chatterjee",
            direction = "INCOME", category = "CLIENT_PAYMENT", amount = 5_00_000L, paymentMode = "BANK_TRANSFER",
            referenceNote = "RTGS Booking Advance", billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.OWNER.name, loggedByName = "Owner", timestamp = now - 86_400_000L * 10
        ),
        LedgerEntryEntity(
            id = "ldg_w_c2", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L * 2, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "CLIENT", partyId = "cli_chatterjee", partyName = "Arvind Chatterjee",
            direction = "INCOME", category = "CLIENT_PAYMENT", amount = 5_20_000L, paymentMode = "UPI",
            referenceNote = "NEFT Haldi Milestone", billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.OWNER.name, loggedByName = "Owner", timestamp = now - 86_400_000L * 2
        ),
        LedgerEntryEntity(
            id = "ldg_c_c1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L * 3, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, partyType = "CLIENT", partyId = "cli_nexon", partyName = "Nexon Tech",
            direction = "INCOME", category = "CLIENT_PAYMENT", amount = 4_10_000L, paymentMode = "BANK_TRANSFER",
            referenceNote = "PO-8841 50% Advance", billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.OWNER.name, loggedByName = "Owner", timestamp = now - 86_400_000L * 3
        ),
        LedgerEntryEntity(
            id = "ldg_b_c1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L * 6, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_BIRTHDAY_ID, partyType = "CLIENT", partyId = "cli_das", partyName = "Meera & Rohan Das",
            direction = "INCOME", category = "CLIENT_PAYMENT", amount = 3_30_000L, paymentMode = "UPI",
            referenceNote = "Full Settlement UPI", billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.OWNER.name, loggedByName = "Owner", timestamp = now - 86_400_000L * 6
        ),
        // Grocery & Vendor entries
        LedgerEntryEntity(
            id = "ldg_w_g1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "VENDOR", partyId = "vnd_mandi", partyName = "Posta Wholesale Mandi",
            direction = "EXPENSE", category = "GROCERY_BILL", amount = 1_45_000L, paymentMode = "CASH",
            referenceNote = "Dry spices, rice & edible oils", billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.OWNER.name, loggedByName = "Owner", timestamp = now - 86_400_000L
        ),
        LedgerEntryEntity(
            id = "ldg_w_v1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 43_200_000L, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "VENDOR", partyId = "vnd_sound", partyName = "Sonar Bangla Sound & DJ",
            direction = "EXPENSE", category = "VENDOR_BILL", amount = 95_000L, paymentMode = "BANK_TRANSFER",
            referenceNote = "Sangeet line-array & LED wall", billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.OWNER.name, loggedByName = "Owner", timestamp = now - 43_200_000L
        ),
        LedgerEntryEntity(
            id = "ldg_w_vp1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 36_000_000L, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "VENDOR", partyId = "vnd_sound", partyName = "Sonar Bangla Sound & DJ",
            direction = "EXPENSE", category = "VENDOR_PAYMENT", amount = 45_000L, paymentMode = "UPI",
            referenceNote = "Part advance paid via UPI", billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.OWNER.name, loggedByName = "Owner", timestamp = now - 36_000_000L
        ),
        // Supervisor petty cash spends (2 PENDING_APPROVAL, 1 APPROVED)
        LedgerEntryEntity(
            id = "ldg_pc_1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 7_200_000L, updatedBy = "EDP-4829-KIT01", syncStatus = SyncStatus.PENDING.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "PETTY_CASH", partyId = AppRole.KITCHEN_SUPERVISOR.name,
            partyName = "Suman Ghosh", direction = "EXPENSE", category = "PETTY_CASH_SPEND", amount = 4_850L,
            paymentMode = "CASH", referenceNote = "Extra ice blocks, tissue rolls & lemon crates",
            billPhotoUri = null, approvalStatus = "PENDING_APPROVAL",
            loggedByRole = AppRole.KITCHEN_SUPERVISOR.name, loggedByName = "Suman Ghosh", timestamp = now - 7_200_000L
        ),
        LedgerEntryEntity(
            id = "ldg_pc_2", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 3_600_000L, updatedBy = "EV-8841", syncStatus = SyncStatus.PENDING.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "PETTY_CASH", partyId = AppRole.LOGISTICS_SUPERVISOR.name,
            partyName = "Rajesh Verma", direction = "EXPENSE", category = "PETTY_CASH_SPEND", amount = 2_600L,
            paymentMode = "CASH", referenceNote = "Airport Toll & VIP tempo diesel top-up",
            billPhotoUri = null, approvalStatus = "PENDING_APPROVAL",
            loggedByRole = AppRole.LOGISTICS_SUPERVISOR.name, loggedByName = "Rajesh Verma", timestamp = now - 3_600_000L
        ),
        LedgerEntryEntity(
            id = "ldg_pc_3", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 28_800_000L, updatedBy = "EDP-4829-DEC02", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, partyType = "PETTY_CASH", partyId = AppRole.DECOR_STOCK_SUPERVISOR.name,
            partyName = "Ananya Roy", direction = "EXPENSE", category = "PETTY_CASH_SPEND", amount = 3_200L,
            paymentMode = "CASH", referenceNote = "Emergency marigold garlands (morning mandi)",
            billPhotoUri = null, approvalStatus = "APPROVED",
            loggedByRole = AppRole.DECOR_STOCK_SUPERVISOR.name, loggedByName = "Ananya Roy", timestamp = now - 28_800_000L
        )
    )

    fun starterWallets(now: Long): List<PettyCashWalletEntity> = listOf(
        PettyCashWalletEntity(
            id = "wal_kit_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L * 2, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, supervisorId = AppRole.KITCHEN_SUPERVISOR.name, supervisorName = "Suman Ghosh",
            amountHandedOver = 25_000L, timestamp = now - 86_400_000L * 2, notes = "Kitchen float for Haldi + Wedding"
        ),
        PettyCashWalletEntity(
            id = "wal_dec_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L * 2, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, supervisorId = AppRole.DECOR_STOCK_SUPERVISOR.name, supervisorName = "Ananya Roy",
            amountHandedOver = 18_000L, timestamp = now - 86_400_000L * 2, notes = "Mandi flowers & hardware petty cash"
        ),
        PettyCashWalletEntity(
            id = "wal_log_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, supervisorId = AppRole.LOGISTICS_SUPERVISOR.name, supervisorName = "Rajesh Verma",
            amountHandedOver = 12_000L, timestamp = now - 86_400_000L, notes = "Fleet toll, parking & driver bhatta"
        )
    )

    fun starterStaffAttendance(now: Long): List<StaffAttendanceEntity> = listOf(
        StaffAttendanceEntity(
            id = "stf_1", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, staffName = "Bikash Halwai", phone = "+91 98311 22101",
            staffRole = "Head Maharaj", shiftDate = "24 Dec 2026", dailyWage = 2_500L, overtimeAmount = 500L,
            advancePaid = 1_000L, isPresent = true, isSettled = false
        ),
        StaffAttendanceEntity(
            id = "stf_2", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, staffName = "Raju Mondal", phone = "+91 98311 22104",
            staffRole = "Steward Captain", shiftDate = "24 Dec 2026", dailyWage = 1_200L, overtimeAmount = 300L,
            advancePaid = 500L, isPresent = true, isSettled = false
        ),
        StaffAttendanceEntity(
            id = "stf_3", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, staffName = "Kartik Electrician", phone = "+91 98311 22119",
            staffRole = "DG & Lighting Tech", shiftDate = "24 Dec 2026", dailyWage = 1_400L, overtimeAmount = 0L,
            advancePaid = 1_400L, isPresent = true, isSettled = true
        ),
        StaffAttendanceEntity(
            id = "stf_4", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = SeedData.OWNER_BUSINESS_ID, syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, staffName = "Deepak AV Rig", phone = "+91 98480 44120",
            staffRole = "Stage Tech", shiftDate = "06 Jan 2027", dailyWage = 1_800L, overtimeAmount = 400L,
            advancePaid = 0L, isPresent = true, isSettled = false
        )
    )
}
