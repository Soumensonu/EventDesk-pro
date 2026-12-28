package com.example.feature.stock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.stock.StockKitEntity
import com.example.core.db.SeedData
import com.example.core.pdf.QrLabelPdfGenerator
import com.example.core.pdf.QrLabelSpec
import com.example.core.types.SyncStatus
import com.example.feature.stock.domain.StockCategory
import com.example.feature.stock.domain.filterDecimalInput
import com.example.feature.stock.qr.QrCodeUtils
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.MoreDetailsSection
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusPill
import java.util.Locale

fun formatKitDecimal(qty: Double): String =
    if (qty % 1.0 == 0.0) qty.toLong().toString()
    else String.format(Locale.ENGLISH, "%.2f", qty).trimEnd('0').trimEnd('.')

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockKitCard(
    kit: StockKitEntity,
    stockState: StockDataState,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onPrintQr: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val kitItems = remember(kit.id, stockState.kitItems) { stockState.itemsForKit(kit.id) }
    val catLabel = remember(kit.category) {
        runCatching { StockCategory.valueOf(kit.category).label }.getOrDefault(kit.category)
    }
    val estValue = remember(kitItems, stockState.inventory) {
        kitItems.sumOf { ki ->
            val master = stockState.inventoryById(ki.stockItemId)
            val rate = if (master?.stockType == "ONE_TIME_CONSUMABLE") {
                master.clientSellingRate
            } else {
                master?.defaultRentalRate?.toDouble() ?: 0.0
            }
            rate * ki.defaultQty
        }.toLong()
    }

    var confirmDelete by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kit_card_${kit.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        Text(kit.name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(label = catLabel.uppercase(Locale.ENGLISH), color = tokens.goldAccent, dotVisible = false)
                        StatusPill(label = "${kitItems.size} ITEMS", color = tokens.textMuted, dotVisible = false)
                    }
                }
                if (isOwner && estValue > 0L) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Est. Kit Rate", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        CurrencyText(
                            amount = estValue,
                            privacyMasked = privacyMasked,
                            style = EventDeskTypography.titleSmall,
                            color = tokens.goldText
                        )
                    }
                }
            }

            if (kit.description.isNotBlank()) {
                Text(kit.description, style = EventDeskTypography.bodySmall, color = tokens.textMuted)
            }

            if (kitItems.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    kitItems.forEach { ki ->
                        val item = stockState.inventoryById(ki.stockItemId)
                        val label = "${item?.itemName ?: ki.stockItemId} • ${formatKitDecimal(ki.defaultQty)} ${item?.unit ?: "pcs"}"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.chipFill,
                            border = BorderStroke(1.dp, tokens.subtleBorder)
                        ) {
                            Text(
                                label,
                                style = EventDeskTypography.labelSmall,
                                color = tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrintQr,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("kit_print_qr_${kit.id}")
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = "Print Kit QR", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print QR")
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("kit_edit_${kit.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Kit", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                Spacer(Modifier.weight(1f))
                if (isOwner) {
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("kit_delete_${kit.id}")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete kit",
                            tint = StatusCrimson.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = tokens.bgBottom,
            title = { Text("Delete ${kit.name}?", color = tokens.textPrimary) },
            text = { Text("This removes the reusable bundle. Your individual stock items will NOT be deleted.", color = tokens.textMuted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete", color = StatusCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = tokens.goldText) }
            }
        )
    }
}

@Composable
fun CreateEditKitDialog(
    existingKit: StockKitEntity?,
    stockState: StockDataState,
    actor: String,
    onDismiss: () -> Unit,
    onSave: (StockKitEntity, List<Pair<String, Double>>) -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existingKit?.name ?: "") }
    var category by remember {
        mutableStateOf(
            runCatching { StockCategory.valueOf(existingKit?.category ?: "") }
                .getOrDefault(StockCategory.CROCKERY_UTENSILS)
        )
    }
    var description by remember { mutableStateOf(existingKit?.description ?: "") }
    var showMore by remember { mutableStateOf(existingKit?.description?.isNotBlank() == true) }
    var search by remember { mutableStateOf("") }

    val selectedQtyMap = remember(existingKit?.id) {
        mutableStateMapOf<String, String>().apply {
            if (existingKit != null) {
                stockState.itemsForKit(existingKit.id).forEach { ki ->
                    put(ki.stockItemId, formatKitDecimal(ki.defaultQty))
                }
            }
        }
    }

    val filteredItems = remember(stockState.inventory, search) {
        val q = search.trim().lowercase(Locale.ENGLISH)
        if (q.isEmpty()) stockState.inventory
        else stockState.inventory.filter { it.itemName.lowercase(Locale.ENGLISH).contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("create_edit_kit_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = tokens.bgBottom,
            border = BorderStroke(1.dp, tokens.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (existingKit == null) "Create Kit / Combo Pack" else "Edit Kit Bundle",
                        style = EventDeskTypography.titleMedium,
                        color = tokens.goldText
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Kit Name (e.g., Buffet Kit, DJ Light Kit) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kit_name_input")
                )

                EventDeskDropdownField(
                    label = "Category",
                    selectedText = category.label,
                    options = StockCategory.entries,
                    optionLabel = { it.label },
                    onSelect = { category = it },
                    modifier = Modifier.fillMaxWidth()
                )

                MoreDetailsSection(
                    expanded = showMore,
                    onToggle = { showMore = !showMore },
                    collapsedLabel = "More Details (Optional)"
                ) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description / Packing Notes") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kit_description_input")
                    )
                }

                Text(
                    "Select Bundled Items (${selectedQtyMap.size} selected)",
                    style = EventDeskTypography.titleSmall,
                    color = tokens.textPrimary
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Filter stock items...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredItems.forEach { item ->
                        val isChecked = selectedQtyMap.containsKey(item.id)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChecked) tokens.goldAccent.copy(alpha = 0.14f) else tokens.chipFill,
                            border = BorderStroke(1.dp, if (isChecked) tokens.goldAccent.copy(alpha = 0.6f) else tokens.subtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) selectedQtyMap.remove(item.id)
                                    else selectedQtyMap[item.id] = "1"
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedQtyMap[item.id] = selectedQtyMap[item.id] ?: "1"
                                        else selectedQtyMap.remove(item.id)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, style = EventDeskTypography.bodyMedium, color = tokens.textPrimary)
                                    Text(
                                        "Own: ${item.totalOwnQty} ${item.unit}",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                                if (isChecked) {
                                    OutlinedTextField(
                                        value = selectedQtyMap[item.id] ?: "",
                                        onValueChange = { raw ->
                                            selectedQtyMap[item.id] = filterDecimalInput(raw).take(8)
                                        },
                                        label = { Text(item.unit) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.width(104.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                EventDeskSheetActions(
                    primaryLabel = if (existingKit == null) "Save Kit" else "Update Kit",
                    onPrimary = {
                        val trimmedName = name.trim()
                        if (trimmedName.isBlank()) return@EventDeskSheetActions
                        val pairs = selectedQtyMap.entries.mapNotNull { (id, qtyStr) ->
                            val qty = qtyStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@mapNotNull null
                            id to qty
                        }
                        if (pairs.isEmpty()) return@EventDeskSheetActions
                        val entity = StockKitEntity(
                            id = existingKit?.id ?: "",
                            workspaceId = existingKit?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existingKit?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = actor,
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            name = trimmedName,
                            category = category.name,
                            description = description.trim(),
                            isActive = existingKit?.isActive ?: true
                        )
                        onSave(entity, pairs)
                    },
                    onCancel = onDismiss,
                    primaryEnabled = name.isNotBlank() && selectedQtyMap.isNotEmpty(),
                    primaryTestTag = "save_kit_button"
                )
            }
        }
    }
}

@Composable
fun QrPreviewDialog(
    spec: QrLabelSpec,
    businessName: String,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = EventDeskTokens.current
    val qrBitmap = remember(spec.payload) { QrCodeUtils.generateQrBitmap(spec.payload, sizePx = 420) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qr_preview_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = tokens.bgBottom,
            border = BorderStroke(1.dp, tokens.glassBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (spec.isKit) "Kit QR Label" else "Stock QR Label",
                        style = EventDeskTypography.titleMedium,
                        color = tokens.goldText
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR code for ${spec.title}",
                            modifier = Modifier.size(186.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(spec.title, style = EventDeskTypography.titleSmall, color = tokens.textPrimary, fontWeight = FontWeight.Bold)
                    Text(spec.category, style = EventDeskTypography.bodySmall, color = tokens.textMuted)
                    Text(spec.payload, style = EventDeskTypography.labelSmall, color = tokens.goldText)
                }

                GoldPrimaryButton(
                    text = "Print / Share Label PDF",
                    onClick = {
                        runCatching {
                            val file = QrLabelPdfGenerator.generateLabelSheetPdf(
                                context = context,
                                businessName = businessName,
                                labels = listOf(spec),
                                filePrefix = spec.codeLabel
                            )
                            QrLabelPdfGenerator.sharePdf(context, file, "${spec.title} QR Label")
                        }.onFailure {
                            onToast("Could not export QR PDF: ${it.localizedMessage}")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_preview_print_button")
                )
            }
        }
    }
}
