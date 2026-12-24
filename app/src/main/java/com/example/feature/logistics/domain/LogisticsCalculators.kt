package com.example.feature.logistics.domain

import com.example.core.database.logistics.EventChecklistEntity
import com.example.core.database.logistics.LodgingPropertyEntity
import com.example.core.database.logistics.PrintingOrderEntity
import com.example.core.database.logistics.RoomAllocationEntity
import com.example.core.database.logistics.VehicleBookingEntity
import com.example.core.types.MasterLibraryItem
import java.util.Calendar
import kotlin.math.roundToLong

object PrintingCalculator {
    fun calculate(
        pricingMode: PrintPricingMode,
        widthFt: Double,
        heightFt: Double,
        quantity: Int,
        vendorUnitRate: Long,
        clientUnitRate: Long,
        designCharge: Long
    ): PrintingCostBreakdown {
        val qty = quantity.coerceAtLeast(1)
        val safeW = widthFt.coerceAtLeast(0.0)
        val safeH = heightFt.coerceAtLeast(0.0)
        val safeDesign = designCharge.coerceAtLeast(0L)

        return if (pricingMode == PrintPricingMode.SQ_FT) {
            val totalArea = safeW * safeH * qty
            val vendorCost = (totalArea * vendorUnitRate.coerceAtLeast(0L)).roundToLong() + safeDesign
            val clientPrice = (totalArea * clientUnitRate.coerceAtLeast(0L)).roundToLong() + safeDesign
            PrintingCostBreakdown(
                totalAreaSqFt = totalArea,
                vendorCost = vendorCost,
                clientPrice = clientPrice,
                profitMargin = clientPrice - vendorCost
            )
        } else {
            val vendorCost = qty.toLong() * vendorUnitRate.coerceAtLeast(0L) + safeDesign
            val clientPrice = qty.toLong() * clientUnitRate.coerceAtLeast(0L) + safeDesign
            PrintingCostBreakdown(
                totalAreaSqFt = 0.0,
                vendorCost = vendorCost,
                clientPrice = clientPrice,
                profitMargin = clientPrice - vendorCost
            )
        }
    }

    fun calculate(order: PrintingOrderEntity): PrintingCostBreakdown {
        val mode = runCatching { PrintPricingMode.valueOf(order.pricingMode) }.getOrDefault(PrintPricingMode.PER_PIECE)
        return calculate(
            pricingMode = mode,
            widthFt = order.widthFt,
            heightFt = order.heightFt,
            quantity = order.quantity,
            vendorUnitRate = order.vendorUnitRate,
            clientUnitRate = order.clientUnitRate,
            designCharge = order.designCharge
        )
    }

    /**
     * Proof Approval Safety Guard: prevents moving an order to SENT_TO_PRESS
     * before CLIENT_PROOF_APPROVED is locked.
     */
    fun needsProofApprovalGuard(order: PrintingOrderEntity, targetStage: PrintWorkflowStage): Boolean {
        val current = runCatching { PrintWorkflowStage.valueOf(order.workflowStage) }
            .getOrDefault(PrintWorkflowStage.CONTENT_RECEIVED)
        val proofAlreadyLocked = order.proofApprovedAt != null || current.stepIndex >= PrintWorkflowStage.CLIENT_PROOF_APPROVED.stepIndex
        return targetStage == PrintWorkflowStage.SENT_TO_PRESS && !proofAlreadyLocked
    }
}

object LogisticsFinanceAggregator {
    fun summarize(
        eventId: String,
        properties: List<LodgingPropertyEntity>,
        rooms: List<RoomAllocationEntity>,
        vehicles: List<VehicleBookingEntity>,
        printingOrders: List<PrintingOrderEntity>,
        checklists: List<EventChecklistEntity>
    ): LogisticsFinanceSummary {
        val propsById = properties.filter { it.eventId == eventId }.associateBy { it.id }
        val eventRooms = rooms.filter { it.eventId == eventId }

        var lodgingBase = 0L
        var lodgingExtras = 0L
        eventRooms.forEach { room ->
            val prop = propsById[room.propertyId]
            val roomRate = prop?.defaultRoomRate ?: 0L
            val mattressRate = prop?.extraMattressRate ?: 0L
            lodgingBase += roomRate + (room.extraMattressCount.coerceAtLeast(0).toLong() * mattressRate)
            lodgingExtras += room.roomServiceExtrasCost.coerceAtLeast(0L) + room.lateCheckoutPenalty.coerceAtLeast(0L)
        }

        val eventVehicles = vehicles.filter { it.eventId == eventId }
        val travelsTotal = eventVehicles.sumOf { v ->
            v.baseFare.coerceAtLeast(0L) +
                v.extraKmOrHrCharge.coerceAtLeast(0L) +
                v.driverBhattaFood.coerceAtLeast(0L) +
                v.nightHaltCharge.coerceAtLeast(0L) +
                v.tollParkingCharge.coerceAtLeast(0L)
        }

        val eventPrints = printingOrders.filter { it.eventId == eventId }
        var printVendor = 0L
        var printClient = 0L
        eventPrints.forEach { order ->
            val b = PrintingCalculator.calculate(order)
            printVendor += b.vendorCost
            printClient += b.clientPrice
        }

        val checklistEst = checklists.filter { it.eventId == eventId }.sumOf { it.estimatedCost.coerceAtLeast(0L) }

        return LogisticsFinanceSummary(
            eventId = eventId,
            lodgingRoomsCount = eventRooms.size,
            lodgingBaseTotal = lodgingBase,
            lodgingExtrasTotal = lodgingExtras,
            lodgingTotal = lodgingBase + lodgingExtras,
            vehiclesCount = eventVehicles.size,
            travelsTotal = travelsTotal,
            printingOrdersCount = eventPrints.size,
            printingVendorTotal = printVendor,
            printingClientTotal = printClient,
            printingProfit = printClient - printVendor,
            checklistEstimatedTotal = checklistEst
        )
    }

    /**
     * Checks if a hotel's checkout rule time (e.g., "11:00 AM") has passed today while guest is still CHECKED_IN.
     */
    fun isCheckoutOverdue(room: RoomAllocationEntity, property: LodgingPropertyEntity?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (room.checkInStatus != RoomCheckInStatus.CHECKED_IN.name) return false
        val rule = property?.checkOutRuleTime?.trim().orEmpty()
        if (rule.isBlank()) return false
        val parsedHourMinute = parseRuleTime(rule) ?: return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val ruleMinutes = parsedHourMinute.first * 60 + parsedHourMinute.second
        return nowMinutes > ruleMinutes
    }

    private fun parseRuleTime(rule: String): Pair<Int, Int>? {
        val upper = rule.uppercase()
        val match = Regex("(\\d{1,2}):(\\d{2})\\s*(AM|PM)?").find(upper) ?: return null
        var h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        val amPm = match.groupValues[3]
        if (amPm == "PM" && h < 12) h += 12
        if (amPm == "AM" && h == 12) h = 0
        return h to m
    }
}

object ChecklistTemplateLibrary {
    val defaultPacks: List<ChecklistTemplatePack> = listOf(
        ChecklistTemplatePack(
            id = "tpl_wedding",
            name = "Wedding & Rituals (Dashakarma)",
            description = "Purohit, Dashakarma samagri, floral garlands, mandap & baraat timing",
            items = listOf(
                ChecklistTemplateItemSpec(ChecklistCategory.RITUAL_DASHAKARMA, "Dashakarma Samagri Box & Ghee/Camphor Verification", "Purohit & Family Coordinator", "1 day before Biye", 4500L),
                ChecklistTemplateItemSpec(ChecklistCategory.RITUAL_DASHAKARMA, "Purohit Arrival & Muhurat Lagna Timing Confirmation", "Pt. Subhasish Banerjee", "Confirm 4h before lagna", 11000L),
                ChecklistTemplateItemSpec(ChecklistCategory.RITUAL_DASHAKARMA, "Fresh Rose/Orchid Garland (Jaimala) & Topor Pickup", "Maa Tara Florals", "Keep in cold box until ceremony", 3200L),
                ChecklistTemplateItemSpec(ChecklistCategory.VENUE_SETUP, "Mandap Agni Kund, Brass Kalash & Banana Leaf Setup", "Decor Team", "After Pandal truss complete", 2500L),
                ChecklistTemplateItemSpec(ChecklistCategory.GENERATOR_SOUND, "62kVA DG Diesel Tank Check & 10 PM Sound Limit Notice", "Sound Operator", "Before Baraat DJ kickoff", 6000L)
            )
        ),
        ChecklistTemplatePack(
            id = "tpl_corporate",
            name = "Corporate Summit / Gala",
            description = "LED wall test, wireless mics, registration desk & executive ID badges",
            items = listOf(
                ChecklistTemplateItemSpec(ChecklistCategory.CORPORATE_AV, "LED Wall P3 Resolution & HDMI Backup Laptop Test", "AV Engineer", "2 hours before keynote", 0L),
                ChecklistTemplateItemSpec(ChecklistCategory.CORPORATE_AV, "Wireless Lapel & Handheld Mic Fresh Battery Check", "Stage Audio Crew", "After AV soundcheck", 800L),
                ChecklistTemplateItemSpec(ChecklistCategory.VENUE_SETUP, "Registration Desk, Printed Lanyards & ID Badges Sorting", "Front Desk Team", "After Printing press delivery", 3500L),
                ChecklistTemplateItemSpec(ChecklistCategory.CORPORATE_AV, "Stage Podium Mic, Speaker Timer & Green Room Refreshments", "Show Caller", "1 hour before doors open", 1500L)
            )
        ),
        ChecklistTemplatePack(
            id = "tpl_birthday",
            name = "Birthday / Milestone Party",
            description = "Cake table timing, return gifts, kids anchor & photo backdrop",
            items = listOf(
                ChecklistTemplateItemSpec(ChecklistCategory.VENUE_SETUP, "Theme Backdrop & Balloon Arch Final Inspection", "Decor Supervisor", "3 hours before guests arrive", 0L),
                ChecklistTemplateItemSpec(ChecklistCategory.VENUE_SETUP, "Designer Cake Arrival, Knife & Sparkler Candle Check", "Bakery Delivery", "Keep chilled till cake-cut cue", 4500L),
                ChecklistTemplateItemSpec(ChecklistCategory.VENUE_SETUP, "Kids Return Gift Hamper Count & Tagging", "Hospitality Desk", "Verify final RSVP count", 6000L),
                ChecklistTemplateItemSpec(ChecklistCategory.GENERATOR_SOUND, "Ambient Playlist & Cordless Mic Test for Anchor", "DJ / Sound Tech", "1 hour before kickoff", 1200L)
            )
        ),
        ChecklistTemplatePack(
            id = "tpl_public",
            name = "Public Rally / Fair / Puja",
            description = "Local permissions, barricade safety, generator diesel & 10 PM sound limit",
            items = listOf(
                ChecklistTemplateItemSpec(ChecklistCategory.PUBLIC_PERMISSIONS, "Police, Municipal & Fire Safety NOC Copy at Control Desk", "Agency Compliance Lead", "Mandatory before gate opening", 2500L),
                ChecklistTemplateItemSpec(ChecklistCategory.PUBLIC_PERMISSIONS, "Loudspeaker Permit & Strict 10 PM Sound Cut-Off Reminder", "Stage Manager", "Post at DJ/PA console", 0L),
                ChecklistTemplateItemSpec(ChecklistCategory.GENERATOR_SOUND, "Generator Diesel Reserve Drums & Changeover Switch Test", "Electrical Crew", "Before evening peak crowd", 9500L),
                ChecklistTemplateItemSpec(ChecklistCategory.VENUE_SETUP, "Barricades, Emergency Exit Signage & First-Aid Booth", "Field Security", "After tent/pandal setup", 4000L)
            )
        )
    )

    /**
     * Merges user-added Master Library CHECKLIST templates with default starter packs so
     * Settings -> Master Library edits appear directly in Event Checklists.
     */
    fun buildAvailablePacks(libraryItems: List<MasterLibraryItem>): List<ChecklistTemplatePack> {
        val customItems = libraryItems.filter { it.type.equals("CHECKLIST", ignoreCase = true) }
        if (customItems.isEmpty()) return defaultPacks
        val customPack = ChecklistTemplatePack(
            id = "tpl_master_custom",
            name = "Custom Master Library Checklists",
            description = "User-edited templates saved in Settings → Master Library",
            items = customItems.map { item ->
                ChecklistTemplateItemSpec(
                    category = ChecklistCategory.CUSTOM,
                    title = item.name,
                    assignedPersonOrVendor = "Event Team",
                    dependencyNote = item.subtitle.ifBlank { "From Master Library" },
                    estimatedCost = 0L
                )
            }
        )
        return defaultPacks + customPack
    }
}
