package com.example.core.db

import com.example.core.library.MasterLibraryDefaults
import com.example.core.types.AppRole
import com.example.core.types.ChecklistItem
import com.example.core.types.EventStatus
import com.example.core.types.ModuleId
import com.example.core.types.SubEvent
import com.example.core.types.SyncStatus
import org.json.JSONArray
import org.json.JSONObject

object SeedData {
    const val OWNER_BUSINESS_ID = "EDP-4829"
    const val OWNER_WORKSPACE_ID = "WS-OWNER-4829"

    const val EVENT_WEDDING_ID = "evt_wedding_001"
    const val EVENT_CORPORATE_ID = "evt_corp_002"
    const val EVENT_BIRTHDAY_ID = "evt_bday_003"

    fun encodeSubEvents(items: List<SubEvent>): String {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("dateLabel", it.dateLabel)
                put("timeLabel", it.timeLabel)
                put("guestCount", it.guestCount)
            })
        }
        return arr.toString()
    }

    fun decodeSubEvents(json: String): List<SubEvent> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                SubEvent(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    dateLabel = obj.optString("dateLabel"),
                    timeLabel = obj.optString("timeLabel"),
                    guestCount = obj.optInt("guestCount", 0)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeChecklist(items: List<ChecklistItem>): String {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("moduleId", it.moduleId.name)
                put("done", it.done)
            })
        }
        return arr.toString()
    }

    fun decodeChecklist(json: String): List<ChecklistItem> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val module = runCatching { ModuleId.valueOf(obj.optString("moduleId")) }.getOrNull()
                    ?: ModuleId.RITUALS_CHECKLISTS
                ChecklistItem(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    moduleId = module,
                    done = obj.optBoolean("done", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeOverrides(map: Map<String, Boolean>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun decodeOverrides(json: String): Map<String, Boolean> {
        return try {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, Boolean>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optBoolean(key, true)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun sampleEvents(now: Long = System.currentTimeMillis()): List<EventEntity> = listOf(
        EventEntity(
            id = EVENT_WEDDING_ID,
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 120_000L,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            title = "Deshmukh – Iyer Royal Wedding",
            categoryId = "cat_wedding",
            categoryLabel = "Wedding",
            clientName = "Rajesh Deshmukh",
            clientPhone = "+91 98201 44512",
            venue = "Rajwada Heritage Lawns, Pune",
            startDate = "24 Dec 2026",
            endDate = "26 Dec 2026",
            guestCount = 850,
            status = EventStatus.ONGOING.name,
            totalBudget = 1850000L,
            amountCollected = 1365000L,
            vendorPayable = 215000L,
            progressPercent = 0.74f,
            bannerKey = "wedding",
            enabledModulesCsv = listOf(
                ModuleId.CATERING,
                ModuleId.TENT,
                ModuleId.LIGHTING_SOUND,
                ModuleId.DECOR_FLORALS,
                ModuleId.GODOWN_STOCK,
                ModuleId.LODGING_ROOMS,
                ModuleId.TRAVELS_FLEET,
                ModuleId.RITUALS_CHECKLISTS,
                ModuleId.TEAM_SYNC
            ).joinToString(",") { it.name },
            subEventsJson = encodeSubEvents(
                listOf(
                    SubEvent("sub_w1", "Mehendi Brunch", "24 Dec", "11:00 AM", 220),
                    SubEvent("sub_w2", "Sangeet Gala", "24 Dec", "07:30 PM", 520),
                    SubEvent("sub_w3", "Wedding Muhurat", "25 Dec", "10:15 AM", 650),
                    SubEvent("sub_w4", "Grand Reception", "26 Dec", "07:00 PM", 850)
                )
            ),
            checklistJson = encodeChecklist(
                listOf(
                    ChecklistItem("c1", "Confirm 125 kVA DG diesel reserve with vendor", ModuleId.LIGHTING_SOUND, true),
                    ChecklistItem("c2", "Finalize marigold & orchid indent for mandap", ModuleId.DECOR_FLORALS, true),
                    ChecklistItem("c3", "Approve evening chaat live counter menu", ModuleId.CATERING, false),
                    ChecklistItem("c4", "Dispatch 420 brass chafing lids from Godown", ModuleId.GODOWN_STOCK, false),
                    ChecklistItem("c5", "Verify VIP airport pickup driver roster", ModuleId.TRAVELS_FLEET, true)
                )
            ),
            subFeatureOverridesJson = encodeOverrides(
                mapOf(
                    "CATERING::auto_grocery" to true,
                    "CATERING::live_counters" to true,
                    "CATERING::leftover_pantry" to false
                )
            ),
            notes = "Pure vegetarian Jain counter required for both Wedding & Reception dinners."
        ),
        EventEntity(
            id = EVENT_CORPORATE_ID,
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 3600_000L,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            title = "NovaTech Annual Summit 2026",
            categoryId = "cat_corporate",
            categoryLabel = "Corporate Conference",
            clientName = "Meera Nair (VP Ops)",
            clientPhone = "+91 98450 88210",
            venue = "Grand Ballroom, Bengaluru",
            startDate = "08 Jan 2027",
            endDate = "08 Jan 2027",
            guestCount = 420,
            status = EventStatus.UPCOMING.name,
            totalBudget = 480000L,
            amountCollected = 240000L,
            vendorPayable = 65000L,
            progressPercent = 0.42f,
            bannerKey = "corporate",
            enabledModulesCsv = listOf(
                ModuleId.LIGHTING_SOUND,
                ModuleId.PRINTING_BRANDING
            ).joinToString(",") { it.name },
            subEventsJson = encodeSubEvents(
                listOf(
                    SubEvent("sub_c1", "Keynote Plenary", "08 Jan", "09:30 AM", 420),
                    SubEvent("sub_c2", "Awards Night", "08 Jan", "06:30 PM", 380)
                )
            ),
            checklistJson = encodeChecklist(
                listOf(
                    ChecklistItem("cc1", "Lock P2.6 curved LED wall aspect ratio", ModuleId.LIGHTING_SOUND, true),
                    ChecklistItem("cc2", "Send final lanyard & standee PDF to press", ModuleId.PRINTING_BRANDING, false),
                    ChecklistItem("cc3", "Sound-check 6 lapel & 4 handheld mics", ModuleId.LIGHTING_SOUND, false)
                )
            ),
            subFeatureOverridesJson = encodeOverrides(emptyMap()),
            notes = "Minimal scope: Printing & Branding + Lighting & Sound only."
        ),
        EventEntity(
            id = EVENT_BIRTHDAY_ID,
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 86_400_000L,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            title = "Aarav's 1st Birthday Banquet",
            categoryId = "cat_birthday",
            categoryLabel = "Birthday",
            clientName = "Priya & Anirban Sen",
            clientPhone = "+91 98300 71940",
            venue = "Lakeview Terrace Lawn, Kolkata",
            startDate = "15 Dec 2026",
            endDate = "15 Dec 2026",
            guestCount = 140,
            status = EventStatus.COMPLETED.name,
            totalBudget = 165000L,
            amountCollected = 145000L,
            vendorPayable = 12000L,
            progressPercent = 1.0f,
            bannerKey = "birthday",
            enabledModulesCsv = listOf(ModuleId.CATERING).joinToString(",") { it.name },
            subEventsJson = encodeSubEvents(
                listOf(
                    SubEvent("sub_b1", "Cake Cutting & Dinner", "15 Dec", "06:30 PM", 140)
                )
            ),
            checklistJson = encodeChecklist(
                listOf(
                    ChecklistItem("cb1", "Confirm live pasta & dessert island setup", ModuleId.CATERING, true),
                    ChecklistItem("cb2", "Collect signed plate count slip from host", ModuleId.CATERING, true)
                )
            ),
            subFeatureOverridesJson = encodeOverrides(emptyMap()),
            notes = "Catering-only scope. Final balance invoice ₹20,000 awaiting UPI transfer."
        )
    )

    fun sampleBusinessModules(now: Long = System.currentTimeMillis()): List<BusinessModuleEntity> =
        ModuleId.entries.map { moduleId ->
            BusinessModuleEntity(
                id = "mod_${moduleId.name.lowercase()}",
                workspaceId = OWNER_WORKSPACE_ID,
                ownerBusinessId = OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = OWNER_BUSINESS_ID,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                moduleId = moduleId.name,
                isEnabled = true
            )
        }

    fun sampleTeamMembers(now: Long = System.currentTimeMillis()): List<TeamMemberEntity> = listOf(
        TeamMemberEntity(
            id = "tm_kitchen_1",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Ramesh Halwai",
            role = AppRole.KITCHEN_SUPERVISOR.name,
            accessCode = "EDP-4829-STF01",
            phone = "+91 98111 22014",
            isTemporary = false,
            assignedEventId = EVENT_WEDDING_ID,
            expiresInLabel = "Permanent",
            isActive = true
        ),
        TeamMemberEntity(
            id = "tm_decor_2",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Kavita Verma",
            role = AppRole.DECOR_STOCK_SUPERVISOR.name,
            accessCode = "EDP-4829-STF02",
            phone = "+91 98222 54190",
            isTemporary = false,
            assignedEventId = EVENT_WEDDING_ID,
            expiresInLabel = "Permanent",
            isActive = true
        ),
        TeamMemberEntity(
            id = "tm_logistics_tmp",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            name = "Arjun Transport Lead",
            role = AppRole.LOGISTICS_SUPERVISOR.name,
            accessCode = "EV-9041",
            phone = "+91 99004 33219",
            isTemporary = true,
            assignedEventId = EVENT_WEDDING_ID,
            expiresInLabel = "Expires in 38h",
            isActive = true
        )
    )

    fun samplePettyCash(now: Long = System.currentTimeMillis()): List<PettyCashEntity> = listOf(
        PettyCashEntity(
            id = "pc_1",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 7_200_000L,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = EVENT_WEDDING_ID,
            supervisorRole = AppRole.KITCHEN_SUPERVISOR.name,
            title = "Opening Advance — Halwai Team",
            amount = 25000L,
            isCredit = true,
            receiptAttached = false,
            approved = true,
            createdAtLabel = "Today, 07:30 AM"
        ),
        PettyCashEntity(
            id = "pc_2",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 5_400_000L,
            updatedBy = "EDP-4829-STF01",
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            eventId = EVENT_WEDDING_ID,
            supervisorRole = AppRole.KITCHEN_SUPERVISOR.name,
            title = "Fresh Coriander, Lemons & Ice Blocks",
            amount = 4650L,
            isCredit = false,
            receiptAttached = true,
            approved = false,
            createdAtLabel = "Today, 09:15 AM"
        ),
        PettyCashEntity(
            id = "pc_3",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 3_600_000L,
            updatedBy = "EDP-4829-STF01",
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            eventId = EVENT_WEDDING_ID,
            supervisorRole = AppRole.KITCHEN_SUPERVISOR.name,
            title = "3 Commercial LPG Refill Cylinders",
            amount = 5400L,
            isCredit = false,
            receiptAttached = true,
            approved = false,
            createdAtLabel = "Today, 11:05 AM"
        ),
        PettyCashEntity(
            id = "pc_4",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 9_000_000L,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = EVENT_WEDDING_ID,
            supervisorRole = AppRole.DECOR_STOCK_SUPERVISOR.name,
            title = "Decor & Floral Advance",
            amount = 18000L,
            isCredit = true,
            receiptAttached = false,
            approved = true,
            createdAtLabel = "Today, 06:45 AM"
        ),
        PettyCashEntity(
            id = "pc_5",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 2_200_000L,
            updatedBy = "EDP-4829-STF02",
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            eventId = EVENT_WEDDING_ID,
            supervisorRole = AppRole.DECOR_STOCK_SUPERVISOR.name,
            title = "Brass Wire, Zip Ties & Oasis Foam",
            amount = 2900L,
            isCredit = false,
            receiptAttached = true,
            approved = false,
            createdAtLabel = "Today, 12:20 PM"
        ),
        PettyCashEntity(
            id = "pc_6",
            workspaceId = OWNER_WORKSPACE_ID,
            ownerBusinessId = OWNER_BUSINESS_ID,
            updatedAt = now - 4_000_000L,
            updatedBy = OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = EVENT_WEDDING_ID,
            supervisorRole = AppRole.LOGISTICS_SUPERVISOR.name,
            title = "Fleet Fuel & Toll Float",
            amount = 12000L,
            isCredit = true,
            receiptAttached = false,
            approved = true,
            createdAtLabel = "Today, 08:00 AM"
        )
    )

    fun sampleMasterLibrary(now: Long = System.currentTimeMillis()): List<MasterLibraryEntity> =
        MasterLibraryDefaults.allDefaultLibraryItems().map { item ->
            MasterLibraryEntity(
                id = item.id,
                workspaceId = OWNER_WORKSPACE_ID,
                ownerBusinessId = OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = OWNER_BUSINESS_ID,
                syncStatus = item.syncStatus.name,
                isDeleted = false,
                type = item.type,
                name = item.name,
                subtitle = item.subtitle,
                modulesCsv = item.modulesCsv,
                isDefault = item.isDefault
            )
        }
}
