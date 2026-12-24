package com.example.core.library

import com.example.core.types.EventPreset
import com.example.core.types.MasterLibraryItem
import com.example.core.types.ModuleId
import com.example.core.types.SubFeatureDefinition
import com.example.core.types.SyncStatus

object MasterLibraryDefaults {

    val defaultCategories: List<MasterLibraryItem> = listOf(
        MasterLibraryItem(
            id = "cat_wedding",
            type = "CATEGORY",
            name = "Wedding",
            subtitle = "Multi-day royal weddings, haldi, sangeet & reception",
            modulesCsv = "CATERING,TENT,LIGHTING_SOUND,DECOR_FLORALS,GODOWN_STOCK,LODGING_ROOMS,TRAVELS_FLEET,PRINTING_BRANDING,RITUALS_CHECKLISTS,TEAM_SYNC",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        ),
        MasterLibraryItem(
            id = "cat_birthday",
            type = "CATEGORY",
            name = "Birthday",
            subtitle = "Kids theme parties, milestone dinners & lawn banquets",
            modulesCsv = "CATERING,DECOR_FLORALS,LIGHTING_SOUND,PRINTING_BRANDING",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        ),
        MasterLibraryItem(
            id = "cat_annaprashan",
            type = "CATEGORY",
            name = "Annaprashan / Naming",
            subtitle = "Traditional family blessings, puja samagri & bhog feast",
            modulesCsv = "CATERING,DECOR_FLORALS,RITUALS_CHECKLISTS,TENT",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        ),
        MasterLibraryItem(
            id = "cat_corporate",
            type = "CATEGORY",
            name = "Corporate Conference",
            subtitle = "Summits, annual galas, dealer meets & product launches",
            modulesCsv = "LIGHTING_SOUND,PRINTING_BRANDING,CATERING,LODGING_ROOMS,TRAVELS_FLEET",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        ),
        MasterLibraryItem(
            id = "cat_rally",
            type = "CATEGORY",
            name = "Public Rally / Fair",
            subtitle = "Large-scale pandals, barricading, DG sound & crowd logistics",
            modulesCsv = "TENT,LIGHTING_SOUND,GODOWN_STOCK,TRAVELS_FLEET,PRINTING_BRANDING",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        ),
        MasterLibraryItem(
            id = "cat_cultural",
            type = "CATEGORY",
            name = "Cultural Fest",
            subtitle = "Pujo pandals, sangeet concerts, stage rigging & hospitality",
            modulesCsv = "TENT,LIGHTING_SOUND,DECOR_FLORALS,RITUALS_CHECKLISTS,CATERING",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        ),
        MasterLibraryItem(
            id = "cat_custom",
            type = "CATEGORY",
            name = "Custom",
            subtitle = "Build a tailored event scope from scratch",
            modulesCsv = "CATERING,DECOR_FLORALS",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        )
    )

    val defaultPresets: List<EventPreset> = listOf(
        EventPreset(
            id = "preset_turnkey",
            name = "Turnkey Full Event",
            modules = ModuleId.entries.toList()
        ),
        EventPreset(
            id = "preset_catering",
            name = "Catering Only",
            modules = listOf(ModuleId.CATERING)
        ),
        EventPreset(
            id = "preset_tent_light",
            name = "Tent & Lighting",
            modules = listOf(ModuleId.TENT, ModuleId.LIGHTING_SOUND, ModuleId.GODOWN_STOCK)
        ),
        EventPreset(
            id = "preset_corporate",
            name = "Corporate Setup",
            modules = listOf(ModuleId.LIGHTING_SOUND, ModuleId.PRINTING_BRANDING, ModuleId.CATERING, ModuleId.TRAVELS_FLEET)
        ),
        EventPreset(
            id = "preset_custom",
            name = "Custom",
            modules = listOf(ModuleId.CATERING, ModuleId.DECOR_FLORALS)
        )
    )

    val defaultLibraryPresets: List<MasterLibraryItem> = defaultPresets.map { preset ->
        MasterLibraryItem(
            id = preset.id,
            type = "PRESET",
            name = preset.name,
            subtitle = "${preset.modules.size} modules bundled",
            modulesCsv = preset.modules.joinToString(",") { it.name },
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        )
    }

    val defaultChecklistTemplates: List<MasterLibraryItem> = listOf(
        MasterLibraryItem(
            id = "chk_tmpl_wedding",
            type = "CHECKLIST",
            name = "Wedding Dispatch SOP",
            subtitle = "Mandap measurements, halwai advance, brassware count & generator test",
            modulesCsv = "TENT,CATERING,LIGHTING_SOUND,RITUALS_CHECKLISTS",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        ),
        MasterLibraryItem(
            id = "chk_tmpl_corp",
            type = "CHECKLIST",
            name = "Corporate AV Check",
            subtitle = "Stage LED pitch check, cordless mic batteries, print standee placement",
            modulesCsv = "LIGHTING_SOUND,PRINTING_BRANDING",
            isDefault = true,
            updatedAt = 1735000000000L,
            syncStatus = SyncStatus.SYNCED
        )
    )

    fun allDefaultLibraryItems(): List<MasterLibraryItem> =
        defaultCategories + defaultLibraryPresets + defaultChecklistTemplates

    fun subFeaturesFor(moduleId: ModuleId): List<SubFeatureDefinition> = when (moduleId) {
        ModuleId.CATERING -> listOf(
            SubFeatureDefinition("auto_grocery", "Auto Grocery Calculator", "Scale raw materials automatically by guest count"),
            SubFeatureDefinition("live_counters", "Live Counters", "Track chaat, pasta, mocktail & tandoor stalls"),
            SubFeatureDefinition("staff_attendance", "Staff Attendance", "Mark stewards, chefs & kitchen helpers"),
            SubFeatureDefinition("leftover_pantry", "Leftover Pantry Tracker", "Log unused sealed packs & oil tins"),
            SubFeatureDefinition("crockery_link", "Crockery Link", "Auto-link plate counts to godown dispatch")
        )
        ModuleId.TENT -> listOf(
            SubFeatureDefinition("site_dimensions", "Site Dimensions", "Capture lawn sq.ft. & truss height notes"),
            SubFeatureDefinition("waterproof_layer", "Waterproof German Hangar", "Track tarpaulin & rain contingency"),
            SubFeatureDefinition("carpet_flooring", "Carpet & Stage Flooring", "Track red/ivory carpet rolls & plywood")
        )
        ModuleId.LIGHTING_SOUND -> listOf(
            SubFeatureDefinition("dg_backup", "DG Generator Load", "Monitor kVA fuel burn & changeover switch"),
            SubFeatureDefinition("dj_rider", "Artist / DJ Rider", "Check console, wireless mics & monitor specs"),
            SubFeatureDefinition("ambient_lighting", "Ambient Facade Lights", "Par cans, warm stringers & truss beams")
        )
        ModuleId.DECOR_FLORALS -> listOf(
            SubFeatureDefinition("flower_sheet", "Morning Flower Indent", "Fresh marigold, rose, orchid & foliage orders"),
            SubFeatureDefinition("theme_moodboard", "Theme Palette Notes", "Client color swatch & draping references"),
            SubFeatureDefinition("prop_tagging", "Fragile Prop Tagging", "Track brass urli, mirrors & chandeliers")
        )
        ModuleId.GODOWN_STOCK -> listOf(
            SubFeatureDefinition("clash_check", "Date Clash Alerts", "Warn when stock is double-booked across events"),
            SubFeatureDefinition("challan_qr", "Gate Pass & Challan", "Track outgoing & incoming return counts"),
            SubFeatureDefinition("damage_deduct", "Damage / Loss Log", "Record broken items & replacement rate")
        )
        ModuleId.LODGING_ROOMS -> listOf(
            SubFeatureDefinition("vip_blocks", "VIP Family Blocks", "Pin priority rooms near elevator or mandap"),
            SubFeatureDefinition("id_verification", "Guest ID Desk", "Track hotel check-in compliance status"),
            SubFeatureDefinition("welcome_hampers", "Welcome Hampers", "Log fruit baskets & itinerary cards per room")
        )
        ModuleId.TRAVELS_FLEET -> listOf(
            SubFeatureDefinition("airport_pickups", "Airport / Station Pickups", "Flight/train arrival board & driver tags"),
            SubFeatureDefinition("fuel_tolls", "Fuel & Toll Slips", "Link diesel receipts directly to event cost"),
            SubFeatureDefinition("tempo_load", "Goods Tempo Tracker", "Monitor vendor & godown truck arrivals")
        )
        ModuleId.PRINTING_BRANDING -> listOf(
            SubFeatureDefinition("proof_approval", "Artwork Proof Sign-off", "Lock final spelling before flex press print"),
            SubFeatureDefinition("badge_kits", "ID Badges & Lanyards", "Count VIP, speaker & crew access passes"),
            SubFeatureDefinition("directional_sign", "Directional Signage", "Standees for dining, washroom & parking")
        )
        ModuleId.RITUALS_CHECKLISTS -> listOf(
            SubFeatureDefinition("samagri_list", "Puja Samagri Sheet", "Checklist of priest-approved ritual items"),
            SubFeatureDefinition("muhurat_cues", "Muhurat / Cue Sheet", "Minute-by-minute run-of-show timers"),
            SubFeatureDefinition("tradition_notes", "Regional Custom Notes", "Bengali, Marwari, Tamil, Punjabi SOP notes")
        )
        ModuleId.TEAM_SYNC -> listOf(
            SubFeatureDefinition("whatsapp_delta", "WhatsApp Delta Pack", "Export encrypted .evtsync for field team"),
            SubFeatureDefinition("wifi_hotspot", "Venue Hotspot Sync", "Local LAN sync with zero mobile data"),
            SubFeatureDefinition("approval_gate", "Petty Cash Approvals", "Require Owner sign-off on supervisor bills")
        )
    }

    fun subFeatureKey(moduleId: ModuleId, featureKey: String): String =
        "${moduleId.name}::$featureKey"
}
