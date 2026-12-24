package com.example.feature.catering.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.library.MasterLibraryDefaults
import com.example.core.types.EventRecord
import com.example.core.types.ModuleId
import com.example.feature.catering.domain.RecipeCategory
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.ObsidianBgTop

@Composable
fun CateringTabScreen(
    event: EventRecord,
    cateringState: CateringDataState,
    viewModel: CateringViewModel,
    isOwner: Boolean,
    ownerFieldMode: Boolean,
    activeActorCode: String,
    activeRoleName: String,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onOpenRecipeStudio: () -> Unit,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val eventSessions = cateringState.sessionsForEvent(event.id)
    var selectedSessionId by remember(event.id, eventSessions.size) {
        mutableStateOf(eventSessions.firstOrNull()?.id)
    }
    LaunchedEffect(eventSessions) {
        if (selectedSessionId == null || eventSessions.none { it.id == selectedSessionId }) {
            selectedSessionId = eventSessions.firstOrNull()?.id
        }
    }

    var subTab by remember(ownerFieldMode) { mutableIntStateOf(if (ownerFieldMode) 2 else 0) }
    var showSessionSheet by remember { mutableStateOf(false) }
    var editingExisting by remember { mutableStateOf(false) }
    var showRulesDrawer by remember { mutableStateOf(false) }

    val showLiveCounters = event.subFeatureOverrides[MasterLibraryDefaults.subFeatureKey(ModuleId.CATERING, "live_counters")] ?: true
    val showStaffCrockery = event.subFeatureOverrides[MasterLibraryDefaults.subFeatureKey(ModuleId.CATERING, "staff_attendance")] ?: true
    val showLeftovers = event.subFeatureOverrides[MasterLibraryDefaults.subFeatureKey(ModuleId.CATERING, "leftover_pantry")] ?: true

    val activeSession = eventSessions.firstOrNull { it.id == selectedSessionId } ?: eventSessions.firstOrNull()

    Column(modifier = Modifier.fillMaxSize().testTag("catering_module_screen")) {
        // Session Selector Strip + New Session + ⚙️ Tier 3 Drawer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(eventSessions, key = { it.id }) { sess ->
                    val sel = sess.id == activeSession?.id
                    Surface(
                        onClick = { selectedSessionId = sess.id },
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) tokens.goldAccent else tokens.chipFill,
                        border = BorderStroke(1.dp, if (sel) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = sess.sessionName,
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (sel) ObsidianBgTop else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                item {
                    Surface(
                        onClick = {
                            editingExisting = false
                            showSessionSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.goldAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Session", style = EventDeskTypography.labelMedium, color = tokens.goldText)
                        }
                    }
                }
            }
            IconButton(
                onClick = { showRulesDrawer = true },
                modifier = Modifier.testTag("catering_rules_gear_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Catering settings & rules", tint = tokens.goldAccent)
            }
        }

        if (activeSession == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(22.dp)) {
                    Text("Launch Catering Engine", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Spacer(Modifier.height(6.dp))
                    Text("Create your first session (e.g., Haldi Lunch, Wedding Dinner, High-Tea) to unlock Menu Scaling, Auto Grocery Lists, Live Plate Counter, and Profit Radar.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    Spacer(Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = "+ Create Catering Session",
                        onClick = {
                            editingExisting = false
                            showSessionSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // 3 Sub-Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Menu & Counters", "Grocery List", "Plates, Staff & Cost").forEachIndexed { idx, label ->
                    val sel = subTab == idx
                    Surface(
                        onClick = { subTab = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) tokens.goldAccent.copy(alpha = 0.22f) else tokens.chipFill,
                        border = BorderStroke(1.dp, if (sel) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) tokens.goldText else tokens.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val sessionDishes = cateringState.dishesForSession(activeSession.id)
            val sessionCounters = cateringState.countersForSession(activeSession.id)
            val sessionBatches = cateringState.batchesForSession(activeSession.id)
            val sessionItems = cateringState.allItemsForSession(activeSession.id)
            val sessionPlateLogs = cateringState.plateLogsForSession(activeSession.id)
            val sessionLeftovers = cateringState.leftoversForSession(activeSession.id)
            val hotDishCount = sessionDishes.count {
                val cat = cateringState.recipesById[it.recipeId]?.category
                cat == RecipeCategory.MAIN_COURSE.name || cat == RecipeCategory.DAL_CURRY.name || cat == RecipeCategory.RICE_BREAD.name
            }

            when (subTab) {
                0 -> CateringMenuSubTab(
                    session = activeSession,
                    dishes = sessionDishes,
                    recipes = cateringState.recipes,
                    counters = sessionCounters,
                    showLiveCounters = showLiveCounters,
                    isOwner = isOwner,
                    privacyMasked = privacyMasked,
                    onEditSession = {
                        editingExisting = true
                        showSessionSheet = true
                    },
                    onAddDish = { recId, diet -> viewModel.addDishToSession(activeSession.id, recId, diet, activeActorCode) },
                    onCreateAndAddCustomDish = { rec, ings ->
                        viewModel.createAndAddCustomRecipe(activeSession.id, rec, ings, null, activeActorCode) {
                            onToast("Added \"${rec.name}\" to menu")
                        }
                    },
                    onRemoveDish = { linkId -> viewModel.removeDishFromSession(linkId, activeActorCode) },
                    onSaveCounter = { c, total -> viewModel.saveLiveCounter(c, total, activeActorCode) },
                    onDeleteCounter = { id -> viewModel.deleteLiveCounter(id, activeActorCode) },
                    onOpenRecipeStudio = onOpenRecipeStudio,
                    onUpdateOutsourcedSummary = { summary ->
                        viewModel.saveSession(activeSession.copy(outsourcedMenuSummary = summary), activeActorCode)
                        onToast("Vendor menu updated")
                    }
                )
                1 -> CateringGrocerySubTab(
                    eventTitle = event.title,
                    venue = event.venue,
                    eventDate = event.startDate,
                    session = activeSession,
                    batches = sessionBatches,
                    allItems = sessionItems,
                    pantrySuggestionsProvider = { bId -> cateringState.pantrySuggestionsForBatch(bId) },
                    defaultShareLanguage = shareLanguage,
                    isOwner = isOwner,
                    privacyMasked = privacyMasked,
                    onGenerateBase = { viewModel.generateBaseGrocery(activeSession.id, activeActorCode, onToast) },
                    onToggleLock = { lock ->
                        viewModel.toggleBaseLock(activeSession.id, lock, activeActorCode)
                        onToast(if (lock) "Base Grocery List locked" else "Base Grocery List unlocked")
                    },
                    onCreateDelta = { extra, nv, v ->
                        viewModel.createDeltaBatch(activeSession.id, extra, nv, v, activeActorCode) {
                            onToast("Created Delta batch for +$extra extra guests")
                        }
                    },
                    onUpdateItem = { item -> viewModel.updateGroceryItem(item, activeActorCode) },
                    onApplyPantryDeduction = { s ->
                        viewModel.applyPantryDeduction(s, activeActorCode) {
                            onToast("Deducted ${s.deductibleQty} ${s.unit} ${s.itemName} from Own Pantry")
                        }
                    },
                    onToast = onToast
                )
                else -> CateringPlatesCostSubTab(
                    session = activeSession,
                    hotDishCount = hotDishCount,
                    groceryItems = sessionItems,
                    counters = sessionCounters,
                    plateLogs = sessionPlateLogs,
                    leftovers = sessionLeftovers,
                    rules = cateringState.rules,
                    showStaffCrockery = showStaffCrockery,
                    showLeftovers = showLeftovers,
                    isOwner = isOwner,
                    ownerFieldMode = ownerFieldMode,
                    privacyMasked = privacyMasked,
                    onAppendPlates = { delta, note ->
                        viewModel.appendPlateCount(
                            sessionId = activeSession.id,
                            delta = delta,
                            batchNumber = activeSession.currentSitDownBatch,
                            note = note,
                            role = activeRoleName,
                            actorName = activeActorCode
                        )
                    },
                    onAdvanceBatch = { next -> viewModel.advanceSitDownBatch(activeSession.id, next, activeActorCode) },
                    onUpdateStaffWages = { present, wages ->
                        viewModel.updateStaffAndWages(activeSession.id, present, wages, activeActorCode)
                        onToast("Staff attendance saved")
                    },
                    onAddLeftover = { name, qty, unit, valEst, action, note ->
                        viewModel.addLeftoverSettlement(activeSession.id, name, qty, unit, valEst, action, note, activeActorCode)
                        onToast("Leftover logged (${action.label})")
                    }
                )
            }
        }
    }

    if (showSessionSheet) {
        val target = if (editingExisting) activeSession else null
        CateringSessionSheet(
            editing = target,
            isOwner = isOwner,
            onSave = { name, mode, style, guests, bufType, bufVal, nv, v, batchCap, vip, cRate, vRate, lRate ->
                if (target == null) {
                    viewModel.createNewSession(
                        eventId = event.id,
                        subEventId = null,
                        name = name,
                        cateringMode = mode.name,
                        serviceStyle = style.name,
                        confirmedGuests = guests,
                        bufferType = bufType.name,
                        bufferValue = bufVal,
                        nonVegPercent = nv,
                        vegPercent = v,
                        sitDownBatchCapacity = batchCap,
                        vipSitDownGuests = vip,
                        clientPlateRate = cRate,
                        vendorPlateRate = vRate,
                        laborContractRate = lRate,
                        actor = activeActorCode
                    ) { newId ->
                        selectedSessionId = newId
                        showSessionSheet = false
                        onToast("Created session: $name")
                    }
                } else {
                    viewModel.saveSession(
                        target.copy(
                            sessionName = name,
                            cateringMode = mode.name,
                            serviceStyle = style.name,
                            confirmedGuests = guests,
                            bufferType = bufType.name,
                            bufferValue = bufVal,
                            nonVegPercent = nv,
                            vegPercent = v,
                            sitDownBatchCapacity = batchCap,
                            vipSitDownGuests = vip,
                            clientPlateRate = cRate,
                            vendorPlateRate = vRate,
                            laborContractRate = lRate
                        ),
                        activeActorCode
                    ) {
                        showSessionSheet = false
                        onToast("Updated session: $name")
                    }
                }
            },
            onDismiss = { showSessionSheet = false }
        )
    }

    if (showRulesDrawer) {
        CateringRulesDrawerSheet(
            overrides = event.subFeatureOverrides,
            rules = cateringState.rules,
            isOwner = isOwner,
            onToggleSubFeature = onToggleSubFeature,
            onSaveRules = { updated ->
                viewModel.saveRules(updated, activeActorCode)
                onToast("Saved editable Catering Rules")
            },
            onDismiss = { showRulesDrawer = false }
        )
    }
}
