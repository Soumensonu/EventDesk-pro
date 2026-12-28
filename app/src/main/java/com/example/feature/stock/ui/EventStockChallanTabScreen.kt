package com.example.feature.stock.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AssignmentReturn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.database.proof.ProofRefType
import com.example.core.database.proof.SignatureRefType
import com.example.feature.proof.ProofDataState
import com.example.feature.proof.ProofViewModel
import com.example.ui.components.PhotoProofSection
import com.example.ui.components.SavedSignaturePreviewRow
import com.example.ui.components.SignaturePadDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.database.stock.ChallanEntity
import com.example.core.database.stock.ChallanItemEntity
import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import com.example.feature.stock.domain.AllocationStatus
import com.example.feature.stock.domain.AvailabilityEngine
import com.example.feature.stock.domain.ChallanStatus
import com.example.feature.stock.domain.ChallanType
import com.example.feature.stock.domain.formatStockDate
import com.example.feature.stock.domain.formatStockDateTime
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import java.util.concurrent.TimeUnit

private const val KEY_CLEANING_BUFFER = "STOCK::cleaning_buffer_day"
private const val KEY_AUTO_RECOVERY = "STOCK::auto_client_recovery"
private const val KEY_DEFECT_PROMPT = "STOCK::defect_photo_prompt"

private enum class StockFilterTab(val label: String) {
    ALL("All Stock"),
    OWN("Own Godown"),
    RENTED("Vendor Rented")
}

@Composable
fun EventStockChallanTabScreen(
    event: EventRecord,
    allEvents: List<EventRecord>,
    stockState: StockDataState,
    viewModel: StockViewModel,
    ownGodownGloballyEnabled: Boolean,
    businessName: String,
    businessId: String,
    isOwner: Boolean,
    activeActorCode: String,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onToast: (String) -> Unit,
    proofState: ProofDataState? = null,
    proofViewModel: ProofViewModel? = null
) {
    val tokens = EventDeskTokens.current
    val cleaningBufferEnabled = event.subFeatureOverrides[KEY_CLEANING_BUFFER] ?: true
    val autoClientRecoveryEnabled = event.subFeatureOverrides[KEY_AUTO_RECOVERY] ?: true
    val defectPhotoPromptEnabled = event.subFeatureOverrides[KEY_DEFECT_PROMPT] ?: true

    var filterTab by remember(ownGodownGloballyEnabled) {
        mutableStateOf(if (ownGodownGloballyEnabled) StockFilterTab.ALL else StockFilterTab.RENTED)
    }
    var showTier3Drawer by remember { mutableStateOf(false) }
    var showAddAllocDialog by remember { mutableStateOf(false) }
    var editingAllocation by remember { mutableStateOf<EventStockAllocationEntity?>(null) }
    var assigningVendorFor by remember { mutableStateOf<EventStockAllocationEntity?>(null) }
    var showCreateChallanDialog by remember { mutableStateOf(false) }
    var matchingReturnPair by remember { mutableStateOf<Pair<ChallanEntity, ChallanItemEntity>?>(null) }
    var pdfChallanTarget by remember { mutableStateOf<ChallanEntity?>(null) }
    var proofChallanTarget by remember { mutableStateOf<ChallanEntity?>(null) }
    var quickPhotoItemTarget by remember { mutableStateOf<ChallanItemEntity?>(null) }

    val quickDamagePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = quickPhotoItemTarget
        if (uri != null && target != null) {
            viewModel.updateChallanItemReturn(
                itemId = target.id,
                goodQty = target.goodQty,
                damagedQty = target.damagedQty,
                missingQty = target.missingQty,
                defectNote = target.preExistingDefectNote,
                damagePhotoUri = uri.toString(),
                applyClientRecovery = autoClientRecoveryEnabled || target.clientRecoveryAmount > 0L,
                writeOffMissingOwn = false,
                actor = activeActorCode
            ) {
                onToast("Damage proof photo saved for ${target.itemName}")
            }
        }
        quickPhotoItemTarget = null
    }

    val eventNamesById = remember(allEvents) { allEvents.associate { it.id to it.title } }
    val allEventAllocations = stockState.allocationsForEvent(event.id)
    val visibleAllocations = remember(allEventAllocations, filterTab, ownGodownGloballyEnabled) {
        when {
            !ownGodownGloballyEnabled || filterTab == StockFilterTab.RENTED -> allEventAllocations.filter { it.rentedQty > 0 }
            filterTab == StockFilterTab.OWN -> allEventAllocations.filter { it.ownAllocatedQty > 0 }
            else -> allEventAllocations
        }
    }
    val eventChallans = stockState.challansForEvent(event.id)
    val now = remember(stockState.allocations) { System.currentTimeMillis() }

    // Summary metrics (RBAC: currency totals strictly hidden from Supervisors)
    val totalRentedCost = remember(allEventAllocations) {
        allEventAllocations.sumOf { it.rentedQty.toLong() * it.agreedVendorRate }
    }
    val totalVendorPenalty = remember(eventChallans, stockState.challanItems) {
        eventChallans.flatMap { stockState.itemsForChallan(it.id) }.sumOf { it.vendorPenaltyAmount }
    }
    val totalClientRecovery = remember(eventChallans, stockState.challanItems) {
        eventChallans.flatMap { stockState.itemsForChallan(it.id) }.sumOf { it.clientRecoveryAmount }
    }

    val availableTabs = remember(ownGodownGloballyEnabled) {
        if (ownGodownGloballyEnabled) StockFilterTab.entries
        else listOf(StockFilterTab.RENTED)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("event_stock_challan_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Filter Pills + Tier 3 Settings Gear
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    availableTabs.forEach { tab ->
                        SelectableMiniChip(
                            label = tab.label,
                            selected = filterTab == tab,
                            onClick = { filterTab = tab }
                        )
                    }
                }
                IconButton(
                    onClick = { showTier3Drawer = true },
                    modifier = Modifier.testTag("stock_tier3_gear")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Stock settings", tint = tokens.goldAccent)
                }
            }
        }

        if (!ownGodownGloballyEnabled) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Own Godown Stock is turned OFF globally — showing 100% Vendor-Rented stock & challans.",
                        style = EventDeskTypography.labelSmall,
                        color = StatusAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Snapshot Strip
        item {
            GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Allocations", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Text("${allEventAllocations.size} items", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Challans", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Text("${eventChallans.size} issued", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                    }
                    if (isOwner) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Rental / Penalties", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(
                                amount = totalRentedCost + totalVendorPenalty,
                                privacyMasked = privacyMasked,
                                style = EventDeskTypography.titleMedium,
                                color = if (totalVendorPenalty > 0L) StatusCrimson else StatusEmerald,
                                compact = true
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Access", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            StatusPill(label = "RATES HIDDEN", color = StatusAmber, dotVisible = false)
                        }
                    }
                }
                if (isOwner && totalClientRecovery > 0L) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Client Damage Recovery Pending", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        CurrencyText(totalClientRecovery, privacyMasked, EventDeskTypography.labelLarge, StatusAmber)
                    }
                }
            }
        }

        // Action Buttons Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoldPrimaryButton(
                    text = "+ Allocate Stock",
                    onClick = { showAddAllocDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_stock_allocation_button")
                )
                Surface(
                    onClick = { showCreateChallanDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("new_challan_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Challan", style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.goldText)
                    }
                }
            }
        }

        // Linked Line Items — Guest-Count Auto-Scaling
        item {
            LinkedItemsSection(
                event = event,
                stockState = stockState,
                viewModel = viewModel,
                activeActorCode = activeActorCode,
                onToast = onToast
            )
        }

        // Stock Allocations Section
        item {
            Text(
                text = "Event Stock Allocations (${visibleAllocations.size})",
                style = EventDeskTypography.titleLarge,
                color = tokens.textPrimary
            )
        }

        if (visibleAllocations.isEmpty()) {
            item {
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "No stock items allocated under ${filterTab.label} yet.",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted
                    )
                }
            }
        } else {
            items(visibleAllocations, key = { it.id }) { alloc ->
                val master = stockState.inventoryById(alloc.inventoryItemId)
                val availability = master?.let {
                    AvailabilityEngine.checkAvailability(
                        item = it,
                        requestedQty = alloc.ownAllocatedQty,
                        dispatchDate = alloc.dispatchDate,
                        returnDate = alloc.returnDate,
                        cleaningBufferDays = alloc.cleaningBufferDays,
                        allAllocations = stockState.allocations,
                        eventNamesById = eventNamesById,
                        excludeAllocationId = alloc.id,
                        cleaningBufferEnabled = cleaningBufferEnabled
                    )
                }
                val remainingMs = alloc.returnDeadline - now
                val showDeadlineBadge = alloc.rentedQty > 0 &&
                    alloc.status != AllocationStatus.CLEARED.name &&
                    remainingMs <= AvailabilityEngine.SIX_HOURS_MS
                val isOverdue = remainingMs < 0L
                val hoursRemaining = TimeUnit.MILLISECONDS.toHours(remainingMs)

                GlassCard(
                    cornerRadius = 18.dp,
                    goldBorder = availability?.hasClash != true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alloc.itemName,
                                style = EventDeskTypography.titleMedium,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatStockDate(alloc.dispatchDate)} – ${formatStockDate(alloc.returnDate)} • Total ${alloc.totalRequiredQty} ${master?.unit ?: "pcs"}",
                                style = EventDeskTypography.labelSmall,
                                color = tokens.textMuted
                            )
                        }
                        IconButton(onClick = { editingAllocation = alloc }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit allocation", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                viewModel.deleteAllocation(alloc.id, activeActorCode) {
                                    onToast("Removed ${alloc.itemName}")
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete allocation", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (ownGodownGloballyEnabled && alloc.ownAllocatedQty > 0) {
                            StatusPill(label = "Own: ${alloc.ownAllocatedQty}", color = StatusEmerald, dotVisible = false)
                        }
                        if (alloc.rentedQty > 0) {
                            StatusPill(label = "Rent: ${alloc.rentedQty}", color = StatusAmber, dotVisible = false)
                        }
                        if (showDeadlineBadge) {
                            StatusPill(
                                label = if (isOverdue) "OVERDUE ${kotlin.math.abs(hoursRemaining)}h" else "DUE IN ${hoursRemaining}h",
                                color = if (isOverdue) StatusCrimson else StatusAmber,
                                dotVisible = true
                            )
                        }
                    }

                    // Clash Warning Banner
                    if (ownGodownGloballyEnabled && availability?.hasClash == true) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusCrimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Clash: ${availability.clashes.joinToString { "${it.conflictingEventName} (${it.conflictingQty})" }} • Rent shortage ${availability.shortageToRent}",
                                    style = EventDeskTypography.labelSmall,
                                    color = StatusCrimson
                                )
                            }
                        }
                    }

                    // Vendor Row / 1-Tap Assign Vendor
                    if (alloc.rentedQty > 0) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = alloc.vendorName.ifBlank { "No Vendor Assigned" },
                                    style = EventDeskTypography.labelMedium,
                                    color = if (alloc.vendorId == null) StatusAmber else tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (alloc.vendorId == null) {
                                Surface(
                                    onClick = { assigningVendorFor = alloc },
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusAmber.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, StatusAmber),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "Assign Vendor",
                                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = StatusAmber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            } else if (isOwner) {
                                CurrencyText(
                                    amount = alloc.rentedQty.toLong() * alloc.agreedVendorRate,
                                    privacyMasked = privacyMasked,
                                    style = EventDeskTypography.labelLarge,
                                    color = tokens.goldText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Challans Feed Section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "4-Way Challans Feed (${eventChallans.size})",
                style = EventDeskTypography.titleLarge,
                color = tokens.textPrimary
            )
        }

        if (eventChallans.isEmpty()) {
            item {
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "No challans issued for this event yet. Tap 'New Challan' to dispatch or receive stock.",
                        style = EventDeskTypography.bodyMedium,
                        color = tokens.textMuted
                    )
                }
            }
        } else {
            items(eventChallans, key = { it.id }) { challan ->
                val itemsList = stockState.itemsForChallan(challan.id)
                val statusEnum = runCatching { ChallanStatus.valueOf(challan.status) }.getOrDefault(ChallanStatus.OPEN)
                val typeEnum = runCatching { ChallanType.valueOf(challan.challanType) }.getOrDefault(ChallanType.OWN_DISPATCH)
                val accentColor = when (statusEnum) {
                    ChallanStatus.SHORTAGE_DAMAGE -> StatusCrimson
                    ChallanStatus.PARTIAL_RETURN -> StatusAmber
                    ChallanStatus.CLEARED -> StatusEmerald
                    ChallanStatus.OPEN -> tokens.goldAccent
                }

                GlassCard(
                    cornerRadius = 18.dp,
                    goldBorder = false,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        // Left Glowing Status Bar
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .fillMaxHeight()
                                .background(accentColor)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${challan.challanNumber} • ${typeEnum.badge}",
                                        style = EventDeskTypography.titleMedium,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = "${challan.vendorName} • ${formatStockDateTime(challan.timestamp)}",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                                StatusPill(label = statusEnum.label, color = accentColor, dotVisible = true)
                            }

                            if (challan.vehicleNumber.isNotBlank() || challan.supervisorName.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${challan.vehicleNumber.ifBlank { "No Vehicle" }} • Sup: ${challan.supervisorName}",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                            }

                            // Challan line items with quick Match Return + Photo actions
                            itemsList.forEach { ci ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tokens.chipFill,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(ci.itemName, style = EventDeskTypography.labelLarge, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                                            Text("Exp ${ci.expectedQty}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Good: ${ci.goodQty}", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                            if (ci.damagedQty > 0) {
                                                Text("Dmg: ${ci.damagedQty}", style = EventDeskTypography.labelSmall, color = StatusCrimson)
                                            }
                                            if (ci.missingQty > 0) {
                                                Text("Miss: ${ci.missingQty}", style = EventDeskTypography.labelSmall, color = StatusCrimson)
                                            }
                                            if (ci.damagePhotoUri != null) {
                                                Text("📷 Proof", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                                            }
                                        }
                                        if (ci.preExistingDefectNote.isNotBlank()) {
                                            Text(
                                                text = "Note: ${ci.preExistingDefectNote}",
                                                style = EventDeskTypography.labelSmall,
                                                color = StatusAmber
                                            )
                                        }
                                        if (isOwner && (ci.vendorPenaltyAmount > 0L || ci.clientRecoveryAmount > 0L)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                if (ci.vendorPenaltyAmount > 0L) {
                                                    Row {
                                                        Text("Vendor Fine: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                                        CurrencyText(ci.vendorPenaltyAmount, privacyMasked, EventDeskTypography.labelSmall, StatusCrimson)
                                                    }
                                                }
                                                if (ci.clientRecoveryAmount > 0L) {
                                                    Row {
                                                        Text("Damage Charge: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                                        CurrencyText(ci.clientRecoveryAmount, privacyMasked, EventDeskTypography.labelSmall, StatusAmber)
                                                    }
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                onClick = { matchingReturnPair = challan to ci },
                                                shape = RoundedCornerShape(8.dp),
                                                color = tokens.goldAccent.copy(alpha = 0.16f),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.AssignmentReturn, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Match Return", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                                                }
                                            }
                                            Surface(
                                                onClick = {
                                                    quickPhotoItemTarget = ci
                                                    quickDamagePhotoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = StatusAmber.copy(alpha = 0.14f),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Damage Photo", style = EventDeskTypography.labelSmall, color = StatusAmber)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Sign & Proof + PDF Export Action Buttons
                            val challanSigs = proofState?.signaturesFor(SignatureRefType.CHALLAN, challan.id).orEmpty()
                            val challanPhotos = proofState?.allChallanPhotos(challan.id).orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (proofViewModel != null) {
                                    Surface(
                                        onClick = { proofChallanTarget = challan },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (challanSigs.isNotEmpty() || challanPhotos.isNotEmpty()) StatusEmerald.copy(alpha = 0.14f) else tokens.goldAccent.copy(alpha = 0.14f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (challanSigs.isNotEmpty() || challanPhotos.isNotEmpty()) StatusEmerald.copy(alpha = 0.5f) else tokens.goldAccent.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("sign_proof_${challan.challanNumber}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Draw,
                                                contentDescription = null,
                                                tint = if (challanSigs.isNotEmpty() || challanPhotos.isNotEmpty()) StatusEmerald else tokens.goldText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            val labelText = if (challanSigs.isEmpty() && challanPhotos.isEmpty()) {
                                                "Sign & Proof"
                                            } else {
                                                "${challanSigs.size} Sign • ${challanPhotos.size} Photo"
                                            }
                                            Text(
                                                text = labelText,
                                                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (challanSigs.isNotEmpty() || challanPhotos.isNotEmpty()) StatusEmerald else tokens.goldText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pdfChallanTarget = challan },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("export_pdf_${challan.challanNumber}")
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("PDF Challan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Tier 3 Mini-Drawer Dialog
    if (showTier3Drawer) {
        Dialog(onDismissRequest = { showTier3Drawer = false }) {
            GlassCard(
                cornerRadius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.testTag("stock_tier3_dialog")
            ) {
                Text("Stock & Challan Controls", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text("Customize switches for this event", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Spacer(Modifier.height(12.dp))
                Tier3ToggleRow(
                    title = "Cleaning Buffer Day",
                    subtitle = "Hold +1 buffer day in Double-Booking Radar after return",
                    checked = cleaningBufferEnabled,
                    onCheckedChange = { onToggleSubFeature(KEY_CLEANING_BUFFER, it) }
                )
                Spacer(Modifier.height(8.dp))
                Tier3ToggleRow(
                    title = "Auto Client Damage Recovery",
                    subtitle = "Pre-enable client breakage billing when logging damages",
                    checked = autoClientRecoveryEnabled,
                    onCheckedChange = { onToggleSubFeature(KEY_AUTO_RECOVERY, it) }
                )
                Spacer(Modifier.height(8.dp))
                Tier3ToggleRow(
                    title = "Pre-Existing Defect Photo Prompt",
                    subtitle = "Highlight gate photo capture before vendor handover",
                    checked = defectPhotoPromptEnabled,
                    onCheckedChange = { onToggleSubFeature(KEY_DEFECT_PROMPT, it) }
                )
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton(text = "Done", onClick = { showTier3Drawer = false }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showAddAllocDialog || editingAllocation != null) {
        AddEditAllocationDialog(
            event = event,
            stockState = stockState,
            allEvents = allEvents,
            ownGodownGloballyEnabled = ownGodownGloballyEnabled,
            cleaningBufferEnabled = cleaningBufferEnabled,
            isOwner = isOwner,
            privacyMasked = privacyMasked,
            existingAllocation = editingAllocation,
            onSave = { alloc ->
                viewModel.saveAllocation(alloc, activeActorCode) {
                    onToast("Saved ${alloc.itemName} allocation")
                }
                showAddAllocDialog = false
                editingAllocation = null
            },
            onDismiss = {
                showAddAllocDialog = false
                editingAllocation = null
            }
        )
    }

    assigningVendorFor?.let { alloc ->
        val master = stockState.inventoryById(alloc.inventoryItemId)
        AssignVendorDialog(
            allocation = alloc,
            vendors = stockState.vendors,
            isOwner = isOwner,
            privacyMasked = privacyMasked,
            defaultRate = master?.defaultRentalRate ?: 0L,
            onAssign = { vId, vName, rate, deadline ->
                viewModel.assignVendor(alloc.id, vId, vName, rate, deadline, activeActorCode) {
                    onToast("Assigned $vName to ${alloc.itemName}")
                }
                assigningVendorFor = null
            },
            onDismiss = { assigningVendorFor = null }
        )
    }

    if (showCreateChallanDialog) {
        CreateChallanDialog(
            eventId = event.id,
            allocations = allEventAllocations,
            vendors = stockState.vendors,
            ownGodownGloballyEnabled = ownGodownGloballyEnabled,
            defaultSupervisor = activeActorCode,
            defectPhotoPromptEnabled = defectPhotoPromptEnabled,
            stockState = stockState,
            onCreate = { type, vId, vName, veh, phone, sup, deadline, notes, photo, items ->
                viewModel.createChallan(
                    eventId = event.id,
                    type = type,
                    vendorId = vId,
                    vendorName = vName,
                    vehicleNumber = veh,
                    driverPhone = phone,
                    supervisorName = sup,
                    returnDeadline = deadline,
                    notes = notes,
                    proofPhotoUri = photo,
                    items = items,
                    actor = activeActorCode
                ) { created ->
                    onToast("Issued ${created.challanNumber} (${type.badge})")
                }
                showCreateChallanDialog = false
            },
            onDismiss = { showCreateChallanDialog = false }
        )
    }

    matchingReturnPair?.let { (challan, ci) ->
        MatchReturnDamageDialog(
            challan = challan,
            item = ci,
            masterItem = stockState.inventoryById(ci.inventoryItemId),
            autoClientRecoveryDefault = autoClientRecoveryEnabled,
            isOwner = isOwner,
            privacyMasked = privacyMasked,
            onSave = { good, dmg, miss, note, photo, clientRec, writeOff ->
                viewModel.updateChallanItemReturn(
                    itemId = ci.id,
                    goodQty = good,
                    damagedQty = dmg,
                    missingQty = miss,
                    defectNote = note,
                    damagePhotoUri = photo,
                    applyClientRecovery = clientRec,
                    writeOffMissingOwn = writeOff,
                    actor = activeActorCode
                ) {
                    onToast("Updated return for ${ci.itemName}")
                }
                matchingReturnPair = null
            },
            onDismiss = { matchingReturnPair = null },
            onOpenSignAndProof = proofViewModel?.let {
                {
                    matchingReturnPair = null
                    proofChallanTarget = challan
                }
            }
        )
    }

    proofChallanTarget?.let { challan ->
        if (proofViewModel != null) {
            val sigs = proofState?.signaturesFor(SignatureRefType.CHALLAN, challan.id).orEmpty()
            val photos = proofState?.allChallanPhotos(challan.id).orEmpty()
            val photoRefType = ProofRefType.forChallanType(challan.challanType)
            ChallanProofSheetDialog(
                challan = challan,
                signatures = sigs,
                photos = photos,
                defaultSignerName = challan.supervisorName.ifBlank { activeActorCode },
                onSaveSignature = { name, role, bmp, replaceId ->
                    proofViewModel.saveSignature(
                        refType = SignatureRefType.CHALLAN,
                        refId = challan.id,
                        signerRole = role,
                        signerName = name,
                        bitmap = bmp,
                        replaceExistingId = replaceId,
                        actor = activeActorCode
                    ) {
                        onToast("Signature saved ($name)")
                    }
                },
                onDeleteSignature = { sigId ->
                    proofViewModel.deleteSignature(sigId, activeActorCode) {
                        onToast("Signature removed")
                    }
                },
                onCapturePhoto = { uri, phase ->
                    proofViewModel.saveProofPhoto(
                        sourceUri = uri,
                        refType = photoRefType,
                        refId = challan.id,
                        phase = phase,
                        caption = "${challan.challanNumber} $phase",
                        actor = activeActorCode
                    ) {
                        onToast("Saved compressed $phase proof photo")
                    }
                },
                onDeletePhoto = { photo ->
                    proofViewModel.deleteProofPhoto(photo.id, activeActorCode) {
                        onToast("Proof photo deleted")
                    }
                },
                onToast = onToast,
                onDismiss = { proofChallanTarget = null }
            )
        }
    }

    pdfChallanTarget?.let { challan ->
        PdfLanguagePickerDialog(
            businessName = businessName,
            businessId = businessId,
            event = event,
            challan = challan,
            items = stockState.itemsForChallan(challan.id),
            defaultLanguage = shareLanguage,
            signatures = proofState?.signaturesFor(SignatureRefType.CHALLAN, challan.id).orEmpty(),
            proofPhotos = proofState?.allChallanPhotos(challan.id).orEmpty(),
            onShared = onToast,
            onDismiss = { pdfChallanTarget = null }
        )
    }
}

@Composable
private fun ChallanProofSheetDialog(
    challan: ChallanEntity,
    signatures: List<DocumentSignatureEntity>,
    photos: List<com.example.core.database.proof.ProofPhotoEntity>,
    defaultSignerName: String,
    onSaveSignature: (name: String, role: String, bmp: android.graphics.Bitmap, replaceId: String?) -> Unit,
    onDeleteSignature: (String) -> Unit,
    onCapturePhoto: (android.net.Uri, String) -> Unit,
    onDeletePhoto: (com.example.core.database.proof.ProofPhotoEntity) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var showSignPad by remember { mutableStateOf(false) }
    var resignTarget by remember { mutableStateOf<DocumentSignatureEntity?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 720.dp)
                .testTag("challan_proof_dialog")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Signatures & Photo Proof", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text("${challan.challanNumber} • ${challan.vendorName}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Signatures list
                Text("Handover Signatures (${signatures.size})", style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                if (signatures.isEmpty()) {
                    Text(
                        "Capture Storekeeper, Supervisor, Vendor, or Client signature to embed directly in the PDF Challan.",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textMuted
                    )
                } else {
                    signatures.forEach { sig ->
                        SavedSignaturePreviewRow(
                            signature = sig,
                            onResign = {
                                resignTarget = sig
                                showSignPad = true
                            },
                            onDelete = { onDeleteSignature(sig.id) }
                        )
                    }
                }

                GoldPrimaryButton(
                    text = "+ Capture Signature",
                    onClick = {
                        resignTarget = null
                        showSignPad = true
                    },
                    leadingContent = { Icon(Icons.Rounded.Draw, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challan_capture_signature_button")
                )

                // Before / After Photo Proof
                PhotoProofSection(
                    title = "Dispatch & Return Photos",
                    beforeLabel = "Before (Dispatch / In)",
                    afterLabel = "After (Return / Done)",
                    photos = photos,
                    onPhotoCaptured = onCapturePhoto,
                    onDeletePhoto = onDeletePhoto,
                    onToast = onToast
                )
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text("Done")
            }
        }
    }

    if (showSignPad) {
        SignaturePadDialog(
            title = if (resignTarget != null) "Re-sign Challan" else "Sign ${challan.challanNumber}",
            subtitle = "Signature embeds directly in exported PDF Challan",
            initialSignerName = resignTarget?.signerName ?: defaultSignerName,
            initialRole = resignTarget?.signerRole ?: "Supervisor",
            onSave = { name, role, bmp ->
                onSaveSignature(name, role, bmp, resignTarget?.id)
                showSignPad = false
                resignTarget = null
            },
            onDismiss = {
                showSignPad = false
                resignTarget = null
            }
        )
    }
}

@Composable
private fun Tier3ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = EventDeskTokens.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.chipFill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                Text(subtitle, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
