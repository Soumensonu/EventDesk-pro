package com.example.feature.stock.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.feature.stock.qr.QrScannerDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EventDeskDropdownField
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.database.proof.ProofPhotoEntity
import com.example.core.database.stock.ChallanEntity
import com.example.core.database.stock.ChallanItemEntity
import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.VendorEntity
import com.example.core.db.SeedData
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.ChallanPdfGenerator
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import com.example.feature.stock.domain.AllocationStatus
import com.example.feature.stock.domain.AvailabilityEngine
import com.example.feature.stock.domain.ChallanType
import com.example.feature.stock.domain.OwnershipMode
import com.example.feature.stock.domain.PricingBasis
import com.example.feature.stock.domain.formatStockDate
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AddEditAllocationDialog(
    event: EventRecord,
    stockState: StockDataState,
    allEvents: List<EventRecord>,
    ownGodownGloballyEnabled: Boolean,
    cleaningBufferEnabled: Boolean,
    isOwner: Boolean,
    privacyMasked: Boolean,
    existingAllocation: EventStockAllocationEntity? = null,
    onSave: (EventStockAllocationEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val now = remember { System.currentTimeMillis() }
    val eventNamesById = remember(allEvents) { allEvents.associate { it.id to it.title } }
    val selectableInventory = remember(stockState.inventory, ownGodownGloballyEnabled) {
        if (ownGodownGloballyEnabled) stockState.inventory
        else stockState.inventory.filter { it.ownershipMode != OwnershipMode.OWN_ONLY.name }
    }

    var selectedItem by remember(existingAllocation, selectableInventory) {
        mutableStateOf(
            selectableInventory.firstOrNull { it.id == existingAllocation?.inventoryItemId }
                ?: selectableInventory.firstOrNull()
        )
    }
    var itemMenuExpanded by remember { mutableStateOf(false) }
    var reqQtyText by remember(existingAllocation) {
        mutableStateOf((existingAllocation?.totalRequiredQty ?: 100).toString())
    }
    var dispatchOffsetDays by remember { mutableIntStateOf(0) }
    var durationDays by remember { mutableIntStateOf(2) }
    var bufferDays by remember(existingAllocation) {
        mutableIntStateOf(existingAllocation?.cleaningBufferDays ?: 1)
    }
    var selectedVendor by remember(existingAllocation, stockState.vendors) {
        mutableStateOf(stockState.vendors.firstOrNull { it.id == existingAllocation?.vendorId })
    }
    var vendorMenuExpanded by remember { mutableStateOf(false) }
    var agreedRateText by remember(existingAllocation, selectedItem) {
        mutableStateOf(
            (existingAllocation?.agreedVendorRate ?: selectedItem?.defaultRentalRate ?: 0L).toString()
        )
    }
    var pricingBasis by remember(existingAllocation) {
        mutableStateOf(
            runCatching { PricingBasis.valueOf(existingAllocation?.pricingBasis ?: PricingBasis.PER_EVENT.name) }
                .getOrDefault(PricingBasis.PER_EVENT)
        )
    }

    val dispatchDate = existingAllocation?.dispatchDate ?: (now + dispatchOffsetDays * AvailabilityEngine.ONE_DAY_MS)
    val returnDate = existingAllocation?.returnDate ?: (dispatchDate + durationDays * AvailabilityEngine.ONE_DAY_MS)
    val reqQty = reqQtyText.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val availability = selectedItem?.let { item ->
        AvailabilityEngine.checkAvailability(
            item = item,
            requestedQty = reqQty,
            dispatchDate = dispatchDate,
            returnDate = returnDate,
            cleaningBufferDays = bufferDays,
            allAllocations = stockState.allocations,
            eventNamesById = eventNamesById,
            excludeAllocationId = existingAllocation?.id,
            cleaningBufferEnabled = cleaningBufferEnabled
        )
    }

    val ownAlloc = if (ownGodownGloballyEnabled) (availability?.recommendedOwnAlloc ?: 0) else 0
    val rentedAlloc = (reqQty - ownAlloc).coerceAtLeast(0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 680.dp)
                .testTag("add_allocation_dialog"),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existingAllocation == null) "Allocate Stock" else "Edit Allocation",
                    style = EventDeskTypography.headlineLarge,
                    color = tokens.goldText
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Inventory item selector
                EventDeskDropdownField(
                    label = "Inventory Item",
                    selectedText = selectedItem?.let { "${it.itemName} (${it.unit})" } ?: "Select item",
                    options = selectableInventory,
                    optionLabel = { item ->
                        "${item.itemName} • Own ${item.totalOwnQty} ${item.unit}" +
                            if (item.underRepairQty > 0) " (${item.underRepairQty} repair)" else ""
                    },
                    onSelect = { item ->
                        selectedItem = item
                        agreedRateText = item.defaultRentalRate.toString()
                    }
                )

                // Required Qty + Buffer
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reqQtyText,
                        onValueChange = { reqQtyText = it.filter(Char::isDigit) },
                        label = { Text("Required Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("alloc_qty_input")
                    )
                    OutlinedTextField(
                        value = bufferDays.toString(),
                        onValueChange = { bufferDays = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 7) ?: 0 },
                        label = { Text("Buffer Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                if (existingAllocation == null) {
                    Text("Dispatch Window", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0 to "Today", 1 to "+1 Day", 2 to "+2 Days", 5 to "+5 Days")) { (offset, label) ->
                            SelectableMiniChip(
                                label = label,
                                selected = dispatchOffsetDays == offset,
                                onClick = { dispatchOffsetDays = offset }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "1d", 2 to "2d", 3 to "3d", 5 to "5d").forEach { (dur, label) ->
                            SelectableMiniChip(
                                label = "Hold $label",
                                selected = durationDays == dur,
                                onClick = { durationDays = dur }
                            )
                        }
                    }
                }
                Text(
                    text = "Window: ${formatStockDate(dispatchDate)} → ${formatStockDate(returnDate)}" +
                        if (cleaningBufferEnabled && bufferDays > 0) " (+${bufferDays}d cleaning)" else "",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )

                // Live Availability & Double-Booking Radar Banner
                if (availability != null) {
                    val hasClash = availability.hasClash
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (hasClash) StatusCrimson.copy(alpha = 0.14f) else StatusEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (hasClash) StatusCrimson.copy(alpha = 0.5f) else StatusEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (hasClash) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (hasClash) StatusCrimson else StatusEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (hasClash) "Double-Booking Clash Detected" else "Auto Shortage-to-Rent Split Ready",
                                    style = EventDeskTypography.labelLarge,
                                    color = if (hasClash) StatusCrimson else StatusEmerald
                                )
                            }
                            if (ownGodownGloballyEnabled) {
                                val lostPart = if (availability.writtenOffQty > 0) " • Lost ${availability.writtenOffQty}" else ""
                                Text(
                                    text = "Own Usable Free: ${availability.availableOwnQty} (Total ${availability.totalOwnQty} • Repair ${availability.underRepairQty}$lostPart • Booked ${availability.bookedByOthersQty})",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textPrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (ownGodownGloballyEnabled) {
                                    StatusPill(label = "Own: $ownAlloc", color = StatusEmerald, dotVisible = false)
                                }
                                StatusPill(label = "Rent: $rentedAlloc", color = if (rentedAlloc > 0) StatusAmber else tokens.textMuted, dotVisible = false)
                            }
                            if (hasClash) {
                                availability.clashes.forEach { clash ->
                                    Text(
                                        text = "• ${clash.conflictingEventName}: ${clash.conflictingQty} booked (${clash.blockWindowLabel})",
                                        style = EventDeskTypography.labelSmall,
                                        color = StatusCrimson
                                    )
                                }
                            }
                        }
                    }
                }

                // Vendor assignment when rented qty > 0
                if (rentedAlloc > 0) {
                    Text("Vendor Assignment (Shortage / Rented)", style = EventDeskTypography.labelMedium, color = tokens.goldText)
                    EventDeskDropdownField(
                        label = "Rental Vendor",
                        selectedText = selectedVendor?.vendorName ?: "Unassigned (Assign later)",
                        options = listOf<VendorEntity?>(null) + stockState.vendors,
                        optionLabel = { vendor ->
                            vendor?.let { "${it.vendorName} • ${it.category}" } ?: "Leave Unassigned"
                        },
                        onSelect = { vendor -> selectedVendor = vendor }
                    )

                    if (isOwner) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = if (privacyMasked) "" else agreedRateText,
                                onValueChange = { agreedRateText = it.filter(Char::isDigit) },
                                placeholder = { if (privacyMasked) Text("••••") },
                                label = { Text("Vendor Rate (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pricing Basis", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PricingBasis.entries.forEach { basis ->
                                        SelectableMiniChip(
                                            label = if (basis == PricingBasis.PER_DAY) "/Day" else "/Evt",
                                            selected = pricingBasis == basis,
                                            onClick = { pricingBasis = basis }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GoldPrimaryButton(
                text = if (existingAllocation == null) "Save Stock Allocation" else "Update Allocation",
                enabled = selectedItem != null && reqQty > 0,
                onClick = {
                    val item = selectedItem ?: return@GoldPrimaryButton
                    val agreed = if (isOwner) agreedRateText.toLongOrNull() ?: item.defaultRentalRate else (existingAllocation?.agreedVendorRate ?: item.defaultRentalRate)
                    onSave(
                        EventStockAllocationEntity(
                            id = existingAllocation?.id ?: "",
                            workspaceId = existingAllocation?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existingAllocation?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            eventId = event.id,
                            subEventId = existingAllocation?.subEventId,
                            inventoryItemId = item.id,
                            itemName = item.itemName,
                            totalRequiredQty = reqQty,
                            ownAllocatedQty = ownAlloc,
                            rentedQty = rentedAlloc,
                            vendorId = if (rentedAlloc > 0) selectedVendor?.id else null,
                            vendorName = if (rentedAlloc > 0) (selectedVendor?.vendorName ?: "") else "",
                            dispatchDate = dispatchDate,
                            eventDate = dispatchDate + AvailabilityEngine.ONE_DAY_MS,
                            returnDate = returnDate,
                            cleaningBufferDays = bufferDays,
                            agreedVendorRate = if (rentedAlloc > 0) agreed else 0L,
                            pricingBasis = pricingBasis.name,
                            returnDeadline = returnDate + 6 * 60 * 60 * 1000L,
                            status = existingAllocation?.status ?: AllocationStatus.PLANNED.name
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_allocation_button")
            )
        }
    }
}

@Composable
fun AssignVendorDialog(
    allocation: EventStockAllocationEntity,
    vendors: List<VendorEntity>,
    isOwner: Boolean,
    privacyMasked: Boolean,
    defaultRate: Long,
    onAssign: (vendorId: String, vendorName: String, agreedRate: Long, returnDeadlineMs: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var selectedVendor by remember { mutableStateOf(vendors.firstOrNull { it.id == allocation.vendorId } ?: vendors.firstOrNull()) }
    var rateText by remember { mutableStateOf((if (allocation.agreedVendorRate > 0) allocation.agreedVendorRate else defaultRate).toString()) }
    var deadlineHours by remember { mutableLongStateOf(24L) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.testTag("assign_vendor_dialog")
        ) {
            Text("Assign Rental Vendor", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
            Text(
                "${allocation.itemName} • Rent Qty: ${allocation.rentedQty}",
                style = EventDeskTypography.labelMedium,
                color = tokens.textMuted
            )
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(vendors, key = { it.id }) { vendor ->
                    val chosen = selectedVendor?.id == vendor.id
                    Surface(
                        onClick = { selectedVendor = vendor },
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) tokens.goldAccent.copy(alpha = 0.18f) else tokens.chipFill,
                        border = BorderStroke(1.dp, if (chosen) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (chosen) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (chosen) tokens.goldText else tokens.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vendor.vendorName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("${vendor.category} • ${vendor.phone}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                        }
                    }
                }
            }

            if (isOwner) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = if (privacyMasked) "" else rateText,
                    onValueChange = { rateText = it.filter(Char::isDigit) },
                    placeholder = { if (privacyMasked) Text("••••") },
                    label = { Text("Agreed Vendor Rate (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(10.dp))
            Text("Return Deadline From Now", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4L to "+4h", 12L to "+12h", 24L to "+1d", 48L to "+2d").forEach { (h, label) ->
                    SelectableMiniChip(label = label, selected = deadlineHours == h, onClick = { deadlineHours = h })
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                    Text("Cancel")
                }
                GoldPrimaryButton(
                    text = "Assign",
                    enabled = selectedVendor != null,
                    onClick = {
                        val v = selectedVendor ?: return@GoldPrimaryButton
                        val deadline = System.currentTimeMillis() + deadlineHours * 3600_000L
                        val rate = if (isOwner) (rateText.toLongOrNull() ?: defaultRate) else allocation.agreedVendorRate
                        onAssign(v.id, v.vendorName, rate, deadline)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CreateChallanDialog(
    eventId: String,
    allocations: List<EventStockAllocationEntity>,
    vendors: List<VendorEntity>,
    ownGodownGloballyEnabled: Boolean,
    defaultSupervisor: String,
    defectPhotoPromptEnabled: Boolean,
    stockState: StockDataState? = null,
    onCreate: (
        type: ChallanType,
        vendorId: String?,
        vendorName: String,
        vehicleNumber: String,
        driverPhone: String,
        supervisorName: String,
        returnDeadline: Long?,
        notes: String,
        proofPhotoUri: String?,
        items: List<ChallanItemEntity>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val allowedTypes = remember(ownGodownGloballyEnabled) {
        if (ownGodownGloballyEnabled) ChallanType.entries
        else listOf(ChallanType.VENDOR_IN, ChallanType.VENDOR_RETURN)
    }

    var selectedType by remember(allowedTypes) { mutableStateOf(allowedTypes.first()) }
    var selectedVendor by remember { mutableStateOf(vendors.firstOrNull()) }
    var vendorMenuOpen by remember { mutableStateOf(false) }
    var vehicleNumber by remember { mutableStateOf("") }
    var driverPhone by remember { mutableStateOf("") }
    var supervisorName by remember { mutableStateOf(defaultSupervisor) }
    var notes by remember { mutableStateOf("") }
    var proofPhotoUri by remember { mutableStateOf<String?>(null) }

    var showKitMenu by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }

    val selectedAllocIds = remember { mutableStateMapOf<String, Boolean>() }
    val customQtyMap = remember { mutableStateMapOf<String, String>() }
    // Extra items added straight from Kits or QR scans (inventoryItemId -> (itemName, qtyText))
    val extraQtyMap = remember { mutableStateMapOf<String, String>() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) proofPhotoUri = uri.toString()
    }

    val relevantAllocations = allocations.filter { alloc ->
        if (selectedType.isOwn) alloc.ownAllocatedQty > 0 else alloc.rentedQty > 0
    }.ifEmpty { allocations }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 700.dp)
                .testTag("create_challan_dialog"),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New 4-Way Challan", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allowedTypes) { t ->
                        SelectableMiniChip(
                            label = t.badge,
                            selected = selectedType == t,
                            onClick = { selectedType = t }
                        )
                    }
                }

                if (!selectedType.isOwn) {
                    EventDeskDropdownField(
                        label = "Vendor",
                        selectedText = selectedVendor?.vendorName ?: "Select vendor",
                        options = vendors,
                        optionLabel = { v -> "${v.vendorName} (${v.category})" },
                        onSelect = { v -> selectedVendor = v }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vehicleNumber,
                        onValueChange = { vehicleNumber = it.uppercase() },
                        label = { Text("Vehicle No") },
                        placeholder = { Text("WB-02-AB-1234") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = driverPhone,
                        onValueChange = { driverPhone = it },
                        label = { Text("Driver Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = supervisorName,
                    onValueChange = { supervisorName = it },
                    label = { Text("Supervisor / Gate Checker") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (defectPhotoPromptEnabled) "Pre-Existing Defects / Gate Notes" else "Challan Notes") },
                    placeholder = { Text("e.g., 2 chairs minor scratch before loading") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Zero-permission Photo Picker for gate proof / pre-existing defects
                Surface(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (proofPhotoUri != null) StatusEmerald.copy(alpha = 0.14f) else tokens.chipFill,
                    border = BorderStroke(
                        1.dp,
                        if (proofPhotoUri != null) StatusEmerald else if (defectPhotoPromptEnabled) StatusAmber.copy(alpha = 0.6f) else tokens.subtleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Attach proof photo",
                            tint = if (proofPhotoUri != null) StatusEmerald else if (defectPhotoPromptEnabled) StatusAmber else tokens.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                proofPhotoUri != null -> "Gate Proof Photo Attached ✓"
                                defectPhotoPromptEnabled -> "Recommended: Attach Pre-Existing Defect Photo"
                                else -> "Attach Gate / Vehicle Photo (Optional)"
                            },
                            style = EventDeskTypography.labelMedium,
                            color = if (proofPhotoUri != null) StatusEmerald else tokens.textPrimary
                        )
                    }
                }

                // 1-Tap Kit Dispatch & QR Scan Row
                if (stockState != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showKitMenu = true },
                                enabled = stockState.kits.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("challan_add_kit_button")
                            ) {
                                Icon(Icons.Rounded.Layers, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("+ Add Kit", color = tokens.goldText, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            DropdownMenu(
                                expanded = showKitMenu,
                                onDismissRequest = { showKitMenu = false }
                            ) {
                                stockState.kits.forEach { kit ->
                                    val kItems = stockState.itemsForKit(kit.id)
                                    DropdownMenuItem(
                                        text = { Text("${kit.name} (${kItems.size} items)") },
                                        onClick = {
                                            kItems.forEach { ki ->
                                                val q = kotlin.math.ceil(ki.defaultQty).toInt().coerceAtLeast(1)
                                                val matchingAlloc = relevantAllocations.firstOrNull { it.inventoryItemId == ki.stockItemId }
                                                if (matchingAlloc != null) {
                                                    selectedAllocIds[matchingAlloc.id] = true
                                                    val cur = customQtyMap[matchingAlloc.id]?.toIntOrNull() ?: 0
                                                    customQtyMap[matchingAlloc.id] = (cur + q).toString()
                                                } else {
                                                    val cur = extraQtyMap[ki.stockItemId]?.toIntOrNull() ?: 0
                                                    extraQtyMap[ki.stockItemId] = (cur + q).toString()
                                                }
                                            }
                                            showKitMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showQrScanner = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("challan_scan_qr_button")
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Scan QR", color = tokens.goldText, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }

                // Extra items expanded from Kits or QR scans
                if (extraQtyMap.isNotEmpty() && stockState != null) {
                    Text("Added via Kit / QR (${extraQtyMap.size})", style = EventDeskTypography.labelMedium, color = StatusEmerald)
                    extraQtyMap.keys.toList().forEach { invId ->
                        val master = stockState.inventoryById(invId) ?: return@forEach
                        val qtyStr = extraQtyMap[invId] ?: "1"
                        val qtyNum = qtyStr.toIntOrNull() ?: 0
                        val avail = (master.totalOwnQty - master.underRepairQty - master.writtenOffQty).coerceAtLeast(0)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (selectedType.isOwn && qtyNum > avail) StatusAmber else StatusEmerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(master.itemName, style = EventDeskTypography.titleSmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Avail: $avail ${master.unit}" + if (selectedType.isOwn && qtyNum > avail) " • Shortage!" else "",
                                        style = EventDeskTypography.labelSmall,
                                        color = if (selectedType.isOwn && qtyNum > avail) StatusAmber else tokens.textMuted
                                    )
                                }
                                OutlinedTextField(
                                    value = qtyStr,
                                    onValueChange = { extraQtyMap[invId] = it.filter(Char::isDigit).take(5) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(74.dp)
                                )
                                IconButton(onClick = { extraQtyMap.remove(invId) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove item", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Text("Select Items for Challan", style = EventDeskTypography.labelMedium, color = tokens.goldText)
                relevantAllocations.forEach { alloc ->
                    val defaultQty = if (selectedType.isOwn) alloc.ownAllocatedQty.coerceAtLeast(1) else alloc.rentedQty.coerceAtLeast(1)
                    val checked = selectedAllocIds[alloc.id] ?: false
                    val qtyText = customQtyMap[alloc.id] ?: defaultQty.toString()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (checked) tokens.goldAccent.copy(alpha = 0.12f) else tokens.chipFill,
                        border = BorderStroke(1.dp, if (checked) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .clickable { selectedAllocIds[alloc.id] = !checked },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selectedAllocIds[alloc.id] = it }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alloc.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Own: ${alloc.ownAllocatedQty} • Rent: ${alloc.rentedQty}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            if (checked) {
                                OutlinedTextField(
                                    value = qtyText,
                                    onValueChange = { customQtyMap[alloc.id] = it.filter(Char::isDigit) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(74.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            val allocPickedItems = relevantAllocations.filter { selectedAllocIds[it.id] == true }.map { alloc ->
                val defaultQty = if (selectedType.isOwn) alloc.ownAllocatedQty.coerceAtLeast(1) else alloc.rentedQty.coerceAtLeast(1)
                val qty = (customQtyMap[alloc.id]?.toIntOrNull() ?: defaultQty).coerceAtLeast(1)
                ChallanItemEntity(
                    id = "",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = System.currentTimeMillis(),
                    updatedBy = "",
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    challanId = "",
                    allocationId = alloc.id,
                    inventoryItemId = alloc.inventoryItemId,
                    itemName = alloc.itemName,
                    expectedQty = qty,
                    goodQty = if (selectedType == ChallanType.VENDOR_IN) qty else 0,
                    damagedQty = 0,
                    missingQty = 0,
                    preExistingDefectNote = "",
                    damagePhotoUri = null,
                    vendorPenaltyAmount = 0L,
                    clientRecoveryAmount = 0L,
                    settlementStatus = "PENDING"
                )
            }
            val extraPickedItems = if (stockState != null) {
                extraQtyMap.entries.mapNotNull { (invId, qtyStr) ->
                    val master = stockState.inventoryById(invId) ?: return@mapNotNull null
                    val qty = (qtyStr.toIntOrNull() ?: 0).takeIf { it > 0 } ?: return@mapNotNull null
                    ChallanItemEntity(
                        id = "",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = "",
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        challanId = "",
                        allocationId = null,
                        inventoryItemId = master.id,
                        itemName = master.itemName,
                        expectedQty = qty,
                        goodQty = if (selectedType == ChallanType.VENDOR_IN) qty else 0,
                        damagedQty = 0,
                        missingQty = 0,
                        preExistingDefectNote = "",
                        damagePhotoUri = null,
                        vendorPenaltyAmount = 0L,
                        clientRecoveryAmount = 0L,
                        settlementStatus = "PENDING"
                    )
                }
            } else emptyList()
            val pickedItems = allocPickedItems + extraPickedItems

            GoldPrimaryButton(
                text = "Generate ${selectedType.badge} Challan",
                enabled = pickedItems.isNotEmpty(),
                onClick = {
                    val deadline = if (selectedType.isOutgoing || selectedType == ChallanType.VENDOR_IN) {
                        System.currentTimeMillis() + AvailabilityEngine.ONE_DAY_MS
                    } else null
                    onCreate(
                        selectedType,
                        if (selectedType.isOwn) null else selectedVendor?.id,
                        if (selectedType.isOwn) "Own Godown" else (selectedVendor?.vendorName ?: "Vendor"),
                        vehicleNumber,
                        driverPhone,
                        supervisorName,
                        deadline,
                        notes,
                        proofPhotoUri,
                        pickedItems
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_challan_button")
            )
        }
    }

    if (showQrScanner && stockState != null) {
        QrScannerDialog(
            stockState = stockState,
            title = "Scan Item or Kit for Challan",
            pickerMode = true,
            onDismiss = { showQrScanner = false },
            onAddItemToChallan = { item, qty ->
                val matchingAlloc = relevantAllocations.firstOrNull { it.inventoryItemId == item.id }
                if (matchingAlloc != null) {
                    selectedAllocIds[matchingAlloc.id] = true
                    val cur = customQtyMap[matchingAlloc.id]?.toIntOrNull() ?: 0
                    customQtyMap[matchingAlloc.id] = (cur + qty).toString()
                } else {
                    val cur = extraQtyMap[item.id]?.toIntOrNull() ?: 0
                    extraQtyMap[item.id] = (cur + qty).toString()
                }
            },
            onAddKitToChallan = { kit ->
                stockState.itemsForKit(kit.id).forEach { ki ->
                    val q = kotlin.math.ceil(ki.defaultQty).toInt().coerceAtLeast(1)
                    val matchingAlloc = relevantAllocations.firstOrNull { it.inventoryItemId == ki.stockItemId }
                    if (matchingAlloc != null) {
                        selectedAllocIds[matchingAlloc.id] = true
                        val cur = customQtyMap[matchingAlloc.id]?.toIntOrNull() ?: 0
                        customQtyMap[matchingAlloc.id] = (cur + q).toString()
                    } else {
                        val cur = extraQtyMap[ki.stockItemId]?.toIntOrNull() ?: 0
                        extraQtyMap[ki.stockItemId] = (cur + q).toString()
                    }
                }
            }
        )
    }
}

@Composable
fun MatchReturnDamageDialog(
    challan: ChallanEntity,
    item: ChallanItemEntity,
    masterItem: InventoryMasterEntity?,
    autoClientRecoveryDefault: Boolean,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onSave: (
        goodQty: Int,
        damagedQty: Int,
        missingQty: Int,
        defectNote: String,
        damagePhotoUri: String?,
        applyClientRecovery: Boolean,
        writeOffMissingOwn: Boolean
    ) -> Unit,
    onDismiss: () -> Unit,
    onOpenSignAndProof: (() -> Unit)? = null
) {
    val tokens = EventDeskTokens.current
    val isOwn = runCatching { ChallanType.valueOf(challan.challanType).isOwn }.getOrDefault(false)

    var goodText by remember { mutableStateOf(item.goodQty.toString()) }
    var damagedText by remember { mutableStateOf(item.damagedQty.toString()) }
    var missingText by remember { mutableStateOf(item.missingQty.toString()) }
    var defectNote by remember { mutableStateOf(item.preExistingDefectNote) }
    var damagePhotoUri by remember { mutableStateOf(item.damagePhotoUri) }
    var applyClientRecovery by remember { mutableStateOf(autoClientRecoveryDefault || item.clientRecoveryAmount > 0L) }
    var writeOffMissingOwn by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) damagePhotoUri = uri.toString()
    }

    val good = goodText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val damaged = damagedText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val missing = missingText.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val previewVendorPenalty = if (!isOwn) AvailabilityEngine.calculateVendorPenalty(damaged, missing, masterItem) else 0L
    val previewClientRecovery = if (applyClientRecovery) AvailabilityEngine.calculateClientRecovery(damaged, missing, masterItem) else 0L

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.testTag("match_return_dialog")
        ) {
            Text("Match Return & Damage", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
            Text(
                "${item.itemName} • Expected: ${item.expectedQty}",
                style = EventDeskTypography.labelMedium,
                color = tokens.textMuted
            )
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goodText,
                        onValueChange = { goodText = it.filter(Char::isDigit) },
                        label = { Text("Good") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = damagedText,
                        onValueChange = { damagedText = it.filter(Char::isDigit) },
                        label = { Text("Damaged") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = missingText,
                        onValueChange = { missingText = it.filter(Char::isDigit) },
                        label = { Text("Missing") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick Fill Remaining Good button
                val pendingGood = (item.expectedQty - damaged - missing).coerceAtLeast(0)
                if (good != pendingGood) {
                    Surface(
                        onClick = { goodText = pendingGood.toString() },
                        shape = RoundedCornerShape(10.dp),
                        color = StatusEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "Quick Fill Good = $pendingGood",
                            style = EventDeskTypography.labelMedium,
                            color = StatusEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = defectNote,
                    onValueChange = { defectNote = it },
                    label = { Text("Damage / Pre-Existing Defect Note") },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (damagePhotoUri != null) StatusEmerald.copy(alpha = 0.14f) else tokens.chipFill,
                    border = BorderStroke(1.dp, if (damagePhotoUri != null) StatusEmerald else tokens.subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Attach damage proof photo",
                            tint = if (damagePhotoUri != null) StatusEmerald else StatusAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (damagePhotoUri != null) "Damage Proof Photo Attached ✓" else "Attach Damage / Gate Photo",
                            style = EventDeskTypography.labelMedium,
                            color = if (damagePhotoUri != null) StatusEmerald else tokens.textPrimary
                        )
                    }
                }

                if (onOpenSignAndProof != null) {
                    OutlinedButton(
                        onClick = onOpenSignAndProof,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("match_return_open_sign_proof_btn")
                    ) {
                        Text(
                            text = "Open Signatures & Before/After Photos",
                            color = tokens.goldText,
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Apply Damage Charge", style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                        Text("Auto-bill guest breakage/shortage", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    }
                    Switch(checked = applyClientRecovery, onCheckedChange = { applyClientRecovery = it })
                }

                if (isOwn && missing > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Write Off Missing Own Stock", style = EventDeskTypography.labelLarge, color = StatusCrimson)
                            Text("Move $missing pcs into written-off ledger", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        Switch(checked = writeOffMissingOwn, onCheckedChange = { writeOffMissingOwn = it })
                    }
                }

                // STRICT RBAC: Never render penalty/recovery ₹ amounts to Supervisors!
                if (isOwner && (damaged > 0 || missing > 0)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusCrimson.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Damage & Recovery Summary (Owner Only)", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                            if (!isOwn) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Vendor Fine:", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                                    CurrencyText(previewVendorPenalty, privacyMasked, EventDeskTypography.labelLarge, StatusCrimson)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Damage Charge:", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                                CurrencyText(previewClientRecovery, privacyMasked, EventDeskTypography.labelLarge, StatusAmber)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                    Text("Cancel")
                }
                GoldPrimaryButton(
                    text = "Save Return",
                    onClick = {
                        onSave(good, damaged, missing, defectNote, damagePhotoUri, applyClientRecovery, writeOffMissingOwn)
                    },
                    modifier = Modifier.weight(1f).testTag("save_return_button")
                )
            }
        }
    }
}

@Composable
fun PdfLanguagePickerDialog(
    businessName: String,
    businessId: String,
    event: EventRecord,
    challan: ChallanEntity,
    items: List<ChallanItemEntity>,
    defaultLanguage: AppLanguage,
    signatures: List<DocumentSignatureEntity> = emptyList(),
    proofPhotos: List<ProofPhotoEntity> = emptyList(),
    onShared: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedLang by remember { mutableStateOf(defaultLanguage) }
    var generating by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.testTag("pdf_language_dialog")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("8-Language PDF Challan", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text(challan.challanNumber, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
            }
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(AppLanguage.entries) { lang ->
                    val chosen = selectedLang == lang
                    Surface(
                        onClick = { selectedLang = lang },
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) tokens.goldAccent.copy(alpha = 0.2f) else tokens.chipFill,
                        border = BorderStroke(1.dp, if (chosen) tokens.goldAccent else tokens.subtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${lang.nativeName}  (${lang.englishName})", style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                            if (chosen) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                    Text("Cancel")
                }
                GoldPrimaryButton(
                    text = if (generating) "Building..." else "Generate & Share",
                    enabled = !generating,
                    onClick = {
                        generating = true
                        scope.launch {
                            try {
                                val file = withContext(Dispatchers.IO) {
                                    ChallanPdfGenerator.generateChallanPdf(
                                        context = context,
                                        businessName = businessName,
                                        businessId = businessId,
                                        eventTitle = event.title,
                                        venue = event.venue,
                                        challan = challan,
                                        items = items,
                                        language = selectedLang,
                                        signatures = signatures,
                                        proofPhotos = proofPhotos
                                    )
                                }
                                ChallanPdfGenerator.sharePdf(context, file, "${challan.challanNumber} - ${event.title}")
                                onShared("PDF Challan ready in ${selectedLang.englishName}")
                                onDismiss()
                            } catch (e: Exception) {
                                onShared("Could not share PDF: ${e.localizedMessage ?: "error"}")
                            } finally {
                                generating = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1.4f).testTag("generate_pdf_button")
                )
            }
        }
    }
}

@Composable
internal fun SelectableMiniChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = EventDeskTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.goldAccent else tokens.chipFill,
        border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary
            )
        }
    }
}
