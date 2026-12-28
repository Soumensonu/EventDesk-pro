package com.example.feature.stock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.platform.LocalContext
import com.example.core.database.stock.StockKitEntity
import com.example.core.pdf.QrLabelPdfGenerator
import com.example.core.pdf.QrLabelSpec
import com.example.feature.stock.qr.QrScannerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.feature.stock.domain.STOCK_UNITS
import com.example.feature.stock.domain.StockCategory
import com.example.feature.stock.domain.StockType
import com.example.feature.stock.domain.TrackingMode
import com.example.feature.stock.domain.filterDecimalInput
import com.example.feature.stock.domain.formatStockDate
import com.example.feature.stock.domain.formatStockFullDate
import com.example.feature.stock.domain.isDecimalStockUnit
import com.example.feature.stock.domain.parseStockQtyInput
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.MoreDetailsSection
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import java.util.Locale

private enum class StockHubTab(val label: String) {
    RETURNABLE("Reusable Items"),
    CONSUMABLES("Disposable / Fuel"),
    KITS("Kits"),
    RATE_CHARTS("Rate Charts"),
    VENDORS("Vendors")
}

private val VENDOR_CATEGORIES = listOf(
    "Furniture & Tent",
    "Sound & Lighting",
    "Catering & Crockery",
    "Floral & Decor",
    "Printing & Flex",
    "Travels & Fleet",
    "General Rental"
)

@OptIn(ExperimentalLayoutApi::class)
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
    onOpenVendorProfile: (String) -> Unit = {},
    onOpenMaintenance: (() -> Unit)? = null,
    onToast: (String) -> Unit,
    vendorTabRequestToken: Int = 0,
    businessName: String = "EventDesk Pro",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = EventDeskTokens.current
    var activeTab by remember(ownGodownGloballyEnabled) {
        mutableStateOf(if (ownGodownGloballyEnabled) StockHubTab.RETURNABLE else StockHubTab.VENDORS)
    }
    LaunchedEffect(vendorTabRequestToken) {
        if (vendorTabRequestToken > 0) {
            activeTab = StockHubTab.VENDORS
        }
    }
    var checkDayOffset by remember { mutableIntStateOf(0) }
    var editingItem by remember { mutableStateOf<InventoryMasterEntity?>(null) }
    var addItemDefaultType by remember { mutableStateOf<StockType?>(null) }
    var editingVendor by remember { mutableStateOf<VendorEntity?>(null) }
    var showAddVendor by remember { mutableStateOf(false) }
    var selectedVendorCategory by remember { mutableStateOf("All") }

    var showStockInDialog by remember { mutableStateOf(false) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var dialogInitialItemId by remember { mutableStateOf<String?>(null) }
    var consumableOutTarget by remember { mutableStateOf<InventoryMasterEntity?>(null) }
    var quickRateTarget by remember { mutableStateOf<InventoryMasterEntity?>(null) }
    var showConsumableRateChart by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var qrPreviewSpec by remember { mutableStateOf<QrLabelSpec?>(null) }
    var showCreateKitDialog by remember { mutableStateOf(false) }
    var editingKit by remember { mutableStateOf<StockKitEntity?>(null) }

    val now = remember(stockState.allocations) { System.currentTimeMillis() }
    val eventNamesById = remember(allEvents) { allEvents.associate { it.id to it.title } }
    val deadlineAlerts = remember(stockState.allocations, now) { stockState.returnDeadlineAlerts(now) }
    val activeClashesCount = remember(stockState.inventory, stockState.allocations) {
        stockState.activeClashesCount(cleaningBufferEnabled = true)
    }

    val returnableItems = remember(stockState.inventory) {
        stockState.inventory.filter { it.stockType != StockType.ONE_TIME_CONSUMABLE.name }
    }
    val consumableItems = remember(stockState.inventory) {
        stockState.inventory.filter { it.stockType == StockType.ONE_TIME_CONSUMABLE.name }
    }
    val lowStockCount = stockState.lowStockConsumablesCount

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
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 148.dp),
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
                        text = if (isOwner) "Reusable Items, Fuel, Rates & Vendors" else "Godown Counts, Audits & Vendor Contacts",
                        style = EventDeskTypography.labelMedium,
                        color = tokens.textMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { showQrScanner = true },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.goldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stock_scan_qr_button")
                    ) {
                        Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan Stock or Kit QR", tint = tokens.goldText, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (onOpenMaintenance != null) {
                        Surface(
                            onClick = onOpenMaintenance,
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.goldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("stock_open_maintenance_button")
                        ) {
                            Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Build, contentDescription = "Maintenance & Service", tint = tokens.goldText, modifier = Modifier.size(18.dp))
                            }
                        }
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
                                Icon(Icons.Rounded.Tune, contentDescription = "Module Settings", tint = tokens.goldText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Urgent Radar Banner (Clashes + Return Deadlines + Low Stock)
        if (activeClashesCount > 0 || deadlineAlerts.isNotEmpty() || lowStockCount > 0) {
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
                        if (lowStockCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { activeTab = StockHubTab.CONSUMABLES }
                            ) {
                                Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$lowStockCount Disposable / Fuel item${if (lowStockCount > 1) "s" else ""} running low • Tap to view",
                                    style = EventDeskTypography.labelLarge,
                                    color = StatusAmber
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

        // Top Segmented Pill Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StockHubTab.entries) { tab ->
                    val label = if (tab == StockHubTab.CONSUMABLES && lowStockCount > 0) {
                        "${tab.label} ($lowStockCount Low)"
                    } else {
                        tab.label
                    }
                    SelectableMiniChip(
                        label = label,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab }
                    )
                }
            }
        }

        // Quick Action Bar for Returnable & One-Time tabs
        if (ownGodownGloballyEnabled && (activeTab == StockHubTab.RETURNABLE || activeTab == StockHubTab.CONSUMABLES)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoldPrimaryButton(
                            text = "+ Stock In",
                            onClick = {
                                val list = if (activeTab == StockHubTab.CONSUMABLES) consumableItems else returnableItems
                                dialogInitialItemId = list.firstOrNull()?.id
                                showStockInDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stock_in_button")
                        )
                        OutlinedButton(
                            onClick = {
                                val list = if (activeTab == StockHubTab.CONSUMABLES) consumableItems else returnableItems
                                dialogInitialItemId = list.firstOrNull()?.id
                                showAuditDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("physical_audit_button")
                        ) {
                            Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Physical Audit", color = tokens.goldText, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val list = if (activeTab == StockHubTab.CONSUMABLES) consumableItems else returnableItems
                            val specs = list.map { QrLabelSpec.forItem(it) }
                            runCatching {
                                val file = QrLabelPdfGenerator.generateLabelSheetPdf(
                                    context = context,
                                    businessName = businessName,
                                    labels = specs,
                                    filePrefix = "stock_qr_sheet"
                                )
                                QrLabelPdfGenerator.sharePdf(context, file, "$businessName QR Label Sheet")
                            }.onFailure {
                                onToast("Could not export QR PDF: ${it.localizedMessage}")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_qr_sheet_button")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Label Sheet PDF", color = tokens.goldText, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        when (activeTab) {
            StockHubTab.KITS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoldPrimaryButton(
                            text = "+ Create Kit",
                            onClick = {
                                editingKit = null
                                showCreateKitDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_kit_button")
                        )
                        OutlinedButton(
                            onClick = {
                                val specs = stockState.kits.map { kit ->
                                    QrLabelSpec.forKit(kit, stockState.itemsForKit(kit.id).size)
                                }
                                runCatching {
                                    val file = QrLabelPdfGenerator.generateLabelSheetPdf(
                                        context = context,
                                        businessName = businessName,
                                        labels = specs,
                                        filePrefix = "kit_qr_sheet"
                                    )
                                    QrLabelPdfGenerator.sharePdf(context, file, "$businessName Kit QR Labels")
                                }.onFailure {
                                    onToast("Could not export Kit QR PDF: ${it.localizedMessage}")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_kit_qr_sheet_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Label Sheet PDF", color = tokens.goldText, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (stockState.kits.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                            Text("No reusable kits created yet.", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Bundle frequently dispatched items (like a Buffet Kit or DJ Light Kit) to dispatch in 1 tap on any Challan.",
                                style = EventDeskTypography.bodyMedium,
                                color = tokens.textMuted
                            )
                        }
                    }
                } else {
                    items(stockState.kits, key = { it.id }) { kit ->
                        StockKitCard(
                            kit = kit,
                            stockState = stockState,
                            isOwner = isOwner,
                            privacyMasked = privacyMasked,
                            onEdit = {
                                editingKit = kit
                                showCreateKitDialog = true
                            },
                            onPrintQr = {
                                qrPreviewSpec = QrLabelSpec.forKit(kit, stockState.itemsForKit(kit.id).size)
                            },
                            onDelete = {
                                viewModel.deleteKit(kit.id, activeActorCode) {
                                    onToast("Deleted ${kit.name}")
                                }
                            }
                        )
                    }
                }
            }
            StockHubTab.RETURNABLE -> {
                if (!ownGodownGloballyEnabled) {
                    item { GodownDisabledCard(isOwner, onOpenModuleStudio) }
                } else {
                    item {
                        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Availability Checker • ${formatStockDate(checkDateStart)}",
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
                            Text("Reusable Items (${returnableItems.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                            Surface(
                                onClick = { addItemDefaultType = StockType.RETURNABLE_ASSET },
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.goldAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_inventory_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                                    Text("Add Asset", style = EventDeskTypography.labelLarge, color = tokens.goldText)
                                }
                            }
                        }
                    }

                    items(returnableItems, key = { it.id }) { item ->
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
                        val isSingleAsset = item.trackingMode == TrackingMode.SINGLE_ASSET.name
                        val hasBooked = availability.bookedByOthersQty > 0
                        val shortageOnDate = !isRentOnly && availability.bookedByOthersQty > (item.totalOwnQty - item.underRepairQty - item.writtenOffQty).coerceAtLeast(0)

                        GlassCard(
                            cornerRadius = 18.dp,
                            goldBorder = !shortageOnDate,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${runCatching { StockCategory.valueOf(item.category).label }.getOrDefault(item.category)} • ${if (isSingleAsset) "Single Asset" else "Total Count"}",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                                IconButton(onClick = { qrPreviewSpec = QrLabelSpec.forItem(item) }) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = "Print QR for ${item.itemName}", tint = tokens.goldText, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        dialogInitialItemId = item.id
                                        showAuditDialog = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.FactCheck, contentDescription = "Audit ${item.itemName}", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { editingItem = item }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.itemName}", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.deleteInventoryItem(item.id, activeActorCode) {
                                            onToast("Removed ${item.itemName}")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${item.itemName}", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(label = "Own ${item.totalOwnQty}", color = tokens.goldAccent, dotVisible = false)
                                StatusPill(
                                    label = if (isRentOnly) "Rent Only" else "Available ${availability.availableOwnQty}",
                                    color = if (shortageOnDate) StatusCrimson else StatusEmerald,
                                    dotVisible = false
                                )
                                if (availability.bookedByOthersQty > 0) {
                                    StatusPill(label = "On Site ${availability.bookedByOthersQty}", color = StatusAmber, dotVisible = false)
                                }
                                if (item.underRepairQty > 0) {
                                    StatusPill(label = "Repair ${item.underRepairQty}", color = StatusAmber, dotVisible = false)
                                }
                                if (item.writtenOffQty > 0) {
                                    StatusPill(label = "Lost ${item.writtenOffQty}", color = StatusCrimson, dotVisible = false)
                                }
                            }

                            // Usage & Lifecycle Counter
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isSingleAsset) {
                                        "Events Used: ${item.totalEventsUsed}"
                                    } else {
                                        "Events: ${item.totalEventsUsed} • Piece-Trips: ${item.cumulativeDispatchedQty}"
                                    },
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textPrimary
                                )
                                item.lastAuditDate?.let { last ->
                                    Text(
                                        text = "Last Audit: ${formatStockFullDate(last)}",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                            }

                            if (!isSingleAsset && item.estimatedLifeEvents > 0) {
                                val progress = (item.totalEventsUsed.toFloat() / item.estimatedLifeEvents.toFloat()).coerceIn(0f, 1f)
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = if (progress > 0.85f) StatusAmber else StatusEmerald,
                                    trackColor = tokens.subtleBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Approx. Life: ${item.totalEventsUsed} / ${item.estimatedLifeEvents} events",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }

                            // SINGLE_ASSET ROI badge — strictly Owner-only + Privacy Eye
                            if (isOwner && isSingleAsset && (item.totalRevenueEarned > 0.0 || item.purchaseCostPrice > 0.0)) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Revenue Earned (ROI)", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                        CurrencyText(item.totalRevenueEarned.toLong(), privacyMasked, EventDeskTypography.labelLarge, StatusEmerald)
                                    }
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
                                        Text("Vendor Fine", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(item.vendorPenaltyRate, privacyMasked, EventDeskTypography.labelLarge, StatusCrimson)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Damage Charge", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(item.clientRecoveryRate, privacyMasked, EventDeskTypography.labelLarge, StatusAmber)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StockHubTab.CONSUMABLES -> {
                if (!ownGodownGloballyEnabled) {
                    item { GodownDisabledCard(isOwner, onOpenModuleStudio) }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Disposable / Fuel (${consumableItems.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                            Surface(
                                onClick = { addItemDefaultType = StockType.ONE_TIME_CONSUMABLE },
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.goldAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_consumable_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                                    Text("Add Item", style = EventDeskTypography.labelLarge, color = tokens.goldText)
                                }
                            }
                        }
                    }

                    if (consumableItems.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                                Text("No disposable or fuel items added yet.", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text("Track diesel, fuel gels, tissue packs, tapes, ribbons, or zip ties that are deducted when used.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                            }
                        }
                    }

                    items(consumableItems, key = { it.id }) { item ->
                        val isLowStock = item.lowStockThreshold > 0 && item.totalOwnQty <= item.lowStockThreshold
                        GlassCard(
                            cornerRadius = 18.dp,
                            goldBorder = !isLowStock,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${runCatching { StockCategory.valueOf(item.category).label }.getOrDefault(item.category)} • Disposable / Fuel",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                                IconButton(onClick = { qrPreviewSpec = QrLabelSpec.forItem(item) }) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = "Print QR for ${item.itemName}", tint = tokens.goldText, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { editingItem = item }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.itemName}", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.deleteInventoryItem(item.id, activeActorCode) {
                                            onToast("Removed ${item.itemName}")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${item.itemName}", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    label = "In Stock: ${item.totalOwnQty} ${item.unit}",
                                    color = if (isLowStock) StatusCrimson else StatusEmerald,
                                    dotVisible = false
                                )
                                if (isLowStock) {
                                    StatusPill(
                                        label = "Low Stock (Min ${item.lowStockThreshold})",
                                        color = StatusCrimson,
                                        dotVisible = true
                                    )
                                } else if (item.lowStockThreshold > 0) {
                                    StatusPill(
                                        label = "Alert <= ${item.lowStockThreshold}",
                                        color = tokens.goldAccent,
                                        dotVisible = false
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isOwner) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                        Column {
                                            Text("Cost Price", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(item.purchaseCostPrice.toLong(), privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary)
                                        }
                                        Column {
                                            Text("Selling Rate", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(item.clientSellingRate.toLong(), privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                                        }
                                    }
                                } else {
                                    item.lastAuditDate?.let { last ->
                                        Text("Last Audit: ${formatStockFullDate(last)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    } ?: Spacer(Modifier.width(1.dp))
                                }

                                OutlinedButton(
                                    onClick = { consumableOutTarget = item },
                                    enabled = item.totalOwnQty > 0,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Outbox, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Issue / Use", color = StatusAmber, style = EventDeskTypography.labelLarge)
                                }
                            }

                            if (isOwner && item.lastAuditDate != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Last Audit: ${formatStockFullDate(item.lastAuditDate)}",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                        }
                    }
                }
            }

            StockHubTab.RATE_CHARTS -> {
                if (!isOwner) {
                    item {
                        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(24.dp))
                                Column {
                                    Text("Owner-Only Rate Charts", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                                    Text("Purchase costs, rental rates, selling rates, and damage penalties are restricted to the Owner workspace.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectableMiniChip(
                                label = "Reusable Rent & Fine",
                                selected = !showConsumableRateChart,
                                onClick = { showConsumableRateChart = false }
                            )
                            SelectableMiniChip(
                                label = "Disposable / Fuel Rates",
                                selected = showConsumableRateChart,
                                onClick = { showConsumableRateChart = true }
                            )
                        }
                    }

                    val chartItems = if (showConsumableRateChart) consumableItems else returnableItems
                    if (chartItems.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                                Text("No items in this rate chart yet.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                            }
                        }
                    }

                    items(chartItems, key = { "rate_${it.id}" }) { item ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Per ${item.unit}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                Surface(
                                    onClick = { quickRateTarget = item },
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.goldAccent.copy(alpha = 0.16f),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit rates for ${item.itemName}", tint = tokens.goldText, modifier = Modifier.size(14.dp))
                                        Text("Edit", style = EventDeskTypography.labelMedium, color = tokens.goldText)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (showConsumableRateChart) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Purchase Cost", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(item.purchaseCostPrice.toLong(), privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Selling Rate", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(item.clientSellingRate.toLong(), privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Margin", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        val margin = (item.clientSellingRate - item.purchaseCostPrice).toLong()
                                        CurrencyText(margin, privacyMasked, EventDeskTypography.labelLarge, if (margin >= 0) StatusEmerald else StatusCrimson)
                                    }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Rental Rate", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(item.defaultRentalRate, privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Vendor Fine", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(item.vendorPenaltyRate, privacyMasked, EventDeskTypography.labelLarge, StatusCrimson)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Damage Charge", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(item.clientRecoveryRate, privacyMasked, EventDeskTypography.labelLarge, StatusAmber)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StockHubTab.VENDORS -> {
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
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("add_vendor_button")
                        )
                    }
                }

                items(filteredVendors, key = { it.id }) { vendor ->
                    val scoreColor = when {
                        vendor.reliabilityScore >= 4.2 -> StatusEmerald
                        vendor.reliabilityScore >= 3.0 -> StatusAmber
                        else -> StatusCrimson
                    }
                    GlassCard(
                        cornerRadius = 18.dp,
                        goldBorder = vendor.isBackupVendor,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .clickable { onOpenVendorProfile(vendor.id) }
                            .testTag("vendor_card_${vendor.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vendor.vendorName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (isOwner) "${vendor.category} • Credit ${vendor.defaultCreditDays}d" else vendor.category,
                                    style = EventDeskTypography.labelSmall,
                                    color = StatusEmerald
                                )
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
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (vendor.isBackupVendor) {
                                StatusPill(
                                    label = "Backup Vendor",
                                    color = tokens.goldAccent,
                                    dotVisible = false
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = scoreColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = scoreColor, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", vendor.reliabilityScore)} • ${vendor.totalDealsCount} deals • ${vendor.totalFaultsCount} faults",
                                        style = EventDeskTypography.labelSmall,
                                        color = scoreColor
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Phone, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(vendor.phone.ifBlank { "No phone" }, style = EventDeskTypography.labelMedium, color = tokens.textPrimary)
                                if (vendor.address.isNotBlank()) {
                                    Text(" • ${vendor.address}", style = EventDeskTypography.labelSmall, color = tokens.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Profile", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (addItemDefaultType != null || editingItem != null) {
        InventoryItemEditorDialog(
            existing = editingItem,
            defaultStockType = addItemDefaultType ?: StockType.RETURNABLE_ASSET,
            isOwner = isOwner,
            onSave = { item ->
                viewModel.saveInventoryItem(item, activeActorCode) {
                    onToast("Saved ${item.itemName}")
                }
                addItemDefaultType = null
                editingItem = null
            },
            onDismiss = {
                addItemDefaultType = null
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

    if (showStockInDialog) {
        StockInPurchaseDialog(
            inventory = stockState.inventory,
            vendors = stockState.vendors,
            isOwner = isOwner,
            initialItemId = dialogInitialItemId,
            onSave = { itemId, qty, price, supplier, note ->
                viewModel.recordStockInPurchase(itemId, qty, price, supplier, note, activeActorCode) {
                    onToast("Stock In recorded (+$qty)")
                }
                showStockInDialog = false
            },
            onDismiss = { showStockInDialog = false }
        )
    }

    if (showAuditDialog) {
        PhysicalAuditDialog(
            inventory = stockState.inventory,
            initialItemId = dialogInitialItemId,
            onSave = { itemId, actualQty, note ->
                viewModel.recordPhysicalAudit(itemId, actualQty, note, activeActorCode) { variance ->
                    val msg = when {
                        variance < 0 -> "Audit saved • Shortage of ${kotlin.math.abs(variance)}"
                        variance > 0 -> "Audit saved • Found +$variance"
                        else -> "Audit matched system stock"
                    }
                    onToast(msg)
                }
                showAuditDialog = false
            },
            onDismiss = { showAuditDialog = false }
        )
    }

    consumableOutTarget?.let { target ->
        ConsumableOutDialog(
            item = target,
            events = allEvents,
            onSave = { qtyOut, eventId, note ->
                viewModel.logConsumableOut(target.id, qtyOut, eventId, note, activeActorCode) {
                    onToast("Deducted $qtyOut ${target.unit} of ${target.itemName}")
                }
                consumableOutTarget = null
            },
            onDismiss = { consumableOutTarget = null }
        )
    }

    if (isOwner) {
        quickRateTarget?.let { target ->
            QuickRateEditDialog(
                item = target,
                onSave = { updated ->
                    viewModel.saveInventoryItem(updated, activeActorCode) {
                        onToast("Updated rates for ${updated.itemName}")
                    }
                    quickRateTarget = null
                },
                onDismiss = { quickRateTarget = null }
            )
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            stockState = stockState,
            onDismiss = { showQrScanner = false },
            onViewItem = { item -> editingItem = item },
            onViewKit = { kit ->
                editingKit = kit
                showCreateKitDialog = true
            },
            onAddItemToChallan = { item, qty ->
                val targetEvent = allEvents.firstOrNull()
                if (targetEvent != null) {
                    val nowMs = System.currentTimeMillis()
                    val alloc = com.example.core.database.stock.EventStockAllocationEntity(
                        id = "",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = nowMs,
                        updatedBy = activeActorCode,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        eventId = targetEvent.id,
                        subEventId = null,
                        inventoryItemId = item.id,
                        itemName = item.itemName,
                        totalRequiredQty = qty,
                        ownAllocatedQty = qty.coerceAtMost(item.totalOwnQty),
                        rentedQty = (qty - item.totalOwnQty).coerceAtLeast(0),
                        vendorId = null,
                        vendorName = "",
                        dispatchDate = nowMs,
                        eventDate = nowMs,
                        returnDate = nowMs + AvailabilityEngine.ONE_DAY_MS,
                        cleaningBufferDays = 1,
                        agreedVendorRate = item.defaultRentalRate,
                        pricingBasis = com.example.feature.stock.domain.PricingBasis.PER_EVENT.name,
                        returnDeadline = nowMs + AvailabilityEngine.ONE_DAY_MS,
                        status = com.example.feature.stock.domain.AllocationStatus.PLANNED.name
                    )
                    viewModel.saveAllocation(alloc, activeActorCode) {
                        onToast("Added $qty ${item.unit} of ${item.itemName} to ${targetEvent.title}")
                    }
                } else {
                    onToast("Create an event first to dispatch ${item.itemName}")
                }
            },
            onAddKitToChallan = { kit ->
                val targetEvent = allEvents.firstOrNull()
                if (targetEvent != null) {
                    val kitItems = stockState.itemsForKit(kit.id)
                    val nowMs = System.currentTimeMillis()
                    kitItems.forEach { ki ->
                        val master = stockState.inventoryById(ki.stockItemId) ?: return@forEach
                        val qty = kotlin.math.ceil(ki.defaultQty).toInt().coerceAtLeast(1)
                        viewModel.saveAllocation(
                            com.example.core.database.stock.EventStockAllocationEntity(
                                id = "",
                                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                                updatedAt = nowMs,
                                updatedBy = activeActorCode,
                                syncStatus = SyncStatus.PENDING.name,
                                isDeleted = false,
                                eventId = targetEvent.id,
                                subEventId = null,
                                inventoryItemId = master.id,
                                itemName = master.itemName,
                                totalRequiredQty = qty,
                                ownAllocatedQty = qty.coerceAtMost(master.totalOwnQty),
                                rentedQty = (qty - master.totalOwnQty).coerceAtLeast(0),
                                vendorId = null,
                                vendorName = "",
                                dispatchDate = nowMs,
                                eventDate = nowMs,
                                returnDate = nowMs + AvailabilityEngine.ONE_DAY_MS,
                                cleaningBufferDays = 1,
                                agreedVendorRate = master.defaultRentalRate,
                                pricingBasis = com.example.feature.stock.domain.PricingBasis.PER_EVENT.name,
                                returnDeadline = nowMs + AvailabilityEngine.ONE_DAY_MS,
                                status = com.example.feature.stock.domain.AllocationStatus.PLANNED.name
                            ),
                            activeActorCode
                        )
                    }
                    onToast("Queued ${kit.name} (${kitItems.size} items) for ${targetEvent.title}")
                } else {
                    onToast("Create an event first to dispatch ${kit.name}")
                }
            },
            onLogRepairOrLost = { item ->
                dialogInitialItemId = item.id
                showAuditDialog = true
            }
        )
    }

    qrPreviewSpec?.let { spec ->
        QrPreviewDialog(
            spec = spec,
            businessName = businessName,
            onDismiss = { qrPreviewSpec = null },
            onToast = onToast
        )
    }

    if (showCreateKitDialog) {
        CreateEditKitDialog(
            existingKit = editingKit,
            stockState = stockState,
            actor = activeActorCode,
            onDismiss = {
                showCreateKitDialog = false
                editingKit = null
            },
            onSave = { kit, items ->
                viewModel.saveKitWithItems(kit, items, actor = activeActorCode) { saved ->
                    onToast("Saved kit: ${saved.name}")
                }
                showCreateKitDialog = false
                editingKit = null
            }
        )
    }
}

@Composable
private fun GodownDisabledCard(isOwner: Boolean, onOpenModuleStudio: () -> Unit) {
    val tokens = EventDeskTokens.current
    GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
        Text("Own Godown Stock is turned OFF", style = EventDeskTypography.titleLarge, color = StatusAmber)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Your catalog data is safely preserved. Re-enable Own Godown Stock in Business Settings whenever needed, or manage Vendors for 100% rented workflows.",
            style = EventDeskTypography.bodyMedium,
            color = tokens.textMuted
        )
        if (isOwner) {
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(text = "Open Business Settings", onClick = onOpenModuleStudio, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun InventoryItemEditorDialog(
    existing: InventoryMasterEntity?,
    defaultStockType: StockType,
    isOwner: Boolean,
    onSave: (InventoryMasterEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existing?.itemName ?: "") }
    var stockType by remember {
        mutableStateOf(
            runCatching { StockType.valueOf(existing?.stockType ?: defaultStockType.name) }
                .getOrDefault(defaultStockType)
        )
    }
    var trackingMode by remember {
        mutableStateOf(
            runCatching { TrackingMode.valueOf(existing?.trackingMode ?: TrackingMode.BULK_QUANTITY.name) }
                .getOrDefault(TrackingMode.BULK_QUANTITY)
        )
    }
    var category by remember {
        mutableStateOf(
            runCatching { StockCategory.valueOf(existing?.category ?: StockCategory.FURNITURE.name) }
                .getOrDefault(StockCategory.FURNITURE)
        )
    }
    var mode by remember {
        mutableStateOf(
            runCatching { OwnershipMode.valueOf(existing?.ownershipMode ?: OwnershipMode.HYBRID.name) }
                .getOrDefault(OwnershipMode.HYBRID)
        )
    }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var totalOwn by remember { mutableStateOf(existing?.totalOwnQty?.takeIf { it > 0 }?.toString() ?: "") }
    var repairQty by remember { mutableStateOf(existing?.underRepairQty?.takeIf { it > 0 }?.toString() ?: "") }
    var writtenOff by remember { mutableStateOf(existing?.writtenOffQty?.takeIf { it > 0 }?.toString() ?: "") }
    var lowStockThreshold by remember { mutableStateOf(existing?.lowStockThreshold?.takeIf { it > 0 }?.toString() ?: "") }
    var estimatedLife by remember { mutableStateOf(existing?.estimatedLifeEvents?.takeIf { it > 0 }?.toString() ?: "") }
    var rentRate by remember { mutableStateOf(existing?.defaultRentalRate?.takeIf { it > 0L }?.toString() ?: "") }
    var vendorPen by remember { mutableStateOf(existing?.vendorPenaltyRate?.takeIf { it > 0L }?.toString() ?: "") }
    var clientRec by remember { mutableStateOf(existing?.clientRecoveryRate?.takeIf { it > 0L }?.toString() ?: "") }
    var costPrice by remember {
        mutableStateOf(if ((existing?.purchaseCostPrice ?: 0.0) > 0.0) existing?.purchaseCostPrice?.toLong().toString() else "")
    }
    var sellingRate by remember {
        mutableStateOf(if ((existing?.clientSellingRate ?: 0.0) > 0.0) existing?.clientSellingRate?.toLong().toString() else "")
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showMoreDetails by remember { mutableStateOf(false) }

    val isConsumable = stockType == StockType.ONE_TIME_CONSUMABLE
    val isDecimalUnit = isDecimalStockUnit(unit)
    val parsedTotalOwn = parseStockQtyInput(totalOwn) ?: 0

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 700.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Stock Item" else "Edit Stock Item", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name *") },
                    placeholder = { Text(if (isConsumable) "e.g., Diesel (Generator)" else "e.g., Banquet Chair") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                EventDeskDropdownField(
                    label = "Item Type",
                    selectedText = stockType.label,
                    options = StockType.entries,
                    optionLabel = { it.label },
                    onSelect = { stockType = it },
                    testTag = "inventory_stock_type_dropdown"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventDeskDropdownField(
                        label = "Category",
                        selectedText = category.label,
                        options = StockCategory.entries,
                        optionLabel = { it.label },
                        onSelect = { category = it },
                        modifier = Modifier.weight(1.3f),
                        testTag = "inventory_category_dropdown"
                    )
                    EventDeskDropdownField(
                        label = "Unit",
                        selectedText = unit,
                        options = STOCK_UNITS,
                        optionLabel = { it },
                        onSelect = { unit = it },
                        modifier = Modifier.weight(0.7f),
                        testTag = "inventory_unit_dropdown"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalOwn,
                        onValueChange = { totalOwn = if (isDecimalUnit) filterDecimalInput(it) else it.filter(Char::isDigit) },
                        label = { Text(if (isConsumable) "In Stock Qty" else "Total Own Qty") },
                        placeholder = { Text(if (isDecimalUnit) "e.g., 2.5" else "e.g., 50") },
                        supportingText = if (totalOwn.contains(".") && parsedTotalOwn > 0) {
                            { Text("Saved as $parsedTotalOwn $unit", color = tokens.textMuted) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = if (isDecimalUnit) KeyboardType.Decimal else KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    if (isOwner) {
                        if (isConsumable) {
                            OutlinedTextField(
                                value = costPrice,
                                onValueChange = { costPrice = filterDecimalInput(it) },
                                label = { Text("Cost Price ₹") },
                                placeholder = { Text("e.g., 95") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            OutlinedTextField(
                                value = rentRate,
                                onValueChange = { rentRate = it.filter(Char::isDigit) },
                                label = { Text("Rent Rate ₹") },
                                placeholder = { Text("e.g., 150") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                MoreDetailsSection(
                    expanded = showMoreDetails,
                    onToggle = { showMoreDetails = !showMoreDetails },
                    testTag = "inventory_more_details_toggle"
                ) {
                    if (!isConsumable) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(OwnershipMode.entries) { m ->
                                SelectableMiniChip(label = m.label, selected = mode == m, onClick = { mode = m })
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EventDeskDropdownField(
                                label = "Tracking Mode",
                                selectedText = trackingMode.label,
                                options = TrackingMode.entries,
                                optionLabel = { it.label },
                                onSelect = { trackingMode = it },
                                modifier = Modifier.weight(1.2f),
                                testTag = "inventory_tracking_mode_dropdown"
                            )
                            if (trackingMode == TrackingMode.BULK_QUANTITY) {
                                OutlinedTextField(
                                    value = estimatedLife,
                                    onValueChange = { estimatedLife = it.filter(Char::isDigit) },
                                    label = { Text("Approx. Life") },
                                    placeholder = { Text("e.g., 50") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = repairQty,
                                onValueChange = { repairQty = it.filter(Char::isDigit) },
                                label = { Text("Repair Qty") },
                                placeholder = { Text("e.g., 2") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = writtenOff,
                                onValueChange = { writtenOff = it.filter(Char::isDigit) },
                                label = { Text("Lost Qty") },
                                placeholder = { Text("e.g., 1") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = lowStockThreshold,
                            onValueChange = { lowStockThreshold = if (isDecimalUnit) filterDecimalInput(it) else it.filter(Char::isDigit) },
                            label = { Text("Low Alert Qty ($unit)") },
                            placeholder = { Text("e.g., 10") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = if (isDecimalUnit) KeyboardType.Decimal else KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Owner-only secondary rates
                    if (isOwner) {
                        if (isConsumable) {
                            OutlinedTextField(
                                value = sellingRate,
                                onValueChange = { sellingRate = filterDecimalInput(it) },
                                label = { Text("Selling Rate ₹") },
                                placeholder = { Text("e.g., 120") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = vendorPen,
                                    onValueChange = { vendorPen = it.filter(Char::isDigit) },
                                    label = { Text("Vendor Fine ₹") },
                                    placeholder = { Text("e.g., 300") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = clientRec,
                                    onValueChange = { clientRec = it.filter(Char::isDigit) },
                                    label = { Text("Damage Charge ₹") },
                                    placeholder = { Text("e.g., 500") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Spec") },
                        placeholder = { Text("Size, color, or godown rack...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = "Save Item",
                primaryEnabled = name.isNotBlank(),
                onPrimary = {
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
                            ownershipMode = if (isConsumable) OwnershipMode.OWN_ONLY.name else mode.name,
                            totalOwnQty = parsedTotalOwn,
                            underRepairQty = if (isConsumable) 0 else (repairQty.toIntOrNull() ?: 0),
                            writtenOffQty = if (isConsumable) 0 else (writtenOff.toIntOrNull() ?: 0),
                            defaultRentalRate = if (isOwner && !isConsumable) rentRate.toLongOrNull() ?: 0L else (existing?.defaultRentalRate ?: 0L),
                            vendorPenaltyRate = if (isOwner && !isConsumable) vendorPen.toLongOrNull() ?: 0L else (existing?.vendorPenaltyRate ?: 0L),
                            clientRecoveryRate = if (isOwner && !isConsumable) clientRec.toLongOrNull() ?: 0L else (existing?.clientRecoveryRate ?: 0L),
                            unit = unit.trim().ifBlank { "pcs" },
                            notes = notes.trim(),
                            stockType = stockType.name,
                            purchaseCostPrice = if (isOwner && isConsumable) costPrice.toDoubleOrNull() ?: 0.0 else (existing?.purchaseCostPrice ?: 0.0),
                            clientSellingRate = if (isOwner && isConsumable) sellingRate.toDoubleOrNull() ?: 0.0 else (existing?.clientSellingRate ?: 0.0),
                            lowStockThreshold = if (isConsumable) (parseStockQtyInput(lowStockThreshold) ?: 0) else 0,
                            trackingMode = if (isConsumable) TrackingMode.BULK_QUANTITY.name else trackingMode.name,
                            totalEventsUsed = existing?.totalEventsUsed ?: 0,
                            cumulativeDispatchedQty = existing?.cumulativeDispatchedQty ?: 0,
                            estimatedLifeEvents = if (!isConsumable && trackingMode == TrackingMode.BULK_QUANTITY) estimatedLife.toIntOrNull() ?: 0 else 0,
                            totalRevenueEarned = existing?.totalRevenueEarned ?: 0.0,
                            lastAuditDate = existing?.lastAuditDate
                        )
                    )
                },
                onCancel = onDismiss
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
    var creditDays by remember { mutableStateOf(existing?.defaultCreditDays?.takeIf { it > 0 }?.toString() ?: "") }
    var isBackup by remember { mutableStateOf(existing?.isBackupVendor ?: false) }
    var backupForCategory by remember { mutableStateOf(existing?.backupForCategory ?: category) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showMoreDetails by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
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
                Text(if (existing == null) "Add Vendor" else "Edit Vendor", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Vendor Name *") },
                    placeholder = { Text("e.g., Das Tent House") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    placeholder = { Text("e.g., 98300XXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                EventDeskDropdownField(
                    label = "Service Category",
                    selectedText = category,
                    options = VENDOR_CATEGORIES,
                    optionLabel = { it },
                    onSelect = { category = it },
                    testTag = "vendor_category_dropdown"
                )

                MoreDetailsSection(
                    expanded = showMoreDetails,
                    onToggle = { showMoreDetails = !showMoreDetails },
                    testTag = "vendor_more_details_toggle"
                ) {
                    OutlinedTextField(
                        value = creditDays,
                        onValueChange = { creditDays = it.filter(Char::isDigit) },
                        label = { Text("Credit Days") },
                        placeholder = { Text("e.g., 7") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address / Area") },
                        placeholder = { Text("e.g., Park Circus, Kolkata") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.glassFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mark as Backup Vendor", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("Emergency standby option if main vendor delays", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            Switch(checked = isBackup, onCheckedChange = { isBackup = it })
                        }
                    }

                    if (isBackup) {
                        EventDeskDropdownField(
                            label = "Backup For Category",
                            selectedText = backupForCategory,
                            options = VENDOR_CATEGORIES,
                            optionLabel = { it },
                            onSelect = { backupForCategory = it },
                            testTag = "vendor_backup_category_dropdown"
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        placeholder = { Text("Rate terms, delivery hours...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = "Save Vendor",
                primaryEnabled = name.isNotBlank(),
                onPrimary = {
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
                            defaultCreditDays = creditDays.toIntOrNull() ?: 7,
                            isBackupVendor = isBackup,
                            backupForCategory = if (isBackup) backupForCategory else null,
                            reliabilityScore = existing?.reliabilityScore ?: 5.0,
                            totalDealsCount = existing?.totalDealsCount ?: 0,
                            totalFaultsCount = existing?.totalFaultsCount ?: 0
                        )
                    )
                },
                onCancel = onDismiss
            )
        }
    }
}
