package com.example.core.ai

import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.crm.LeadEntity
import com.example.core.database.ops.ClientProfileEntity
import com.example.core.database.ops.MaintenanceRecordEntity
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.VendorEntity
import com.example.core.db.SeedData
import com.example.core.types.ModuleId
import com.example.core.types.SyncStatus
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.catering.ui.CateringViewModel
import com.example.feature.finance.domain.LedgerCategory
import com.example.feature.finance.ui.FinanceViewModel
import com.example.feature.leads.LeadsViewModel
import com.example.feature.maintenance.OpsDataState
import com.example.feature.maintenance.OpsViewModel
import com.example.feature.stock.ui.StockDataState
import com.example.feature.stock.ui.StockViewModel
import com.example.features.workspace.EventDeskUiState
import com.example.features.workspace.EventDeskViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Safely parses structured JSON replies (or pasted offline JSON commands) without crashing on malformed output,
 * enforces Owner-only RBAC on financial write actions, and executes confirmed actions against Room repositories.
 */
object AiActionExecutor {

    fun parseResponse(rawText: String, isOwner: Boolean): AiParsedResponse {
        val cleaned = stripCodeFences(rawText).trim()
        val jsonCandidate = extractJsonObject(cleaned)
        if (jsonCandidate == null) {
            return AiParsedResponse(
                reply = rawText.trim(),
                actions = emptyList(),
                wasMalformedJson = true
            )
        }

        return try {
            val root = JSONObject(jsonCandidate)
            val reply = root.optString("reply").trim()
                .ifBlank { root.optString("message").trim() }
                .ifBlank { cleaned }

            val actionsArray = when {
                root.has("actions") && root.opt("actions") is JSONArray -> root.optJSONArray("actions")
                root.has("action") && root.opt("action") is JSONObject -> JSONArray().put(root.optJSONObject("action"))
                root.has("type") && root.has("data") -> JSONArray().put(root)
                else -> null
            }

            val parsedActions = mutableListOf<AiProposedAction>()
            if (actionsArray != null) {
                for (i in 0 until actionsArray.length()) {
                    val obj = actionsArray.optJSONObject(i) ?: continue
                    val rawType = obj.optString("type").trim().uppercase(Locale.US)
                    val actionType = AiActionType.entries.firstOrNull { it.name == rawType } ?: continue

                    // Strictly block Owner-only actions for Supervisor Sub-IDs
                    if (actionType.ownerOnly && !isOwner) continue

                    val dataObj = obj.optJSONObject("data") ?: JSONObject()
                    val dataMap = linkedMapOf<String, String>()
                    val keys = dataObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        dataMap[k] = dataObj.opt(k)?.toString().orEmpty()
                    }

                    val title = obj.optString("title").trim().ifBlank { actionType.label }
                    val summary = obj.optString("summary").trim().ifBlank {
                        dataMap.entries.take(4).joinToString(" • ") { "${it.key}: ${it.value}" }
                    }

                    parsedActions.add(
                        AiProposedAction(
                            id = "act_${UUID.randomUUID().toString().take(8)}",
                            type = actionType,
                            title = title,
                            summary = summary,
                            data = dataMap
                        )
                    )
                }
            }

            AiParsedResponse(
                reply = reply,
                actions = parsedActions,
                wasMalformedJson = false
            )
        } catch (_: Exception) {
            AiParsedResponse(
                reply = rawText.trim(),
                actions = emptyList(),
                wasMalformedJson = true
            )
        }
    }

    fun executeAction(
        action: AiProposedAction,
        state: EventDeskUiState,
        stockState: StockDataState,
        cateringState: CateringDataState,
        opsState: OpsDataState,
        eventViewModel: EventDeskViewModel,
        stockViewModel: StockViewModel,
        cateringViewModel: CateringViewModel,
        opsViewModel: OpsViewModel,
        financeViewModel: FinanceViewModel,
        leadsViewModel: LeadsViewModel? = null,
        onComplete: (success: Boolean, message: String) -> Unit
    ) {
        val actor = state.activeWorkspaceCode
        val isOwner = state.isOwner
        val d = action.data

        if (action.type.ownerOnly && !isOwner) {
            onComplete(false, "Owner access required for ${action.type.label}.")
            return
        }

        try {
            when (action.type) {
                AiActionType.CREATE_EVENT -> {
                    val title = d["title"].orEmpty().trim()
                    if (title.isBlank()) {
                        onComplete(false, "Event title is required.")
                        return
                    }
                    val today = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
                    val startDate = d["startDate"].orEmpty().ifBlank { today }
                    val endDate = d["endDate"].orEmpty().ifBlank { startDate }
                    val categoryLabel = d["categoryLabel"].orEmpty().ifBlank { "Wedding" }
                    val categoryId = state.masterLibrary.firstOrNull {
                        it.type == "CATEGORY" && it.name.equals(categoryLabel, ignoreCase = true)
                    }?.id ?: "cat_custom"
                    val guests = parseIntSafe(d["guestCount"], 200)
                    val budget = parseLongSafe(d["totalBudget"], 0L)
                    eventViewModel.saveOrCreateEvent(
                        editingId = null,
                        title = title,
                        categoryId = categoryId,
                        categoryLabel = categoryLabel,
                        clientName = d["clientName"].orEmpty().ifBlank { "Client" },
                        clientPhone = d["clientPhone"].orEmpty(),
                        venue = d["venue"].orEmpty().ifBlank { "Main Venue" },
                        startDate = startDate,
                        endDate = endDate,
                        guestCount = guests,
                        totalBudget = if (isOwner) budget else 0L,
                        enabledModules = state.enabledGlobalModules.toList().ifEmpty { ModuleId.entries },
                        subEvents = emptyList()
                    )
                    onComplete(true, "Created event: $title")
                }

                AiActionType.UPDATE_EVENT -> {
                    val target = findEvent(state, d["eventId"], d["matchTitle"] ?: d["title"])
                    if (target == null) {
                        onComplete(false, "Matching event not found.")
                        return
                    }
                    eventViewModel.saveOrCreateEvent(
                        editingId = target.id,
                        title = d["title"].orEmpty().ifBlank { target.title },
                        categoryId = target.categoryId,
                        categoryLabel = d["categoryLabel"].orEmpty().ifBlank { target.categoryLabel },
                        clientName = d["clientName"].orEmpty().ifBlank { target.clientName },
                        clientPhone = d["clientPhone"].orEmpty().ifBlank { target.clientPhone },
                        venue = d["venue"].orEmpty().ifBlank { target.venue },
                        startDate = d["startDate"].orEmpty().ifBlank { target.startDate },
                        endDate = d["endDate"].orEmpty().ifBlank { target.endDate },
                        guestCount = if (d["guestCount"].isNullOrBlank()) target.guestCount else parseIntSafe(d["guestCount"], target.guestCount),
                        totalBudget = if (!isOwner || d["totalBudget"].isNullOrBlank()) target.totalBudget else parseLongSafe(d["totalBudget"], target.totalBudget),
                        enabledModules = target.enabledModules,
                        subEvents = target.subEvents
                    )
                    onComplete(true, "Updated event: ${target.title}")
                }

                AiActionType.ADD_STOCK_ITEM -> {
                    val name = d["itemName"].orEmpty().trim()
                    if (name.isBlank()) {
                        onComplete(false, "Item name is required.")
                        return
                    }
                    val unitRaw = d["unit"].orEmpty().trim().lowercase(Locale.US).ifBlank { "pcs" }
                    val item = InventoryMasterEntity(
                        id = "",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        itemName = name,
                        category = d["category"].orEmpty().ifBlank { "CUSTOM" }.uppercase(Locale.US),
                        ownershipMode = d["ownershipMode"].orEmpty().ifBlank { "OWN_ONLY" }.uppercase(Locale.US),
                        totalOwnQty = parseIntSafe(d["totalOwnQty"], 0).coerceAtLeast(0),
                        underRepairQty = 0,
                        writtenOffQty = 0,
                        defaultRentalRate = parseLongSafe(d["defaultRentalRate"], 0L),
                        vendorPenaltyRate = 0L,
                        clientRecoveryRate = 0L,
                        unit = unitRaw,
                        notes = d["notes"].orEmpty(),
                        stockType = d["stockType"].orEmpty().ifBlank { "RETURNABLE_ASSET" }.uppercase(Locale.US),
                        purchaseCostPrice = parseDoubleSafe(d["purchaseCostPrice"], 0.0),
                        lowStockThreshold = parseIntSafe(d["lowStockThreshold"], 0).coerceAtLeast(0)
                    )
                    stockViewModel.saveInventoryItem(item, actor) {
                        onComplete(true, "Added $name (${item.totalOwnQty} ${item.unit})")
                    }
                }

                AiActionType.STOCK_IN -> {
                    val target = findStockItem(stockState, d["itemId"], d["itemName"])
                    val qty = parseIntSafe(d["addedQty"] ?: d["qty"], 0)
                    if (target == null) {
                        onComplete(false, "Stock item not found. Try adding it first.")
                        return
                    }
                    if (qty <= 0) {
                        onComplete(false, "Added quantity must be greater than 0.")
                        return
                    }
                    stockViewModel.recordStockInPurchase(
                        inventoryItemId = target.id,
                        addedQty = qty,
                        unitPrice = parseDoubleSafe(d["unitPrice"], target.purchaseCostPrice),
                        supplierName = d["supplierName"].orEmpty().ifBlank { "Local Supplier" },
                        note = d["note"].orEmpty().ifBlank { "Stocked in via AI Assistant" },
                        actor = actor
                    ) {
                        onComplete(true, "Added +$qty ${target.unit} to ${target.itemName}")
                    }
                }

                AiActionType.UPDATE_STOCK_QTY -> {
                    val target = findStockItem(stockState, d["itemId"], d["itemName"])
                    if (target == null) {
                        onComplete(false, "Stock item not found.")
                        return
                    }
                    val nextQty = parseIntSafe(d["totalOwnQty"] ?: d["qty"], target.totalOwnQty).coerceAtLeast(0)
                    val nextNote = d["note"].orEmpty().ifBlank { target.notes }
                    stockViewModel.saveInventoryItem(target.copy(totalOwnQty = nextQty, notes = nextNote), actor) {
                        onComplete(true, "Updated ${target.itemName} to $nextQty ${target.unit}")
                    }
                }

                AiActionType.LOG_REPAIR_OR_LOST -> {
                    val target = findStockItem(stockState, d["itemId"], d["itemName"])
                    val qty = parseIntSafe(d["qty"], 1).coerceAtLeast(1)
                    if (target == null) {
                        onComplete(false, "Stock item not found.")
                        return
                    }
                    val isLost = d["kind"].orEmpty().equals("LOST", ignoreCase = true)
                    val updated = if (isLost) {
                        target.copy(writtenOffQty = (target.writtenOffQty + qty).coerceAtMost(target.totalOwnQty))
                    } else {
                        target.copy(underRepairQty = (target.underRepairQty + qty).coerceAtMost(target.totalOwnQty))
                    }
                    stockViewModel.saveInventoryItem(updated, actor) {
                        onComplete(true, "Logged $qty ${target.unit} ${if (isLost) "lost" else "under repair"} for ${target.itemName}")
                    }
                }

                AiActionType.GENERATE_EVENT_MENU -> {
                    val ev = findEvent(state, d["eventId"], d["eventTitle"]) ?: state.events.firstOrNull()
                    if (ev == null) {
                        onComplete(false, "No event found to attach the menu.")
                        return
                    }
                    val guests = parseIntSafe(d["guestCount"], ev.guestCount).coerceAtLeast(10)
                    val region = d["regionTag"].orEmpty().ifBlank { "BENGALI" }.uppercase(Locale.US)
                    val sessionTitle = d["sessionTitle"].orEmpty().ifBlank { "AI Menu • $region" }
                    val dietPref = d["dietPreference"].orEmpty().ifBlank { "ALL" }.uppercase(Locale.US)
                    val nonVegPct = if (dietPref == "VEG_ONLY") 0 else if (dietPref == "NON_VEG_ONLY") 100 else 70
                    val vegPct = 100 - nonVegPct
                    cateringViewModel.createNewSession(
                        eventId = ev.id,
                        subEventId = null,
                        name = sessionTitle,
                        cateringMode = "FULL_OUTSOURCE",
                        serviceStyle = "BUFFET",
                        confirmedGuests = guests,
                        bufferType = "PERCENT",
                        bufferValue = 10,
                        nonVegPercent = nonVegPct,
                        vegPercent = vegPct,
                        sitDownBatchCapacity = 0,
                        vipSitDownGuests = 0,
                        clientPlateRate = 0L,
                        vendorPlateRate = 0L,
                        laborContractRate = 0L,
                        actor = actor
                    ) { savedId ->
                        val requestedNames = d["recipeNames"].orEmpty()
                            .split(',')
                            .map { it.trim().lowercase(Locale.US) }
                            .filter { it.isNotBlank() }
                        val matches = cateringState.recipes.filter { r ->
                            val rn = r.name.lowercase(Locale.US)
                            requestedNames.any { q -> rn.contains(q) || q.contains(rn) }
                        }.ifEmpty {
                            cateringState.recipes.filter { it.regionTag.equals(region, ignoreCase = true) }.take(5)
                        }
                        matches.forEach { recipe ->
                            cateringViewModel.addDishToSession(savedId, recipe.id, null, actor)
                        }
                        onComplete(true, "Saved menu '$sessionTitle' (${matches.size} dishes) for ${ev.title}")
                    }
                }

                AiActionType.GENERATE_GROCERY_LIST -> {
                    onComplete(true, "Grocery list is ready to copy or share from this card.")
                }

                AiActionType.CREATE_CLIENT -> {
                    val name = d["clientName"].orEmpty().trim()
                    if (name.isBlank()) {
                        onComplete(false, "Client name is required.")
                        return
                    }
                    val profile = ClientProfileEntity(
                        id = "",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        clientName = name,
                        phone = d["phone"].orEmpty().trim(),
                        alternatePhone = d["alternatePhone"].orEmpty().trim(),
                        address = d["address"].orEmpty().trim(),
                        preferencesNote = d["preferencesNote"].orEmpty().trim(),
                        tags = d["tags"].orEmpty().ifBlank { "FAMILY" }.uppercase(Locale.US)
                    )
                    opsViewModel.saveClientProfile(profile, actor) {
                        onComplete(true, "Saved client profile: $name")
                    }
                }

                AiActionType.CREATE_VENDOR -> {
                    val name = d["vendorName"].orEmpty().trim()
                    if (name.isBlank()) {
                        onComplete(false, "Vendor name is required.")
                        return
                    }
                    val vendor = VendorEntity(
                        id = "",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        vendorName = name,
                        phone = d["phone"].orEmpty().trim(),
                        category = d["category"].orEmpty().ifBlank { "General Rental" },
                        address = d["address"].orEmpty().trim(),
                        notes = d["notes"].orEmpty().trim(),
                        defaultCreditDays = parseIntSafe(d["defaultCreditDays"], 7).coerceAtLeast(0)
                    )
                    stockViewModel.saveVendor(vendor, actor) {
                        onComplete(true, "Saved vendor: $name")
                    }
                }

                AiActionType.DRAFT_WHATSAPP_MESSAGE -> {
                    onComplete(true, "Draft ready to copy or share on WhatsApp.")
                }

                AiActionType.CREATE_MAINTENANCE_LOG -> {
                    val itemName = d["itemName"].orEmpty().trim()
                    if (itemName.isBlank()) {
                        onComplete(false, "Item or vehicle name is required.")
                        return
                    }
                    val linkedStock = findStockItem(stockState, d["inventoryItemId"], itemName)
                    val record = MaintenanceRecordEntity(
                        id = "",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        inventoryItemId = linkedStock?.id,
                        itemName = itemName,
                        category = d["category"].orEmpty().ifBlank { "OTHER" }.uppercase(Locale.US),
                        quantity = parseIntSafe(d["quantity"], 1).coerceAtLeast(1),
                        issueDescription = d["issueDescription"].orEmpty().ifBlank { "Service / Repair required" },
                        serviceType = d["serviceType"].orEmpty().ifBlank { "REPAIR" }.uppercase(Locale.US),
                        workshopOrTechName = d["workshopOrTechName"].orEmpty(),
                        workshopPhone = d["workshopPhone"].orEmpty(),
                        sentDate = System.currentTimeMillis(),
                        expectedReturnDate = null,
                        completedDate = null,
                        estimatedCost = parseDoubleSafe(d["estimatedCost"], 0.0),
                        status = "IN_SERVICE",
                        notes = buildString {
                            append(d["notes"].orEmpty())
                            val rem = d["reminderDate"].orEmpty()
                            if (rem.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("Reminder: $rem")
                            }
                        }
                    )
                    opsViewModel.saveMaintenanceRecord(record, isOwner, actor) {
                        onComplete(true, "Logged maintenance ticket for $itemName")
                    }
                }

                AiActionType.ADD_EXPENSE -> {
                    val amount = parseLongSafe(d["amount"], 0L)
                    if (amount <= 0L) {
                        onComplete(false, "Expense amount must be greater than 0.")
                        return
                    }
                    val evId = d["eventId"].orEmpty().ifBlank { state.events.firstOrNull()?.id ?: "GLOBAL_OVERHEAD" }
                    val category = d["category"].orEmpty().ifBlank { LedgerCategory.PETTY_CASH_SPEND.name }.uppercase(Locale.US)
                    financeViewModel.appendLedgerEntry(
                        eventId = evId,
                        partyType = "MISC",
                        partyId = "ai_${UUID.randomUUID().toString().take(6)}",
                        partyName = d["partyName"].orEmpty().ifBlank { "General Expense" },
                        direction = "EXPENSE",
                        category = category,
                        amount = amount,
                        paymentMode = d["paymentMode"].orEmpty().ifBlank { "CASH" }.uppercase(Locale.US),
                        referenceNote = d["referenceNote"].orEmpty().ifBlank { "Logged via AI Assistant" },
                        billPhotoUri = null,
                        isOwner = isOwner,
                        loggedByRole = state.activeRole.name,
                        loggedByName = state.activeRole.title,
                        actor = actor
                    ) { msg -> onComplete(true, msg) }
                }

                AiActionType.RECORD_PAYMENT -> {
                    val amount = parseLongSafe(d["amount"], 0L)
                    if (amount <= 0L) {
                        onComplete(false, "Payment amount must be greater than 0.")
                        return
                    }
                    val ev = findEvent(state, d["eventId"], d["eventTitle"]) ?: state.events.firstOrNull()
                    if (ev == null) {
                        onComplete(false, "Target event not found for payment.")
                        return
                    }
                    financeViewModel.appendLedgerEntry(
                        eventId = ev.id,
                        partyType = "CLIENT",
                        partyId = ev.id,
                        partyName = d["partyName"].orEmpty().ifBlank { ev.clientName },
                        direction = "INCOME",
                        category = LedgerCategory.CLIENT_PAYMENT.name,
                        amount = amount,
                        paymentMode = d["paymentMode"].orEmpty().ifBlank { "UPI" }.uppercase(Locale.US),
                        referenceNote = d["referenceNote"].orEmpty().ifBlank { "Payment logged via AI Assistant" },
                        billPhotoUri = null,
                        isOwner = isOwner,
                        loggedByRole = state.activeRole.name,
                        loggedByName = state.activeRole.title,
                        actor = actor
                    ) { msg -> onComplete(true, msg) }
                }

                AiActionType.DELETE_RECORD -> {
                    val type = d["targetType"].orEmpty().uppercase(Locale.US)
                    val targetId = d["targetId"].orEmpty()
                    val targetName = d["targetName"].orEmpty()
                    when (type) {
                        "STOCK_ITEM" -> {
                            val item = findStockItem(stockState, targetId, targetName)
                            if (item == null) {
                                onComplete(false, "Stock item not found.")
                            } else {
                                stockViewModel.deleteInventoryItem(item.id, actor) {
                                    onComplete(true, "Deleted stock item: ${item.itemName}")
                                }
                            }
                        }
                        "VENDOR" -> {
                            val v = stockState.vendors.firstOrNull {
                                it.id == targetId || (targetName.isNotBlank() && it.vendorName.equals(targetName, true))
                            }
                            if (v == null) {
                                onComplete(false, "Vendor not found.")
                            } else {
                                stockViewModel.deleteVendor(v.id, actor) {
                                    onComplete(true, "Deleted vendor: ${v.vendorName}")
                                }
                            }
                        }
                        "CLIENT" -> {
                            val c = opsState.clientProfiles.firstOrNull {
                                it.id == targetId || (targetName.isNotBlank() && it.clientName.equals(targetName, true))
                            }
                            if (c == null) {
                                onComplete(false, "Client not found.")
                            } else {
                                opsViewModel.deleteClientProfile(c.id, actor) {
                                    onComplete(true, "Deleted client: ${c.clientName}")
                                }
                            }
                        }
                        "MAINTENANCE" -> {
                            val m = opsState.maintenanceRecords.firstOrNull {
                                it.id == targetId || (targetName.isNotBlank() && it.itemName.equals(targetName, true))
                            }
                            if (m == null) {
                                onComplete(false, "Maintenance record not found.")
                            } else {
                                opsViewModel.deleteMaintenanceRecord(m.id, actor) {
                                    onComplete(true, "Deleted maintenance ticket: ${m.itemName}")
                                }
                            }
                        }
                        else -> onComplete(false, "Unsupported delete target '$type'. Please remove events directly from the Events screen.")
                    }
                }
                AiActionType.CREATE_LEAD -> {
                    val clientName = d["clientName"].orEmpty().trim()
                    if (clientName.isBlank()) {
                        onComplete(false, "Client name is required to create a lead.")
                        return
                    }
                    if (leadsViewModel == null) {
                        onComplete(false, "Leads module unavailable right now.")
                        return
                    }
                    val lead = LeadEntity(
                        id = "",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        clientName = clientName,
                        phone = d["phone"].orEmpty().trim(),
                        eventType = d["eventType"].orEmpty().ifBlank { "Wedding" },
                        preferredDate = d["preferredDate"]?.takeIf { it.isNotBlank() },
                        guestCount = d["guestCount"]?.filter(Char::isDigit)?.toIntOrNull()?.takeIf { it > 0 },
                        venue = d["venue"].orEmpty().trim(),
                        estimatedBudget = if (isOwner) d["estimatedBudget"]?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0.0 } else null,
                        stage = "New Inquiry",
                        followUpDate = d["followUpDate"]?.takeIf { it.isNotBlank() },
                        source = d["source"].orEmpty().ifBlank { "WhatsApp" },
                        notes = d["notes"].orEmpty().trim()
                    )
                    leadsViewModel.saveLead(lead, actor) {
                        onComplete(true, "Created lead inquiry for $clientName.")
                    }
                }
            }
        } catch (e: Exception) {
            onComplete(false, e.message ?: "Failed to execute action.")
        }
    }

    private fun stripCodeFences(input: String): String {
        var s = input.trim()
        if (s.startsWith("```json", ignoreCase = true)) {
            s = s.removePrefix("```json").removePrefix("```JSON")
        } else if (s.startsWith("```")) {
            s = s.removePrefix("```")
        }
        if (s.endsWith("```")) {
            s = s.removeSuffix("```")
        }
        return s.trim()
    }

    private fun extractJsonObject(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start in 0 until end) text.substring(start, end + 1) else null
    }

    private fun findEvent(state: EventDeskUiState, id: String?, title: String?) =
        state.events.firstOrNull { !id.isNullOrBlank() && it.id == id }
            ?: state.events.firstOrNull { !title.isNullOrBlank() && it.title.contains(title, ignoreCase = true) }

    private fun findStockItem(stockState: StockDataState, id: String?, name: String?) =
        stockState.inventory.firstOrNull { !id.isNullOrBlank() && it.id == id }
            ?: stockState.inventory.firstOrNull { !name.isNullOrBlank() && it.itemName.contains(name, ignoreCase = true) }

    private fun parseIntSafe(raw: String?, fallback: Int): Int =
        raw?.filter { it.isDigit() || it == '-' }?.toIntOrNull() ?: fallback

    private fun parseLongSafe(raw: String?, fallback: Long): Long =
        raw?.filter { it.isDigit() || it == '-' }?.toLongOrNull() ?: fallback

    private fun parseDoubleSafe(raw: String?, fallback: Double): Double =
        raw?.replace(",", "")?.filter { it.isDigit() || it == '.' || it == '-' }?.toDoubleOrNull() ?: fallback
}
