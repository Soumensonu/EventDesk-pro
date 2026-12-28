package com.example.feature.stock.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.VendorCatalogItemEntity
import com.example.core.database.stock.VendorEntity
import com.example.core.types.EventRecord
import com.example.feature.stock.domain.IncidentSeverity
import com.example.feature.stock.domain.StockType
import com.example.feature.stock.domain.VENDOR_RATE_UNITS
import com.example.feature.stock.domain.VendorIncidentType
import com.example.feature.stock.domain.filterDecimalInput
import com.example.feature.stock.domain.formatStockFullDate
import com.example.feature.stock.domain.isDecimalStockUnit
import com.example.feature.stock.domain.parseStockQtyInput
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatInr

private val STOCK_NON_DISMISS_PROPS = DialogProperties(
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false
)

@Composable
fun StockInPurchaseDialog(
    inventory: List<InventoryMasterEntity>,
    vendors: List<VendorEntity>,
    isOwner: Boolean,
    initialItemId: String? = null,
    onSave: (itemId: String, addedQty: Int, unitPrice: Double, supplierName: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var selectedItem by remember(inventory, initialItemId) {
        mutableStateOf(
            inventory.firstOrNull { it.id == initialItemId } ?: inventory.firstOrNull()
        )
    }
    var addedQty by remember { mutableStateOf("") }
    var unitPrice by remember(selectedItem?.id) {
        mutableStateOf(
            if (isOwner && (selectedItem?.purchaseCostPrice ?: 0.0) > 0.0) {
                selectedItem?.purchaseCostPrice?.toLong().toString()
            } else ""
        )
    }
    var supplierText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Dialog(onDismissRequest = {}, properties = STOCK_NON_DISMISS_PROPS) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 660.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("+ Stock In", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text("Record new purchase or godown addition", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (inventory.isEmpty()) {
                    Text("Add an inventory item first before recording Stock In.", style = EventDeskTypography.bodyMedium, color = StatusAmber)
                } else {
                    EventDeskDropdownField(
                        label = "Select Item",
                        selectedText = selectedItem?.let { "${it.itemName} (Now: ${it.totalOwnQty} ${it.unit})" } ?: "Select item",
                        options = inventory,
                        optionLabel = { "${it.itemName} (${it.totalOwnQty} ${it.unit})" },
                        onSelect = { selectedItem = it },
                        testTag = "stock_in_item_dropdown"
                    )
                }

                selectedItem?.let { item ->
                    val typeLabel = if (item.stockType == StockType.ONE_TIME_CONSUMABLE.name) "Disposable / Fuel" else "Reusable Items"
                    StatusPill(
                        label = "$typeLabel • Current: ${item.totalOwnQty} ${item.unit}",
                        color = if (item.stockType == StockType.ONE_TIME_CONSUMABLE.name) StatusAmber else StatusEmerald,
                        dotVisible = false
                    )
                }

                val stockInDecimal = isDecimalStockUnit(selectedItem?.unit ?: "")
                val parsedAddedQty = parseStockQtyInput(addedQty) ?: 0
                OutlinedTextField(
                    value = addedQty,
                    onValueChange = { addedQty = if (stockInDecimal) filterDecimalInput(it) else it.filter(Char::isDigit) },
                    label = { Text("Quantity Added (${selectedItem?.unit ?: "units"})") },
                    placeholder = { Text(if (stockInDecimal) "e.g. 2.5" else "e.g. 50") },
                    supportingText = if (addedQty.contains(".") && parsedAddedQty > 0) {
                        { Text("Saved as $parsedAddedQty ${selectedItem?.unit ?: "units"} in inventory count", color = tokens.textMuted) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = if (stockInDecimal) KeyboardType.Decimal else KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("stock_in_qty_input")
                )

                if (isOwner) {
                    OutlinedTextField(
                        value = unitPrice,
                        onValueChange = { unitPrice = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Purchase Cost per ${selectedItem?.unit ?: "unit"} (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("stock_in_price_input")
                    )
                }

                if (vendors.isNotEmpty()) {
                    EventDeskDropdownField(
                        label = "Supplier (Optional)",
                        selectedText = supplierText.ifBlank { "Choose supplier or type below" },
                        options = listOf("Other / Direct Market") + vendors.map { it.vendorName },
                        optionLabel = { it },
                        onSelect = { picked ->
                            supplierText = if (picked == "Other / Direct Market") "" else picked
                        },
                        testTag = "stock_in_supplier_dropdown"
                    )
                }

                OutlinedTextField(
                    value = supplierText,
                    onValueChange = { supplierText = it },
                    label = { Text("Supplier / Shop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Bill Ref / Note") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val qtyInt = parseStockQtyInput(addedQty) ?: 0
            EventDeskSheetActions(
                primaryLabel = "Add Stock",
                primaryEnabled = selectedItem != null && qtyInt > 0,
                onPrimary = {
                    val item = selectedItem ?: return@EventDeskSheetActions
                    onSave(
                        item.id,
                        qtyInt,
                        if (isOwner) unitPrice.toDoubleOrNull() ?: 0.0 else 0.0,
                        supplierText.trim(),
                        note.trim()
                    )
                },
                onCancel = onDismiss,
                primaryTestTag = "stock_in_save_button",
                cancelTestTag = "stock_in_cancel_button"
            )
        }
    }
}

@Composable
fun PhysicalAuditDialog(
    inventory: List<InventoryMasterEntity>,
    initialItemId: String? = null,
    onSave: (itemId: String, actualQty: Int, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var selectedItem by remember(inventory, initialItemId) {
        mutableStateOf(
            inventory.firstOrNull { it.id == initialItemId } ?: inventory.firstOrNull()
        )
    }
    var actualQtyStr by remember(selectedItem?.id) {
        mutableStateOf("")
    }
    var note by remember { mutableStateOf("") }

    val systemQty = selectedItem?.totalOwnQty ?: 0
    val actualQty = parseStockQtyInput(actualQtyStr)
    val variance = if (actualQty != null) actualQty - systemQty else 0

    Dialog(onDismissRequest = {}, properties = STOCK_NON_DISMISS_PROPS) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 640.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Physical Audit", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text("Count godown stock & reconcile variance", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (inventory.isEmpty()) {
                    Text("No stock items available to audit.", style = EventDeskTypography.bodyMedium, color = StatusAmber)
                } else {
                    EventDeskDropdownField(
                        label = "Select Item",
                        selectedText = selectedItem?.itemName ?: "Select item",
                        options = inventory,
                        optionLabel = { "${it.itemName} (System: ${it.totalOwnQty} ${it.unit})" },
                        onSelect = { selectedItem = it },
                        testTag = "audit_item_dropdown"
                    )
                }

                selectedItem?.let { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.glassFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("System Qty", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                Text(
                                    text = "$systemQty ${item.unit}",
                                    style = EventDeskTypography.titleLarge,
                                    color = tokens.textPrimary
                                )
                                item.lastAuditDate?.let { last ->
                                    Text("Last Audit: ${formatStockFullDate(last)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                            }
                            if (actualQty != null) {
                                val badgeColor = when {
                                    variance < 0 -> StatusCrimson
                                    variance > 0 -> StatusEmerald
                                    else -> tokens.goldAccent
                                }
                                val badgeLabel = when {
                                    variance < 0 -> "Shortage $variance"
                                    variance > 0 -> "Found +$variance"
                                    else -> "Matched"
                                }
                                StatusPill(label = badgeLabel, color = badgeColor, dotVisible = false)
                            }
                        }
                    }
                }

                val auditDecimal = isDecimalStockUnit(selectedItem?.unit ?: "")
                OutlinedTextField(
                    value = actualQtyStr,
                    onValueChange = { actualQtyStr = if (auditDecimal) filterDecimalInput(it) else it.filter(Char::isDigit) },
                    label = { Text("Actual Physical Qty (${selectedItem?.unit ?: "units"})") },
                    placeholder = { Text("System: $systemQty") },
                    supportingText = if (actualQtyStr.contains(".") && actualQty != null) {
                        { Text("Saved as $actualQty ${selectedItem?.unit ?: "units"} in inventory count", color = tokens.textMuted) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = if (auditDecimal) KeyboardType.Decimal else KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("audit_actual_qty_input")
                )

                if (variance != 0) {
                    Text(
                        text = if (variance < 0) {
                            "This will record an Audit Shortage of ${kotlin.math.abs(variance)} ${selectedItem?.unit ?: "units"} and update godown stock."
                        } else {
                            "This will record Audit Found of +$variance ${selectedItem?.unit ?: "units"} and update godown stock."
                        },
                        style = EventDeskTypography.labelSmall,
                        color = if (variance < 0) StatusCrimson else StatusEmerald
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Count Remark (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            EventDeskSheetActions(
                primaryLabel = "Save Audit",
                primaryEnabled = selectedItem != null && actualQty != null,
                onPrimary = {
                    val item = selectedItem ?: return@EventDeskSheetActions
                    val qty = actualQty ?: return@EventDeskSheetActions
                    onSave(item.id, qty, note.trim())
                },
                onCancel = onDismiss,
                primaryTestTag = "audit_save_button",
                cancelTestTag = "audit_cancel_button"
            )
        }
    }
}

@Composable
fun ConsumableOutDialog(
    item: InventoryMasterEntity,
    events: List<EventRecord>,
    onSave: (qtyOut: Int, eventId: String?, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var qtyStr by remember { mutableStateOf("") }
    var selectedEvent by remember { mutableStateOf<EventRecord?>(null) }
    var note by remember { mutableStateOf("") }
    val isDecimalUnit = isDecimalStockUnit(item.unit)
    val qtyInt = parseStockQtyInput(qtyStr) ?: 0

    Dialog(onDismissRequest = {}, properties = STOCK_NON_DISMISS_PROPS) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Issue / Use Item", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text("${item.itemName} • In Stock: ${item.totalOwnQty} ${item.unit}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = if (isDecimalUnit) filterDecimalInput(it) else it.filter(Char::isDigit) },
                    label = { Text("Quantity Used (${item.unit})") },
                    placeholder = { Text(if (isDecimalUnit) "e.g. 2.5" else "e.g. 5") },
                    supportingText = if (qtyStr.contains(".") && qtyInt > 0) {
                        { Text("Deducts $qtyInt ${item.unit} from inventory count", color = tokens.textMuted) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = if (isDecimalUnit) KeyboardType.Decimal else KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("consumable_out_qty_input")
                )

                val eventOptions = listOf<EventRecord?>(null) + events
                EventDeskDropdownField(
                    label = "For Event (Optional)",
                    selectedText = selectedEvent?.title ?: "General / Workshop Use",
                    options = eventOptions,
                    optionLabel = { it?.title ?: "General / Workshop Use" },
                    onSelect = { selectedEvent = it },
                    testTag = "consumable_out_event_dropdown"
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Usage Note") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            EventDeskSheetActions(
                primaryLabel = "Deduct Stock",
                primaryEnabled = qtyInt > 0 && qtyInt <= item.totalOwnQty,
                onPrimary = { onSave(qtyInt, selectedEvent?.id, note.trim()) },
                onCancel = onDismiss,
                primaryTestTag = "consumable_out_save_button"
            )
        }
    }
}

@Composable
fun QuickRateEditDialog(
    item: InventoryMasterEntity,
    onSave: (InventoryMasterEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val isConsumable = item.stockType == StockType.ONE_TIME_CONSUMABLE.name

    var rentRate by remember { mutableStateOf(item.defaultRentalRate.toString()) }
    var vendorPen by remember { mutableStateOf(item.vendorPenaltyRate.toString()) }
    var clientRec by remember { mutableStateOf(item.clientRecoveryRate.toString()) }

    var costPrice by remember {
        mutableStateOf(if (item.purchaseCostPrice > 0) item.purchaseCostPrice.toLong().toString() else "0")
    }
    var sellingRate by remember {
        mutableStateOf(if (item.clientSellingRate > 0) item.clientSellingRate.toLong().toString() else "0")
    }
    var lowThreshold by remember { mutableStateOf(item.lowStockThreshold.toString()) }

    Dialog(onDismissRequest = {}, properties = STOCK_NON_DISMISS_PROPS) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Edit Rate Chart", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text(item.itemName, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isConsumable) {
                    OutlinedTextField(
                        value = costPrice,
                        onValueChange = { costPrice = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Purchase Cost Price (₹ / ${item.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sellingRate,
                        onValueChange = { sellingRate = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Client Selling Rate (₹ / ${item.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = lowThreshold,
                        onValueChange = { lowThreshold = it.filter(Char::isDigit) },
                        label = { Text("Low Stock Alert Threshold (${item.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = rentRate,
                        onValueChange = { rentRate = it.filter(Char::isDigit) },
                        label = { Text("Default Rental Rate (₹ / ${item.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vendorPen,
                        onValueChange = { vendorPen = it.filter(Char::isDigit) },
                        label = { Text("Vendor Fine Rate (₹ / ${item.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = clientRec,
                        onValueChange = { clientRec = it.filter(Char::isDigit) },
                        label = { Text("Damage Charge Rate (₹ / ${item.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = "Save Rates",
                onPrimary = {
                    val updated = if (isConsumable) {
                        item.copy(
                            purchaseCostPrice = costPrice.toDoubleOrNull() ?: item.purchaseCostPrice,
                            clientSellingRate = sellingRate.toDoubleOrNull() ?: item.clientSellingRate,
                            lowStockThreshold = lowThreshold.toIntOrNull() ?: item.lowStockThreshold
                        )
                    } else {
                        item.copy(
                            defaultRentalRate = rentRate.toLongOrNull() ?: item.defaultRentalRate,
                            vendorPenaltyRate = vendorPen.toLongOrNull() ?: item.vendorPenaltyRate,
                            clientRecoveryRate = clientRec.toLongOrNull() ?: item.clientRecoveryRate
                        )
                    }
                    onSave(updated)
                },
                onCancel = onDismiss,
                primaryTestTag = "quick_rate_save_button"
            )
        }
    }
}

@Composable
fun AddUpdateVendorRateDialog(
    existing: VendorCatalogItemEntity?,
    onSave: (itemName: String, unit: String, newRate: Double, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var itemName by remember { mutableStateOf(existing?.itemName ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var rateStr by remember {
        mutableStateOf(
            if (existing != null) existing.currentRate.toLong().toString() else ""
        )
    }
    var note by remember { mutableStateOf(existing?.notes ?: "") }
    val newRate = rateStr.toDoubleOrNull() ?: 0.0

    Dialog(onDismissRequest = {}, properties = STOCK_NON_DISMISS_PROPS) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existing == null) "Add Vendor Rate" else "Update Vendor Rate",
                        style = EventDeskTypography.headlineLarge,
                        color = tokens.goldText
                    )
                    Text(
                        text = if (existing == null) "Track current rate & future price shifts" else "Previous rate is saved automatically",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textMuted
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item / Service Name") },
                    singleLine = true,
                    enabled = existing == null,
                    modifier = Modifier.fillMaxWidth().testTag("vendor_rate_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventDeskDropdownField(
                        label = "Unit",
                        selectedText = unit,
                        options = VENDOR_RATE_UNITS,
                        optionLabel = { it },
                        onSelect = { unit = it },
                        modifier = Modifier.weight(0.45f),
                        testTag = "vendor_rate_unit_dropdown"
                    )
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("New Rate (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.55f).testTag("vendor_rate_value_input")
                    )
                }

                if (existing != null) {
                    val diff = newRate - existing.currentRate
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.TrendingFlat, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Current: ${formatInr(existing.currentRate.toLong())} (${formatStockFullDate(existing.currentRateDate)})",
                            style = EventDeskTypography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                    if (newRate > 0.0 && diff != 0.0) {
                        Text(
                            text = "Will shift previous rate to ${formatInr(existing.currentRate.toLong())} • Change: ${if (diff > 0) "▲ +₹${diff.toLong()}" else "▼ -₹${kotlin.math.abs(diff.toLong())}"}",
                            style = EventDeskTypography.labelSmall,
                            color = if (diff > 0) StatusCrimson else StatusEmerald
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Rate Note (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            EventDeskSheetActions(
                primaryLabel = if (existing == null) "Save Rate" else "Update Rate",
                primaryEnabled = itemName.isNotBlank() && newRate > 0.0,
                onPrimary = { onSave(itemName.trim(), unit, newRate, note.trim()) },
                onCancel = onDismiss,
                primaryTestTag = "vendor_rate_save_button"
            )
        }
    }
}

@Composable
fun LogVendorIncidentDialog(
    events: List<EventRecord>,
    onSave: (eventId: String?, incidentType: String, severity: String, description: String, photoUri: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var type by remember { mutableStateOf(VendorIncidentType.LATE_DELIVERY) }
    var severity by remember { mutableStateOf(IncidentSeverity.MEDIUM) }
    var selectedEvent by remember { mutableStateOf<EventRecord?>(null) }
    var description by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) photoUri = uri.toString()
    }

    Dialog(onDismissRequest = {}, properties = STOCK_NON_DISMISS_PROPS) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 680.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Log Incident", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text("Updates vendor reliability score automatically", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EventDeskDropdownField(
                    label = "Fault / Issue Type",
                    selectedText = type.label,
                    options = VendorIncidentType.entries,
                    optionLabel = { it.label },
                    onSelect = { type = it },
                    testTag = "incident_type_dropdown"
                )

                EventDeskDropdownField(
                    label = "Severity",
                    selectedText = "${severity.label} (-${severity.penaltyWeight}★ weight)",
                    options = IncidentSeverity.entries,
                    optionLabel = { "${it.label} (-${it.penaltyWeight}★ weight)" },
                    onSelect = { severity = it },
                    testTag = "incident_severity_dropdown"
                )

                val eventOptions = listOf<EventRecord?>(null) + events
                EventDeskDropdownField(
                    label = "Related Event (Optional)",
                    selectedText = selectedEvent?.title ?: "Not linked to an event",
                    options = eventOptions,
                    optionLabel = { it?.title ?: "Not linked to an event" },
                    onSelect = { selectedEvent = it },
                    testTag = "incident_event_dropdown"
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What happened?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("incident_desc_input")
                )

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(
                        imageVector = if (photoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = if (photoUri != null) StatusEmerald else tokens.goldText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (photoUri != null) "Photo Attached (Tap to change)" else "Attach Evidence Photo",
                        color = tokens.textPrimary
                    )
                }

                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Incident photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = "Save Incident",
                primaryEnabled = description.isNotBlank(),
                onPrimary = {
                    onSave(selectedEvent?.id, type.name, severity.name, description.trim(), photoUri)
                },
                onCancel = onDismiss,
                primaryTestTag = "incident_save_button"
            )
        }
    }
}
