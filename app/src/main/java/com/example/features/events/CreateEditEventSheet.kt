package com.example.features.events

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.library.MasterLibraryDefaults
import com.example.core.types.EventRecord
import com.example.core.types.MasterLibraryItem
import com.example.core.types.ModuleId
import com.example.core.types.SubEvent
import com.example.ui.components.DiscardChangesDialog
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.ModalSheetHeader
import com.example.ui.components.MoreDetailsSection
import com.example.ui.components.rememberNonSwipeDismissSheetState
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusPill
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateEditEventSheet(
    editingEvent: EventRecord?,
    categories: List<MasterLibraryItem>,
    enabledGlobalModules: Set<ModuleId>,
    onSave: (
        editingId: String?,
        title: String,
        categoryId: String,
        categoryLabel: String,
        clientName: String,
        clientPhone: String,
        venue: String,
        startDate: String,
        endDate: String,
        guestCount: Int,
        totalBudget: Long,
        enabledModules: List<ModuleId>,
        subEvents: List<SubEvent>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val sheetState = rememberNonSwipeDismissSheetState()

    val availableCats = categories.ifEmpty { MasterLibraryDefaults.defaultCategories }
    val initCatId = editingEvent?.categoryId ?: availableCats.first().id
    val initTitle = editingEvent?.title ?: ""
    val initClientName = editingEvent?.clientName ?: ""
    val initClientPhone = editingEvent?.clientPhone ?: ""
    val initVenue = editingEvent?.venue ?: ""
    val initStartDate = editingEvent?.startDate ?: "14 Feb 2027"
    val initEndDate = editingEvent?.endDate ?: "15 Feb 2027"
    val initGuests = editingEvent?.guestCount?.takeIf { it > 0 }?.toString() ?: ""
    val initBudget = editingEvent?.totalBudget?.takeIf { it > 0L }?.toString() ?: ""

    var selectedCatId by remember { mutableStateOf(initCatId) }
    var selectedCatLabel by remember { mutableStateOf(editingEvent?.categoryLabel ?: availableCats.first().name) }
    var title by remember { mutableStateOf(initTitle) }
    var clientName by remember { mutableStateOf(initClientName) }
    var clientPhone by remember { mutableStateOf(initClientPhone) }
    var venue by remember { mutableStateOf(initVenue) }
    var startDate by remember { mutableStateOf(initStartDate) }
    var endDate by remember { mutableStateOf(initEndDate) }
    var guestCountText by remember { mutableStateOf(initGuests) }
    var budgetText by remember { mutableStateOf(initBudget) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showMoreDetails by remember { mutableStateOf(false) }

    val selectedModules = remember {
        mutableStateListOf<ModuleId>().apply {
            addAll(editingEvent?.enabledModules ?: listOf(ModuleId.CATERING, ModuleId.DECOR_FLORALS, ModuleId.LIGHTING_SOUND))
        }
    }
    var showHiddenModules by remember { mutableStateOf(false) }

    val subEvents = remember {
        mutableStateListOf<SubEvent>().apply {
            if (editingEvent != null && editingEvent.subEvents.isNotEmpty()) {
                addAll(editingEvent.subEvents)
            } else {
                add(SubEvent(name = "Main Ceremony", dateLabel = "Day 1", timeLabel = "07:00 PM", guestCount = 350))
            }
        }
    }
    var newSubEventName by remember { mutableStateOf("") }

    val isDirty = title != initTitle ||
        clientName != initClientName ||
        clientPhone != initClientPhone ||
        venue != initVenue ||
        selectedCatId != initCatId ||
        startDate != initStartDate ||
        endDate != initEndDate ||
        guestCountText != initGuests ||
        budgetText != initBudget ||
        newSubEventName.isNotBlank()

    val requestClose: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }
    BackHandler { requestClose() }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onConfirmDiscard = {
                showDiscardDialog = false
                onDismiss()
            },
            onKeepEditing = { showDiscardDialog = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestClose,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = tokens.bgBottom,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .testTag("create_edit_event_sheet")
        ) {
            ModalSheetHeader(
                title = if (editingEvent == null) "Create New Event" else "Edit Event & Scope",
                subtitle = "Configure sessions & active event modules",
                onClose = requestClose,
                closeTestTag = "create_event_close"
            )

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Event Title *") },
                placeholder = { Text("e.g. Sharma Reception Gala") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text("End Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client Name") },
                    placeholder = { Text("e.g. Rajesh Sharma") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("Phone") },
                    placeholder = { Text("e.g. 98300XXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = guestCountText,
                    onValueChange = { guestCountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Guests") },
                    placeholder = { Text("e.g. 250") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text("Venue / City") },
                    placeholder = { Text("e.g. Taj Bengal Lawn") },
                    singleLine = true,
                    modifier = Modifier.weight(1.25f)
                )
            }

            Spacer(Modifier.height(14.dp))
            MoreDetailsSection(
                expanded = showMoreDetails,
                onToggle = { showMoreDetails = !showMoreDetails },
                testTag = "event_more_details_toggle"
            ) {
                EventDeskDropdownField(
                    label = "Event Category",
                    selectedText = selectedCatLabel,
                    options = availableCats,
                    optionLabel = { it.name },
                    onSelect = { cat ->
                        selectedCatId = cat.id
                        selectedCatLabel = cat.name
                    },
                    testTag = "event_category_dropdown"
                )

                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Budget (₹)") },
                    placeholder = { Text("e.g. 500000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Sub-Events section
                Spacer(Modifier.height(4.dp))
                Text("SUB-EVENTS / SESSIONS", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                subEvents.forEachIndexed { idx, sub ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        cornerRadius = 12.dp,
                        goldBorder = false,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sub.name} • ${sub.dateLabel}",
                                style = EventDeskTypography.bodyMedium,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { subEvents.removeAt(idx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove session", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSubEventName,
                        onValueChange = { newSubEventName = it },
                        placeholder = { Text("Add Haldi / Sangeet / Keynote...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            if (newSubEventName.isNotBlank()) {
                                subEvents.add(
                                    SubEvent(
                                        id = UUID.randomUUID().toString(),
                                        name = newSubEventName.trim(),
                                        dateLabel = startDate,
                                        timeLabel = "TBD",
                                        guestCount = guestCountText.toIntOrNull() ?: 150
                                    )
                                )
                                newSubEventName = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.goldAccent.copy(alpha = 0.2f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Add sub-event",
                            tint = tokens.goldText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Event Scope Selector
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("EVENT PRESETS & MODULES", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    StatusPill(label = "${selectedModules.size} ON", color = tokens.goldAccent, dotVisible = false)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MasterLibraryDefaults.defaultPresets.forEach { preset ->
                        Surface(
                            onClick = {
                                selectedModules.clear()
                                val filtered = preset.modules.filter { showHiddenModules || it in enabledGlobalModules }
                                selectedModules.addAll(filtered.ifEmpty { preset.modules.take(1) })
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.goldAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = preset.name,
                                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.goldText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                val displayedModules = if (showHiddenModules) ModuleId.entries else ModuleId.entries.filter { it in enabledGlobalModules }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayedModules.forEach { mod ->
                        val on = mod in selectedModules
                        Surface(
                            onClick = {
                                if (on) selectedModules.remove(mod) else selectedModules.add(mod)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (on) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (on) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (on) Icons.Rounded.Check else mod.icon,
                                    contentDescription = null,
                                    tint = if (on) Color(0xFF0B0F1A) else tokens.textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = mod.shortLabel,
                                    style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                                    color = if (on) Color(0xFF0B0F1A) else tokens.textPrimary
                                )
                            }
                        }
                    }
                }

                if (enabledGlobalModules.size < ModuleId.entries.size) {
                    TextButton(onClick = { showHiddenModules = !showHiddenModules }) {
                        Text(
                            text = if (showHiddenModules) "Hide globally disabled modules" else "Show hidden modules (${ModuleId.entries.size - enabledGlobalModules.size})",
                            color = tokens.goldText
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = requestClose,
                    modifier = Modifier
                        .weight(0.35f)
                        .height(48.dp)
                        .testTag("cancel_event_button")
                ) {
                    Text("Cancel", color = tokens.textMuted, fontWeight = FontWeight.SemiBold)
                }
                GoldPrimaryButton(
                    text = if (editingEvent == null) "Launch Event" else "Save Changes",
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSave(
                            editingEvent?.id,
                            title,
                            selectedCatId,
                            selectedCatLabel,
                            clientName,
                            clientPhone,
                            venue,
                            startDate,
                            endDate,
                            guestCountText.toIntOrNull() ?: 150,
                            budgetText.toLongOrNull() ?: 0L,
                            selectedModules.toList(),
                            subEvents.toList()
                        )
                    },
                    modifier = Modifier
                        .weight(0.65f)
                        .testTag("save_event_button")
                )
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
