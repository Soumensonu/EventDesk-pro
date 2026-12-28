package com.example.core.ai

import com.example.core.i18n.AppLanguage
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.finance.domain.SeasonFinanceSummary
import com.example.feature.finance.ui.FinanceDataState
import com.example.feature.leads.LeadsDataState
import com.example.feature.maintenance.OpsDataState
import com.example.feature.maintenance.daysUntilEpoch
import com.example.feature.stock.ui.StockDataState
import com.example.feature.team.TeamDateUtils
import com.example.feature.team.TeamPlanningDataState
import com.example.feature.timeline.ScheduleDataState
import com.example.core.database.events.CueStatus
import com.example.core.database.events.TimelineTimeUtils
import com.example.features.workspace.EventDeskUiState
import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds a compact, live Room v9 context snapshot for Gemini.
 * Strictly enforces role boundaries: when isOwner == false, all finance/P&L/dues/global ledger
 * totals and client billing amounts are completely excluded so restricted numbers cannot leak.
 */
object AiContextBuilder {

    fun buildSystemInstruction(
        responseLanguage: AiResponseLanguage,
        appLanguage: AppLanguage,
        isOwner: Boolean,
        roleTitle: String,
        privacyMasked: Boolean
    ): String {
        val targetLanguage = when (responseLanguage) {
            AiResponseLanguage.FOLLOW_APP -> "${appLanguage.englishName} (${appLanguage.nativeName})"
            else -> responseLanguage.instructionName
        }

        val ownerRestriction = if (isOwner) {
            "Active Role: OWNER (Full access to all modules including Finance, P&L, Udhaari, and Reports)." +
                if (privacyMasked) {
                    " Note: Privacy Eye is currently ON in the UI, so remind user briefly if sharing sensitive figures."
                } else ""
        } else {
            "Active Role: SUPERVISOR ($roleTitle). STRICT ACCESS RULE: You have NO access to Profit & Loss, global ledger totals, client billing dues, vendor payables, or owner financial summaries. Refuse any request for those restricted numbers and NEVER output ADD_EXPENSE or RECORD_PAYMENT actions."
        }

        return """
            You are the built-in EventDesk Pro AI Assistant for an Indian Event Management & Catering business.
            $ownerRestriction
            Always reply in: $targetLanguage.

            CRITICAL OUTPUT FORMAT:
            Respond ONLY with a single valid JSON object (no markdown fences, no commentary outside JSON):
            {
              "reply": "Clear, helpful, concise answer formatted cleanly for mobile reading.",
              "actions": [
                {
                  "type": "ONE_OF_ALLOWED_TYPES",
                  "title": "Short card title",
                  "summary": "Clear human-readable summary of what will happen",
                  "data": { "key": "value" }
                }
              ]
            }

            If the user is only asking a question (query/read), return "actions": [].
            Never claim you already saved or deleted data — always propose actions inside "actions" so the user can tap Confirm & Save.

            ALLOWED ACTION TYPES AND "data" FIELDS:
            1. CREATE_EVENT: title, categoryLabel, clientName, clientPhone, venue, startDate (dd MMM yyyy), endDate (dd MMM yyyy), guestCount, totalBudget, advanceNote, notes
            2. UPDATE_EVENT: eventId (or matchTitle), title, venue, startDate, endDate, guestCount, clientName, clientPhone, totalBudget, notes
            3. ADD_STOCK_ITEM: itemName, category (TENT_PANDAL|LIGHTING_SOUND|DECOR_FLORALS|CROCKERY_UTENSILS|FURNITURE|GENERATOR_POWER|CUSTOM), stockType (RETURNABLE_ASSET|ONE_TIME_CONSUMABLE), ownershipMode (OWN_ONLY|RENT_ONLY|HYBRID), totalOwnQty, unit (pcs|set|ft|sqft|pair|kg|gm|ltr|ml), lowStockThreshold, defaultRentalRate, purchaseCostPrice, notes
            4. STOCK_IN: itemId (or itemName), addedQty, unitPrice, supplierName, note
            5. UPDATE_STOCK_QTY: itemId (or itemName), totalOwnQty, note
            6. LOG_REPAIR_OR_LOST: itemId (or itemName), kind (REPAIR|LOST), qty, note
            7. GENERATE_EVENT_MENU: eventId (or eventTitle), guestCount, regionTag (BENGALI|NORTH_INDIAN|SOUTH_INDIAN|ODIA|PAN_INDIA), sessionTitle, dietPreference (ALL|VEG_ONLY|NON_VEG_ONLY), recipeNames (comma-separated matching recipe names from context)
            8. GENERATE_GROCERY_LIST: eventTitle, guestCount, regionTag, itemsText (formatted multiline list with exact kg/gm/ltr/ml/pcs quantities)
            9. CREATE_CLIENT: clientName, phone, alternatePhone, address, preferencesNote, tags (comma-separated: VIP,REPEAT,CORPORATE,FAMILY)
            10. CREATE_VENDOR: vendorName, phone, category, address, defaultCreditDays, notes
            11. DRAFT_WHATSAPP_MESSAGE: recipientName, recipientPhone, messageText
            12. CREATE_MAINTENANCE_LOG: itemName, category (CATERING_EQUIPMENT|TENT_PANDAL|SOUND_LIGHT|DECOR_PROPS|TRAVELS_VEHICLE|GENERATOR|OTHER), quantity, serviceType (REPAIR|WELDING|REGULAR_SERVICE|REPLACEMENT_PART), issueDescription, workshopOrTechName, workshopPhone, estimatedCost, reminderDate, notes
            13. ADD_EXPENSE (OWNER ONLY): eventId (or GLOBAL_OVERHEAD), partyName, category (PETTY_CASH_SPEND|VENDOR_PAYMENT|GROCERY_PURCHASE|MAINTENANCE_EXPENSE|MISC_EXPENSE), amount, paymentMode (CASH|UPI|BANK), referenceNote
            14. RECORD_PAYMENT (OWNER ONLY): eventId, partyName, amount, paymentMode (CASH|UPI|BANK), referenceNote
            15. DELETE_RECORD: targetType (EVENT|STOCK_ITEM|VENDOR|CLIENT|MAINTENANCE), targetId (or targetName), reason
            16. CREATE_LEAD: clientName, phone, eventType (Wedding|Reception|Birthday|Corporate|Pooja / Religious|Other), preferredDate (yyyy-MM-dd), guestCount, venue, estimatedBudget, followUpDate (yyyy-MM-dd), source (WhatsApp|Phone Call|Referral|Walk-in|Social Media|Other), notes

            Supported stock units include: pcs, set, ft, sqft, pair, kg, gm, ltr, ml.
            When asked for a menu or grocery list, scale quantities realistically for the guest count using exact kg, gm, ltr, ml, and pcs units.
        """.trimIndent()
    }

    fun buildLiveContextSnapshot(
        state: EventDeskUiState,
        stockState: StockDataState,
        cateringState: CateringDataState,
        opsState: OpsDataState,
        financeState: FinanceDataState,
        seasonFinance: SeasonFinanceSummary,
        teamState: TeamPlanningDataState? = null,
        leadsState: LeadsDataState? = null,
        scheduleState: ScheduleDataState? = null,
        batch5State: com.example.feature.passes.Batch5DataState? = null
    ): String {
        val isOwner = state.isOwner
        val root = JSONObject()
        root.put("businessId", state.activeWorkspaceCode)
        root.put("activeRole", if (isOwner) "OWNER" else state.activeRole.title)
        root.put("uiLanguage", state.prefs.uiLanguage.englishName)

        // 1. Events
        val eventsArr = JSONArray()
        state.events.take(25).forEach { ev ->
            val pendingTasks = ev.checklist.count { !it.done }
            eventsArr.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("title", ev.title)
                    put("category", ev.categoryLabel)
                    put("status", ev.status.name)
                    put("startDate", ev.startDate)
                    put("endDate", ev.endDate)
                    put("venue", ev.venue)
                    put("guests", ev.guestCount)
                    put("clientName", ev.clientName)
                    put("clientPhone", ev.clientPhone)
                    put("pendingTasks", pendingTasks)
                    if (isOwner) {
                        put("budget", ev.totalBudget)
                        put("collected", ev.amountCollected)
                    }
                }
            )
        }
        root.put("events", eventsArr)

        // 2. Stock & Godown
        val stockArr = JSONArray()
        val bookedByItem = stockState.allocations
            .filter { it.status != "CLEARED" && it.ownAllocatedQty > 0 }
            .groupBy { it.inventoryItemId }
            .mapValues { (_, allocs) -> allocs.sumOf { it.ownAllocatedQty } }
        stockState.inventory.take(45).forEach { item ->
            val booked = bookedByItem[item.id] ?: 0
            val available = (item.totalOwnQty - item.underRepairQty - item.writtenOffQty - booked).coerceAtLeast(0)
            val isLow = item.lowStockThreshold > 0 && available <= item.lowStockThreshold
            stockArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.itemName)
                    put("stockType", item.stockType)
                    put("category", item.category)
                    put("unit", item.unit)
                    put("ownQty", item.totalOwnQty)
                    put("underRepair", item.underRepairQty)
                    put("writtenOff", item.writtenOffQty)
                    put("booked", booked)
                    put("available", available)
                    put("lowStockThreshold", item.lowStockThreshold)
                    if (isLow) put("lowStockAlert", true)
                    if (isOwner) {
                        put("rentalRate", item.defaultRentalRate)
                    }
                }
            )
        }
        root.put("stockItems", stockArr)
        root.put("activeStockClashes", stockState.activeClashesCount(cleaningBufferEnabled = true))
        root.put("overdueReturnAlerts", stockState.deadlinesAlertCount())

        val kitsArr = JSONArray()
        stockState.kits.take(25).forEach { kit ->
            kitsArr.put(
                JSONObject().apply {
                    put("id", kit.id)
                    put("name", kit.name)
                    put("category", kit.category)
                    put("itemCount", stockState.itemsForKit(kit.id).size)
                }
            )
        }
        root.put("stockKits", kitsArr)
        root.put("qrPrefixNote", "Stock items use EDP:STK:<id> and Kits use EDP:KIT:<id>")

        // 3. Vendors (no payable dues for Supervisor)
        val vendorsArr = JSONArray()
        stockState.vendors.take(30).forEach { v ->
            vendorsArr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("name", v.vendorName)
                    put("category", v.category)
                    put("phone", v.phone)
                    put("reliability", v.reliabilityScore)
                    put("faults", v.totalFaultsCount)
                }
            )
        }
        root.put("vendors", vendorsArr)

        // 4. Catering & Recipes
        val regions = JSONArray()
        cateringState.regions.forEach { regions.put(it.regionName) }
        root.put("recipeRegions", regions)

        val recipesArr = JSONArray()
        cateringState.recipes.take(40).forEach { r ->
            recipesArr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("category", r.category)
                    put("region", r.regionTag)
                    put("diet", r.dietTag)
                    put("baseGuests", r.baseGuestCount)
                }
            )
        }
        root.put("recipes", recipesArr)

        // 5. Clients (billing strictly excluded for Supervisor)
        val clientsArr = JSONArray()
        opsState.clientProfiles.take(30).forEach { c ->
            clientsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.clientName)
                    put("phone", c.phone)
                    put("tags", c.tags)
                    put("preferences", c.preferencesNote)
                    if (isOwner) {
                        put("eventsCount", c.totalEventsCount)
                        put("billed", c.totalBilledAmount.toLong())
                        put("paid", c.totalPaidAmount.toLong())
                    }
                }
            )
        }
        root.put("clients", clientsArr)

        // 6. Maintenance & Vehicle Compliance
        val mntArr = JSONArray()
        opsState.maintenanceRecords.filter { it.status == "IN_SERVICE" }.take(20).forEach { m ->
            mntArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("item", m.itemName)
                    put("qty", m.quantity)
                    put("issue", m.issueDescription)
                    put("serviceType", m.serviceType)
                    put("workshop", m.workshopOrTechName)
                    put("status", m.status)
                    if (isOwner) put("estimatedCost", m.estimatedCost.toLong())
                }
            )
        }
        root.put("pendingMaintenance", mntArr)

        val complianceArr = JSONArray()
        opsState.vehicleCompliance.forEach { vc ->
            val daysLeft = daysUntilEpoch(vc.expiryDate)
            if (daysLeft <= vc.reminderDaysBefore) {
                complianceArr.put(
                    JSONObject().apply {
                        put("vehicle", vc.vehicleNumber)
                        put("label", vc.vehicleLabel)
                        put("docType", vc.documentType)
                        put("daysLeft", daysLeft)
                        put("state", if (daysLeft < 0) "EXPIRED" else "EXPIRING_SOON")
                    }
                )
            }
        }
        root.put("vehicleComplianceAlerts", complianceArr)

        // 7. Team Planning & Crew Availability (pay rates strictly excluded for Supervisor)
        if (teamState != null) {
            val eventsById = state.events.associateBy { it.id }
            val crewArr = JSONArray()
            teamState.crewMembers.take(40).forEach { member ->
                crewArr.put(
                    JSONObject().apply {
                        put("id", member.id)
                        put("name", member.name)
                        put("role", member.role)
                        put("phone", member.phone)
                        if (isOwner && member.defaultRate != null && member.defaultRate > 0.0) {
                            put("payType", member.payType)
                            put("defaultRate", member.defaultRate)
                        }
                    }
                )
            }
            root.put("crewRoster", crewArr)

            val todayIso = TeamDateUtils.todayIso()
            val tomorrowIso = TeamDateUtils.offsetIso(1)
            val upcomingDates = (0..6).map { TeamDateUtils.offsetIso(it) }
            val conflictsArr = JSONArray()
            upcomingDates.forEach { iso ->
                teamState.conflictsForDate(iso, eventsById).forEach { conflict ->
                    conflictsArr.put(
                        JSONObject().apply {
                            put("date", iso)
                            put("crewName", conflict.crewName)
                            put("overlappingEvents", JSONArray(conflict.eventNames))
                        }
                    )
                }
            }
            root.put("teamConflictsNext7Days", conflictsArr)

            val shiftsArr = JSONArray()
            teamState.assignments.take(40).forEach { asg ->
                val crewName = teamState.crewById(asg.crewMemberId)?.name ?: "Crew"
                val evTitle = eventsById[asg.eventId]?.title ?: asg.eventId
                shiftsArr.put(
                    JSONObject().apply {
                        put("date", asg.shiftDate)
                        put("crewName", crewName)
                        put("event", evTitle)
                        put("role", asg.dutyRole)
                        put("time", "${asg.startTime}-${asg.endTime}")
                        put("status", asg.status)
                        put("isTeamLeader", asg.isTeamLeader)
                        if (isOwner && asg.agreedPay != null && asg.agreedPay > 0.0) {
                            put("agreedPay", asg.agreedPay)
                            put("advancePaid", asg.advancePaid)
                        }
                    }
                )
            }
            root.put("crewShifts", shiftsArr)
            root.put("todayIsoDate", todayIso)
            root.put("tomorrowIsoDate", tomorrowIso)
        }

        // 8. Leads & Quotes Pipeline (budget amounts strictly excluded for Supervisor)
        if (leadsState != null) {
            val stageObj = JSONObject()
            leadsState.stageCounts.forEach { (stage, cnt) -> stageObj.put(stage, cnt) }
            val overdueArr = JSONArray()
            leadsState.overdueFollowUps.take(25).forEach { l ->
                overdueArr.put(
                    JSONObject().apply {
                        put("id", l.id)
                        put("clientName", l.clientName)
                        put("phone", l.phone)
                        put("eventType", l.eventType)
                        put("preferredDate", l.preferredDate ?: "")
                        put("followUpDate", l.followUpDate ?: "")
                        put("stage", l.stage)
                        if (isOwner && l.estimatedBudget != null && l.estimatedBudget > 0.0) {
                            put("estimatedBudget", l.estimatedBudget)
                        }
                    }
                )
            }
            root.put(
                "leadsPipeline",
                JSONObject().apply {
                    put("totalLeads", leadsState.leads.size)
                    put("stageCounts", stageObj)
                    put("overdueFollowUpsCount", leadsState.overdueFollowUps.size)
                    put("overdueFollowUps", overdueArr)
                }
            )
        }

        // 8b. Multi-Day Functions & Auto-Shifting Timeline Cues (packageAmount strictly Owner only)
        if (scheduleState != null) {
            val eventsById = state.events.associateBy { it.id }
            val subArr = JSONArray()
            scheduleState.subEvents.take(35).forEach { sub ->
                subArr.put(
                    JSONObject().apply {
                        put("event", eventsById[sub.parentEventId]?.title ?: sub.parentEventId)
                        put("function", sub.title)
                        put("date", sub.eventDate)
                        put("time", "${sub.startTime}-${sub.endTime}")
                        put("hall", sub.venueHall)
                        if (sub.guestCount != null) put("guests", sub.guestCount)
                        if (isOwner && sub.packageAmount != null && sub.packageAmount > 0.0) {
                            put("packageAmount", sub.packageAmount)
                        }
                    }
                )
            }
            val delayedArr = JSONArray()
            scheduleState.cues.filter { it.status == CueStatus.DELAYED }.take(20).forEach { cue ->
                delayedArr.put(
                    JSONObject().apply {
                        put("event", eventsById[cue.eventId]?.title ?: cue.eventId)
                        put("cue", cue.title)
                        put("time", TimelineTimeUtils.formatRange(cue.startTimeMinutes, cue.durationMinutes))
                        put("team", cue.assignedVendorOrRole)
                        put("status", cue.status)
                    }
                )
            }
            root.put(
                "subEventsAndTimeline",
                JSONObject().apply {
                    put("totalFunctions", scheduleState.subEvents.size)
                    put("totalTimelineCues", scheduleState.cues.size)
                    put("delayedCuesCount", scheduleState.delayedCuesCount())
                    put("functions", subArr)
                    put("delayedCues", delayedArr)
                }
            )
        }

        // 8c. Fuel Consumption Totals (qty only for Supervisor) & Guest Check-In Counts
        if (batch5State != null) {
            val eventsById = state.events.associateBy { it.id }
            val passBreakdown = JSONArray()
            batch5State.guestPasses.groupBy { it.eventId }.forEach { (evId, list) ->
                passBreakdown.put(
                    JSONObject().apply {
                        put("event", eventsById[evId]?.title ?: evId)
                        put("totalPasses", list.size)
                        put("checkedIn", list.count { it.isCheckedIn })
                    }
                )
            }
            root.put(
                "fuelAndCheckInSummary",
                JSONObject().apply {
                    put("totalFuelLogs", batch5State.fuelLogs.size)
                    put("totalNetFuelLiters", Math.round(batch5State.totalFuelConsumedLiters * 100.0) / 100.0)
                    if (isOwner) {
                        put("estimatedFuelCostInr", batch5State.totalEstimatedFuelCost.toLong())
                    }
                    put("totalGuestPasses", batch5State.guestPasses.size)
                    put("totalCheckedIn", batch5State.guestPasses.count { it.isCheckedIn })
                    put("passesByEvent", passBreakdown)
                }
            )
        }

        // 9. Finance & Reports (STRICTLY OWNER ONLY — completely omitted for Supervisor)
        if (isOwner) {
            root.put(
                "financeSummary",
                JSONObject().apply {
                    put("totalReceivable", seasonFinance.totalReceivable)
                    put("totalCollected", seasonFinance.totalCollected)
                    put("totalClientDuesUdhaari", seasonFinance.totalClientDues)
                    put("totalVendorPayables", seasonFinance.totalVendorPayables)
                    put("totalOperatingCost", seasonFinance.totalOperatingCost)
                    put("netProfitLoss", seasonFinance.netProfitLoss)
                    put("pendingPettyCashApprovals", state.pendingApprovalsCount + seasonFinance.pendingPettyCashApprovals)
                    put("totalLedgerEntriesCount", financeState.ledgerEntries.size)
                }
            )
        }

        return "LIVE_EVENTDESK_CONTEXT:\n$root"
    }
}
