package com.example.core.types

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Festival
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.UUID

enum class SyncStatus {
    SYNCED,
    PENDING,
    FAILED
}

enum class ModuleId(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val futureGroup: String,
    val icon: ImageVector
) {
    CATERING(
        displayName = "Catering & Grocery",
        shortLabel = "Catering",
        description = "Menus, live counters, plate logs & grocery indents",
        futureGroup = "Group 2",
        icon = Icons.Rounded.Restaurant
    ),
    TENT(
        displayName = "Tent & Pandal",
        shortLabel = "Tent",
        description = "Structures, stages, mandaps & canopy dimensions",
        futureGroup = "Group 3",
        icon = Icons.Rounded.Festival
    ),
    LIGHTING_SOUND(
        displayName = "Lighting & Sound",
        shortLabel = "Sound",
        description = "PA rigs, trusses, DJ setups & DG generator loads",
        futureGroup = "Group 3",
        icon = Icons.Rounded.Lightbulb
    ),
    DECOR_FLORALS(
        displayName = "Decor & Florals",
        shortLabel = "Decor",
        description = "Theme boards, flower sheets & prop allocation",
        futureGroup = "Group 3",
        icon = Icons.Rounded.AutoAwesome
    ),
    GODOWN_STOCK(
        displayName = "Own Godown Stock",
        shortLabel = "Godown",
        description = "Owned inventory, challans & clash detection",
        futureGroup = "Group 4",
        icon = Icons.Rounded.Inventory2
    ),
    LODGING_ROOMS(
        displayName = "Lodging & Rooms",
        shortLabel = "Rooms",
        description = "Guest blocks, check-in desks & VIP allotments",
        futureGroup = "Group 4",
        icon = Icons.Rounded.Hotel
    ),
    TRAVELS_FLEET(
        displayName = "Travels & Fleet",
        shortLabel = "Fleet",
        description = "Tempo travellers, pickups, drivers & fuel logs",
        futureGroup = "Group 4",
        icon = Icons.Rounded.DirectionsBus
    ),
    PRINTING_BRANDING(
        displayName = "Printing & Branding",
        shortLabel = "Printing",
        description = "Invites, flex banners, lanyards & stage backdrops",
        futureGroup = "Group 5",
        icon = Icons.Rounded.Print
    ),
    RITUALS_CHECKLISTS(
        displayName = "Rituals & Checklists",
        shortLabel = "Rituals",
        description = "Ceremony samagri, timelines & run-of-show cues",
        futureGroup = "Group 5",
        icon = Icons.Rounded.Checklist
    ),
    TEAM_SYNC(
        displayName = "Team Sync Hub",
        shortLabel = "Sync",
        description = "Offline packs, Wi-Fi sync & supervisor approvals",
        futureGroup = "Group 6",
        icon = Icons.Rounded.Sync
    )
}

enum class AppRole(
    val title: String,
    val badge: String,
    val isOwner: Boolean,
    val isTemporary: Boolean = false
) {
    OWNER(
        title = "Owner",
        badge = "MASTER ID",
        isOwner = true
    ),
    KITCHEN_SUPERVISOR(
        title = "Kitchen Supervisor",
        badge = "STAFF SUB-ID",
        isOwner = false
    ),
    DECOR_STOCK_SUPERVISOR(
        title = "Decor & Stock Supervisor",
        badge = "STAFF SUB-ID",
        isOwner = false
    ),
    LOGISTICS_SUPERVISOR(
        title = "Logistics Supervisor",
        badge = "TEMP 48H CODE",
        isOwner = false,
        isTemporary = true
    )
}

enum class EventStatus(val label: String) {
    ONGOING("Ongoing"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

enum class BottomNavDestination(val label: String) {
    HOME("Home"),
    EVENTS("Events"),
    STOCK("Stock"),
    LEDGER("Ledger")
}

enum class AppScreen {
    SPLASH,
    MAIN_SHELL,
    EVENT_WORKSPACE,
    MODULE_STUDIO,
    SETTINGS,
    RECIPE_STUDIO
}

data class WorkspaceSession(
    val id: String,
    val code: String,
    val ownerBusinessId: String,
    val role: AppRole,
    val displayName: String,
    val assignedEventId: String? = null,
    val expiresAtEpochMs: Long? = null
)

data class SubEvent(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val dateLabel: String,
    val timeLabel: String,
    val guestCount: Int
)

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val moduleId: ModuleId,
    val done: Boolean = false
)

data class SubFeatureDefinition(
    val key: String,
    val label: String,
    val description: String,
    val defaultEnabled: Boolean = true
)

data class EventRecord(
    val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: SyncStatus,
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
    val status: EventStatus,
    val totalBudget: Long,
    val amountCollected: Long,
    val vendorPayable: Long,
    val progressPercent: Float,
    val bannerKey: String,
    val enabledModules: List<ModuleId>,
    val subEvents: List<SubEvent>,
    val checklist: List<ChecklistItem>,
    val subFeatureOverrides: Map<String, Boolean>,
    val notes: String = ""
)

data class BusinessModuleConfig(
    val moduleId: ModuleId,
    val isEnabled: Boolean,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: SyncStatus
)

data class PettyCashEntry(
    val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val eventId: String,
    val supervisorRole: AppRole,
    val title: String,
    val amount: Long,
    val isCredit: Boolean,
    val receiptAttached: Boolean,
    val approved: Boolean,
    val createdAtLabel: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: SyncStatus
)

data class TeamMember(
    val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val name: String,
    val role: AppRole,
    val accessCode: String,
    val phone: String,
    val isTemporary: Boolean,
    val assignedEventId: String?,
    val expiresInLabel: String,
    val isActive: Boolean,
    val updatedAt: Long,
    val syncStatus: SyncStatus
)

data class MasterLibraryItem(
    val id: String,
    val type: String, // "CATEGORY" | "PRESET" | "CHECKLIST"
    val name: String,
    val subtitle: String,
    val modulesCsv: String,
    val isDefault: Boolean,
    val updatedAt: Long,
    val syncStatus: SyncStatus
)

data class SyncOutboxItem(
    val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadSummary: String,
    val createdAt: Long,
    val status: SyncStatus
)

data class AuditLogItem(
    val id: String,
    val action: String,
    val actor: String,
    val details: String,
    val timestamp: Long
)

data class UrgentActionItem(
    val id: String,
    val title: String,
    val count: Int,
    val severity: String // "CRIMSON" | "AMBER" | "GOLD"
)

data class EventPreset(
    val id: String,
    val name: String,
    val modules: List<ModuleId>
)
