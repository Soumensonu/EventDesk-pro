package com.example.feature.stock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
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
import com.example.core.database.stock.EventLinkedItemEntity
import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.db.SeedData
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import com.example.feature.stock.domain.AllocationStatus
import com.example.feature.stock.domain.AvailabilityEngine
import com.example.feature.stock.domain.PricingBasis
import com.example.feature.stock.domain.filterDecimalInput
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.round

@Composable
fun LinkedItemsSection(
    event: EventRecord,
    stockState: StockDataState,
    viewModel: StockViewModel,
    activeActorCode: String,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val linkedRules = remember(event.id, stockState.eventLinkedItems) {
        stockState.linkedItemsForEvent(event.id)
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<EventLinkedItemEntity?>(null) }

    GlassCard(
        cornerRadius = 18.dp,
        goldBorder = linkedRules.isNotEmpty(),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("linked_items_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                Column {
                    Text("Linked to Guests (${event.guestCount})", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    Text(
                        "Auto-scales stock whenever guest count changes",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textMuted
                    )
                }
            }
            Surface(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(10.dp),
                color = tokens.goldAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, tokens.glassBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_linked_item_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Link", style = EventDeskTypography.labelSmall, color = tokens.goldText, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (linkedRules.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Tap + Link to tie chairs, plates, or tissue packs to ${event.guestCount} guests (e.g., 1 chair/guest, 1.2 plates/guest).",
                style = EventDeskTypography.bodySmall,
                color = tokens.textMuted
            )
        } else {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                linkedRules.forEach { rule ->
                    val master = stockState.inventoryById(rule.stockItemId)
                    val unit = master?.unit ?: "pcs"
                    val raw = event.guestCount * rule.ratioPerGuest
                    val suggested = if (rule.roundUpMode == "EXACT") round(raw).toInt() else ceil(raw).toInt()
                    val effectiveQty = rule.manualOverrideQty?.let { formatKitDecimal(it) } ?: suggested.toString()
                    val isOverridden = rule.manualOverrideQty != null

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.chipFill,
                        border = BorderStroke(1.dp, if (isOverridden) StatusAmber.copy(alpha = 0.5f) else tokens.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    master?.itemName ?: rule.stockItemId,
                                    style = EventDeskTypography.titleSmall,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${formatKitDecimal(rule.ratioPerGuest)}/guest • ${rule.roundUpMode}",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                    if (isOverridden) {
                                        StatusPill(label = "MANUAL", color = StatusAmber, dotVisible = false)
                                    } else if (rule.isAutoScaled) {
                                        StatusPill(label = "AUTO", color = StatusEmerald, dotVisible = false)
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 4.dp)) {
                                Text(
                                    "$effectiveQty $unit",
                                    style = EventDeskTypography.titleSmall,
                                    color = tokens.goldText,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isOverridden) {
                                    Text("Auto: $suggested", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                            }
                            IconButton(onClick = { editingRule = rule }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit rule", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                viewModel.deleteLinkedItem(rule.id, activeActorCode) {
                                    onToast("Removed linked rule")
                                }
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete rule", tint = StatusCrimson.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val now = System.currentTimeMillis()
                    val existingAllocs = stockState.allocationsForEvent(event.id)
                    var applied = 0
                    linkedRules.forEach { rule ->
                        val master = stockState.inventoryById(rule.stockItemId) ?: return@forEach
                        val raw = event.guestCount * rule.ratioPerGuest
                        val autoQty = if (rule.roundUpMode == "EXACT") round(raw).toInt() else ceil(raw).toInt()
                        val targetQty = rule.manualOverrideQty?.let { ceil(it).toInt() } ?: autoQty
                        val maxOwn = master.totalOwnQty.coerceAtLeast(0)
                        val ownQty = targetQty.coerceAtMost(maxOwn)
                        val rentQty = (targetQty - ownQty).coerceAtLeast(0)
                        val existing = existingAllocs.firstOrNull { it.inventoryItemId == rule.stockItemId }
                        val alloc = existing?.copy(
                            totalRequiredQty = targetQty,
                            ownAllocatedQty = ownQty,
                            rentedQty = rentQty,
                            updatedAt = now,
                            updatedBy = activeActorCode,
                            syncStatus = SyncStatus.PENDING.name
                        ) ?: EventStockAllocationEntity(
                            id = "",
                            workspaceId = SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                            updatedAt = now,
                            updatedBy = activeActorCode,
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            eventId = event.id,
                            subEventId = null,
                            inventoryItemId = master.id,
                            itemName = master.itemName,
                            totalRequiredQty = targetQty,
                            ownAllocatedQty = ownQty,
                            rentedQty = rentQty,
                            vendorId = null,
                            vendorName = "",
                            dispatchDate = now,
                            eventDate = now + AvailabilityEngine.ONE_DAY_MS,
                            returnDate = now + 2 * AvailabilityEngine.ONE_DAY_MS,
                            cleaningBufferDays = 1,
                            agreedVendorRate = master.defaultRentalRate,
                            pricingBasis = PricingBasis.PER_EVENT.name,
                            returnDeadline = now + 2 * AvailabilityEngine.ONE_DAY_MS,
                            status = AllocationStatus.PLANNED.name
                        )
                        viewModel.saveAllocation(alloc, activeActorCode)
                        applied += 1
                    }
                    onToast("Synced $applied linked item(s) to Event Stock")
                },
                border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("apply_linked_items_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sync Suggested Qty to Event Stock", color = tokens.goldText, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showAddDialog || editingRule != null) {
        AddEditLinkedItemDialog(
            event = event,
            existing = editingRule,
            inventory = stockState.inventory,
            actor = activeActorCode,
            onDismiss = {
                showAddDialog = false
                editingRule = null
            },
            onSave = { rule ->
                viewModel.saveLinkedItem(rule, activeActorCode) {
                    val masterName = stockState.inventoryById(rule.stockItemId)?.itemName ?: "item"
                    onToast("Linked $masterName to guest count")
                }
                showAddDialog = false
                editingRule = null
            }
        )
    }
}

@Composable
private fun AddEditLinkedItemDialog(
    event: EventRecord,
    existing: EventLinkedItemEntity?,
    inventory: List<InventoryMasterEntity>,
    actor: String,
    onDismiss: () -> Unit,
    onSave: (EventLinkedItemEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    var selectedItem by remember(existing, inventory) {
        mutableStateOf(
            inventory.firstOrNull { it.id == existing?.stockItemId } ?: inventory.firstOrNull()
        )
    }
    var ratioText by remember(existing) {
        mutableStateOf(existing?.ratioPerGuest?.let { formatKitDecimal(it) } ?: "1")
    }
    var roundUpMode by remember(existing) { mutableStateOf(existing?.roundUpMode ?: "CEIL") }
    var isAutoScaled by remember(existing) { mutableStateOf(existing?.isAutoScaled ?: true) }
    var overrideText by remember(existing) {
        mutableStateOf(existing?.manualOverrideQty?.let { formatKitDecimal(it) } ?: "")
    }

    val ratioVal = ratioText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewRaw = event.guestCount * ratioVal
    val previewQty = if (roundUpMode == "EXACT") round(previewRaw).toInt() else ceil(previewRaw).toInt()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tokens.bgBottom,
            border = BorderStroke(1.dp, tokens.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("linked_item_dialog")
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
                        if (existing == null) "Link Item to Guest Count" else "Edit Guest-Count Rule",
                        style = EventDeskTypography.titleMedium,
                        color = tokens.goldText
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                    }
                }

                EventDeskDropdownField(
                    label = "Stock Item",
                    selectedText = selectedItem?.let { "${it.itemName} (${it.unit})" } ?: "Select item",
                    options = inventory,
                    optionLabel = { "${it.itemName} • Own ${it.totalOwnQty} ${it.unit}" },
                    onSelect = { selectedItem = it }
                )

                OutlinedTextField(
                    value = ratioText,
                    onValueChange = { ratioText = filterDecimalInput(it).take(8) },
                    label = { Text("Qty per Guest (e.g. 1, 1.2, 0.05)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("linked_ratio_input")
                )

                // Quick presets
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1" to "1/guest", "1.2" to "1.2/guest", "0.05" to "5/100", "0.1" to "10/100").forEach { (r, label) ->
                        SelectableMiniChip(
                            label = label,
                            selected = ratioText == r,
                            onClick = { ratioText = r }
                        )
                    }
                }

                // Round mode
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectableMiniChip(
                        label = "Round Up (CEIL)",
                        selected = roundUpMode == "CEIL",
                        onClick = { roundUpMode = "CEIL" }
                    )
                    SelectableMiniChip(
                        label = "Nearest (EXACT)",
                        selected = roundUpMode == "EXACT",
                        onClick = { roundUpMode = "EXACT" }
                    )
                }

                // Live preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.goldAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Preview for ${event.guestCount} guests: $previewQty ${selectedItem?.unit ?: "pcs"} (raw ${String.format(Locale.ENGLISH, "%.2f", previewRaw)})",
                        style = EventDeskTypography.labelLarge,
                        color = tokens.goldText,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Scale on Guest Change", style = EventDeskTypography.bodyMedium, color = tokens.textPrimary)
                        Text("Recalculates automatically when event guests change", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    }
                    Switch(checked = isAutoScaled, onCheckedChange = { isAutoScaled = it })
                }

                OutlinedTextField(
                    value = overrideText,
                    onValueChange = { overrideText = filterDecimalInput(it).take(8) },
                    label = { Text("Manual Override Qty (Optional — pauses auto)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("linked_override_input")
                )

                EventDeskSheetActions(
                    primaryLabel = if (existing == null) "Save Link" else "Update Link",
                    onPrimary = {
                        val item = selectedItem ?: return@EventDeskSheetActions
                        if (ratioVal <= 0.0) return@EventDeskSheetActions
                        val override = overrideText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                        onSave(
                            EventLinkedItemEntity(
                                id = existing?.id ?: "",
                                workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                                ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                                updatedAt = System.currentTimeMillis(),
                                updatedBy = actor,
                                syncStatus = SyncStatus.PENDING.name,
                                isDeleted = false,
                                eventId = event.id,
                                stockItemId = item.id,
                                ratioPerGuest = ratioVal,
                                roundUpMode = roundUpMode,
                                isAutoScaled = isAutoScaled,
                                manualOverrideQty = override
                            )
                        )
                    },
                    onCancel = onDismiss,
                    primaryEnabled = selectedItem != null && ratioVal > 0.0,
                    primaryTestTag = "save_linked_item_button"
                )
            }
        }
    }
}
