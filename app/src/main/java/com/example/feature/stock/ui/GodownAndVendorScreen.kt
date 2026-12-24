package com.example.feature.stock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.VendorEntity
import com.example.core.db.SeedData
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import com.example.feature.stock.domain.AvailabilityEngine
import com.example.feature.stock.domain.OwnershipMode
import com.example.feature.stock.domain.StockCategory
import com.example.feature.stock.domain.formatStockDate
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

private enum class StockHubTab(val label: String) {
    GODOWN("Own Godown"),
    VENDORS("Vendor Directory")
}

@Composable
fun GodownAndVendorScreen(
    stockState: StockDataState,
    viewModel: StockViewModel,
    allEvents: List<EventRecord>,
    ownGodownGloballyEnabled: Boolean,
    isOwner: Boolean,
    activeActorCode: String,
    privacyMasked: Boolean,
    onOpenModuleStudio: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    var activeTab by remember(ownGodownGloballyEnabled) {
        mutableStateOf(if (ownGodownGloballyEnabled) StockHubTab.GODOWN else StockHubTab.VENDORS)
    }
    var checkDayOffset by remember { mutableIntStateOf(0) }
    var editingItem by remember { mutableStateOf<InventoryMasterEntity?>(null) }
    var showAddItem by remember { mutableStateOf(false) }
    var editingVendor by remember { mutableStateOf<VendorEntity?>(null) }
    var showAddVendor by remember { mutableStateOf(false) }
    var selectedVendorCategory by remember { mutableStateOf("All") }

    val now = remember(stockState.allocations) { System.currentTimeMillis() }
    val eventNamesById = remember(allEvents) { allEvents.associate { it.id to it.title } }
    val deadlineAlerts = remember(stockState.allocations, now) { stockState.returnDeadlineAlerts(now) }
    val activeClashesCount = remember(stockState.inventory, stockState.allocations) {
        stockState.activeClashesCount(cleaningBufferEnabled = true)
    }

    val checkDateStart = now + checkDayOffset * AvailabilityEngine.ONE_DAY_MS
    val checkDateEnd = checkDateStart + AvailabilityEngine.ONE_DAY_MS

    val vendorCategories = remember(stockState.vendors) {
        listOf("All") + stockState.vendors.map { it.category }.distinct().sorted()
    }
    val filteredVendors = remember(stockState.vendors, selectedVendorCategory) {
        if (selectedVendorCategory == "All") stockState.vendors
        else stockState.vendors.filter { it.category == selectedVendorCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("godown_and_vendor_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Stock & Vendors", style = EventDeskTypography.displayMedium, color = tokens.textPrimary)
                    Text(
                        text = if (isOwner) "Unified Own vs. Rented Radar" else "Field Godown & Challan Directory",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.textMuted
                    )
                }
                if (isOwner) {
                    Surface(
                        onClick = onOpenModuleStudio,
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.goldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Module Studio", tint = tokens.goldText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Live Urgent Radar Banner (Clashes + Return Deadlines)
        if (activeClashesCount > 0 || deadlineAlerts.isNotEmpty()) {
            item {
                GlassCard(
                    cornerRadius = 18.dp,
                    strong = true,
                    goldBorder = false,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (activeClashesCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$activeClashesCount Double-Booking Clash${if (activeClashesCount > 1) "es" else ""} detected across events",
                                    style = EventDeskTypography.labelLarge,
                                    color = StatusCrimson
                                )
                            }
                        }
                        deadlineAlerts.take(3).forEach { alert ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (alert.isOverdue) StatusCrimson else StatusAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (alert.isOverdue) {
                                        "${alert.itemName} (${alert.vendorName}) • Overdue ${kotlin.math.abs(alert.hoursRemaining)}h"
                                    } else {
                                        "${alert.itemName} (${alert.vendorName}) • Return in ${alert.hoursRemaining}h"
                                    },
                                    style = EventDeskTypography.labelSmall,
                                    color = if (alert.isOverdue) StatusCrimson else StatusAmber
                                )
                            }
                        }
                    }
                }
            }
        }

        // Segmented Hub Switcher
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StockHubTab.entries.forEach { tab ->
                    SelectableMiniChip(
                        label = tab.label,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab }
                    )
                }
            }
        }

        if (activeTab == StockHubTab.GODOWN) {
            if (!ownGodownGloballyEnabled) {
                item {
                    GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                        Text("Own Godown Stock is turned OFF", style = EventDeskTypography.titleLarge, color = StatusAmber)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Your catalog data is safely preserved. Re-enable Own Godown Stock in Business Module Studio whenever needed, or manage Vendor Directory for 100% rented workflows.",
                            style = EventDeskTypography.bodyMedium,
                            color = tokens.textMuted
                        )
                        if (isOwner) {
                            Spacer(Modifier.height(10.dp))
                            GoldPrimaryButton(text = "Open Module Studio", onClick = onOpenModuleStudio, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            } else {
                // Date Availability Checker
                item {
                    GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Date Availability Checker • ${formatStockDate(checkDateStart)}",
                                style = EventDeskTypography.titleMedium,
                                color = tokens.goldText
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0 to "Today", 1 to "+1d", 2 to "+2d", 5 to "+5d", 7 to "+7d")) { (offset, label) ->
                                SelectableMiniChip(
                                    label = label,
                                    selected = checkDayOffset == offset,
                                    onClick = { checkDayOffset = offset }
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Inventory Master (${stockState.inventory.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                        GoldPrimaryButton(
                            text = "Add Item",
                            onClick = { showAddItem = true },
                            leadingContent = {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("add_inventory_button")
                        )
                    }
                }

                items(stockState.inventory, key = { it.id }) { item ->
                    val availability = AvailabilityEngine.checkAvailability(
                        item = item,
                        requestedQty = 1,
                        dispatchDate = checkDateStart,
                        returnDate = checkDateEnd,
                        cleaningBufferDays = 1,
                        allAllocations = stockState.allocations,
                        eventNamesById = eventNamesById,
                        cleaningBufferEnabled = true
                    )
                    val isRentOnly = item.ownershipMode == OwnershipMode.RENT_ONLY.name
                    val hasBooked = availability.bookedByOthersQty > 0
                    val shortageOnDate = !isRentOnly && availability.bookedByOthersQty > (item.totalOwnQty - item.underRepairQty).coerceAtLeast(0)

                    GlassCard(
                        cornerRadius = 18.dp,
                        goldBorder = !shortageOnDate,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${runCatching { StockCategory.valueOf(item.category).label }.getOrDefault(item.category)} • ${item.ownershipMode.replace('_', ' ')}",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                            IconButton(onClick = { editingItem = item }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit item", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    viewModel.deleteInventoryItem(item.id, activeActorCode) {
                                        onToast("Removed ${item.itemName}")
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete item", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            StatusPill(label = "Own ${item.totalOwnQty}", color = tokens.goldAccent, dotVisible = false)
                            StatusPill(
                                label = if (isRentOnly) "Rent Only" else "Free ${availability.availableOwnQty}",
                                color = if (shortageOnDate) StatusCrimson else StatusEmerald,
                                dotVisible = false
                            )
                            if (item.underRepairQty > 0) {
                                StatusPill(label = "Repair ${item.underRepairQty}", color = StatusAmber, dotVisible = false)
                            }
                            if (item.writtenOffQty > 0) {
                                StatusPill(label = "Lost ${item.writtenOffQty}", color = StatusCrimson, dotVisible = false)
                            }
                        }

                        if (hasBooked) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Booked on ${formatStockDate(checkDateStart)}: ${availability.clashes.joinToString { "${it.conflictingEventName} (${it.conflictingQty})" }}",
                                style = EventDeskTypography.labelSmall,
                                color = if (shortageOnDate) StatusCrimson else StatusAmber
                            )
                        }

                        // STRICT RBAC: Never show rental, vendor penalty, or client recovery rates to Supervisors
                        if (isOwner) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Rent Rate", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(item.defaultRentalRate, privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Vendor Pen.", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(item.vendorPenaltyRate, privacyMasked, EventDeskTypography.labelLarge, StatusCrimson)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Client Rec.", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(item.clientRecoveryRate, privacyMasked, EventDeskTypography.labelLarge, StatusAmber)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Vendor Directory Tab
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(vendorCategories) { cat ->
                        SelectableMiniChip(
                            label = cat,
                            selected = selectedVendorCategory == cat,
                            onClick = { selectedVendorCategory = cat }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vendors (${filteredVendors.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    GoldPrimaryButton(
                        text = "Add Vendor",
                        onClick = { showAddVendor = true },
                        leadingContent = {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("add_vendor_button")
                    )
                }
            }

            items(filteredVendors, key = { it.id }) { vendor ->
                GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vendor.vendorName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("${vendor.category} • Credit ${vendor.defaultCreditDays}d", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                        }
                        IconButton(onClick = { editingVendor = vendor }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit vendor", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                viewModel.deleteVendor(vendor.id, activeActorCode) {
                                    onToast("Removed ${vendor.vendorName}")
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete vendor", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(vendor.phone.ifBlank { "No phone" }, style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                        if (vendor.address.isNotBlank()) {
                            Text("  •  ${vendor.address}", style = EventDeskTypography.labelSmall, color = tokens.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (vendor.notes.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(vendor.notes, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    }
                }
            }
        }
    }

    if (showAddItem || editingItem != null) {
        InventoryItemEditorDialog(
            existing = editingItem,
            isOwner = isOwner,
            onSave = { item ->
                viewModel.saveInventoryItem(item, activeActorCode) {
                    onToast("Saved ${item.itemName}")
                }
                showAddItem = false
                editingItem = null
            },
            onDismiss = {
                showAddItem = false
                editingItem = null
            }
        )
    }

    if (showAddVendor || editingVendor != null) {
        VendorEditorDialog(
            existing = editingVendor,
            onSave = { vendor ->
                viewModel.saveVendor(vendor, activeActorCode) {
                    onToast("Saved ${vendor.vendorName}")
                }
                showAddVendor = false
                editingVendor = null
            },
            onDismiss = {
                showAddVendor = false
                editingVendor = null
            }
        )
    }
}

@Composable
private fun InventoryItemEditorDialog(
    existing: InventoryMasterEntity?,
    isOwner: Boolean,
    onSave: (InventoryMasterEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existing?.itemName ?: "") }
    var category by remember {
        mutableStateOf(
            runCatching { StockCategory.valueOf(existing?.category ?: StockCategory.FURNITURE.name) }
                .getOrDefault(StockCategory.FURNITURE)
        )
    }
    var catMenuOpen by remember { mutableStateOf(false) }
    var mode by remember {
        mutableStateOf(
            runCatching { OwnershipMode.valueOf(existing?.ownershipMode ?: OwnershipMode.HYBRID.name) }
                .getOrDefault(OwnershipMode.HYBRID)
        )
    }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var totalOwn by remember { mutableStateOf((existing?.totalOwnQty ?: 0).toString()) }
    var repairQty by remember { mutableStateOf((existing?.underRepairQty ?: 0).toString()) }
    var writtenOff by remember { mutableStateOf((existing?.writtenOffQty ?: 0).toString()) }
    var rentRate by remember { mutableStateOf((existing?.defaultRentalRate ?: 0L).toString()) }
    var vendorPen by remember { mutableStateOf((existing?.vendorPenaltyRate ?: 0L).toString()) }
    var clientRec by remember { mutableStateOf((existing?.clientRecoveryRate ?: 0L).toString()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 680.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Inventory Item" else "Edit Inventory Item", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventDeskDropdownField(
                        label = "Category",
                        selectedText = category.label,
                        options = StockCategory.entries,
                        optionLabel = { it.label },
                        onSelect = { category = it },
                        modifier = Modifier.weight(1.35f),
                        testTag = "inventory_category_dropdown"
                    )
                    EventDeskDropdownField(
                        label = "Unit",
                        selectedText = unit,
                        options = listOf("pcs", "set", "pair", "sqft", "roll", "box", "mtr", "kg"),
                        optionLabel = { it },
                        onSelect = { unit = it },
                        modifier = Modifier.weight(0.65f),
                        testTag = "inventory_unit_dropdown"
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OwnershipMode.entries) { m ->
                        SelectableMiniChip(label = m.label, selected = mode == m, onClick = { mode = m })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = totalOwn, onValueChange = { totalOwn = it.filter(Char::isDigit) }, label = { Text("Total Own") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = repairQty, onValueChange = { repairQty = it.filter(Char::isDigit) }, label = { Text("Repair") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = writtenOff, onValueChange = { writtenOff = it.filter(Char::isDigit) }, label = { Text("Written Off") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }

                // STRICT RBAC: Rate inputs only visible/editable by Owner
                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = rentRate, onValueChange = { rentRate = it.filter(Char::isDigit) }, label = { Text("Rent ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = vendorPen, onValueChange = { vendorPen = it.filter(Char::isDigit) }, label = { Text("V.Pen ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = clientRec, onValueChange = { clientRec = it.filter(Char::isDigit) }, label = { Text("C.Rec ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Spec") }, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Item",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        InventoryMasterEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            itemName = name.trim(),
                            category = category.name,
                            ownershipMode = mode.name,
                            totalOwnQty = totalOwn.toIntOrNull() ?: 0,
                            underRepairQty = repairQty.toIntOrNull() ?: 0,
                            writtenOffQty = writtenOff.toIntOrNull() ?: 0,
                            defaultRentalRate = if (isOwner) rentRate.toLongOrNull() ?: 0L else (existing?.defaultRentalRate ?: 0L),
                            vendorPenaltyRate = if (isOwner) vendorPen.toLongOrNull() ?: 0L else (existing?.vendorPenaltyRate ?: 0L),
                            clientRecoveryRate = if (isOwner) clientRec.toLongOrNull() ?: 0L else (existing?.clientRecoveryRate ?: 0L),
                            unit = unit.trim().ifBlank { "pcs" },
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun VendorEditorDialog(
    existing: VendorEntity?,
    onSave: (VendorEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existing?.vendorName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Furniture & Tent") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var creditDays by remember { mutableStateOf((existing?.defaultCreditDays ?: 7).toString()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Vendor" else "Edit Vendor", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Vendor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventDeskDropdownField(
                        label = "Category",
                        selectedText = category,
                        options = listOf("Furniture & Tent", "Sound & Lighting", "Catering & Crockery", "Floral & Decor", "Printing & Flex", "Travels & Fleet", "General Rental"),
                        optionLabel = { it },
                        onSelect = { category = it },
                        modifier = Modifier.weight(1.3f),
                        testTag = "vendor_category_dropdown"
                    )
                    OutlinedTextField(value = creditDays, onValueChange = { creditDays = it.filter(Char::isDigit) }, label = { Text("Credit Days") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / Area") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Vendor",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        VendorEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            vendorName = name.trim(),
                            phone = phone.trim(),
                            category = category.trim().ifBlank { "General Rental" },
                            address = address.trim(),
                            notes = notes.trim(),
                            defaultCreditDays = creditDays.toIntOrNull() ?: 0
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
