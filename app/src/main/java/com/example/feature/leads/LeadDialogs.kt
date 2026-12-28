package com.example.feature.leads

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.crm.LeadEntity
import com.example.core.database.crm.QuotePackageEntity
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.db.SeedData
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.QuotePdfGenerator
import com.example.core.types.SyncStatus
import com.example.ui.components.DiscardChangesDialog
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.ModalSheetHeader
import com.example.ui.components.MoreDetailsSection
import com.example.ui.components.SavedSignaturePreviewRow
import com.example.ui.components.SignaturePadDialog
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import kotlin.math.roundToLong

private fun filterLeadDecimal(raw: String): String {
    val cleaned = raw.filter { it.isDigit() || it == '.' }
    val dotIdx = cleaned.indexOf('.')
    return if (dotIdx == -1) cleaned
    else cleaned.substring(0, dotIdx + 1) + cleaned.substring(dotIdx + 1).replace(".", "").take(2)
}

private fun Double?.blankIfZero(): String {
    if (this == null || this <= 0.0) return ""
    return if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()
}

@Composable
private fun leadFieldColors() = EventDeskTokens.current.let { tokens ->
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.goldAccent,
        unfocusedBorderColor = tokens.glassBorder,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedLabelColor = tokens.goldText,
        unfocusedLabelColor = tokens.textMuted,
        focusedContainerColor = tokens.glassFill,
        unfocusedContainerColor = tokens.glassFill
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditLeadDialog(
    editingLead: LeadEntity?,
    isOwner: Boolean,
    activeActorCode: String,
    onSave: (LeadEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var clientName by remember(editingLead?.id) { mutableStateOf(editingLead?.clientName.orEmpty()) }
    var phone by remember(editingLead?.id) { mutableStateOf(editingLead?.phone.orEmpty()) }
    var eventType by remember(editingLead?.id) { mutableStateOf(editingLead?.eventType ?: "Wedding") }
    var preferredDate by remember(editingLead?.id) { mutableStateOf(editingLead?.preferredDate) }
    var guestCountText by remember(editingLead?.id) {
        mutableStateOf(editingLead?.guestCount?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var venue by remember(editingLead?.id) { mutableStateOf(editingLead?.venue.orEmpty()) }
    var budgetText by remember(editingLead?.id) { mutableStateOf(editingLead?.estimatedBudget.blankIfZero()) }
    var followUpDate by remember(editingLead?.id) { mutableStateOf(editingLead?.followUpDate) }
    var source by remember(editingLead?.id) { mutableStateOf(editingLead?.source ?: "WhatsApp") }
    var stage by remember(editingLead?.id) { mutableStateOf(editingLead?.stage ?: "New Inquiry") }
    var notes by remember(editingLead?.id) { mutableStateOf(editingLead?.notes.orEmpty()) }

    var showMore by remember(editingLead?.id) {
        mutableStateOf(
            editingLead != null && (
                editingLead.venue.isNotBlank() ||
                    !editingLead.followUpDate.isNullOrBlank() ||
                    editingLead.notes.isNotBlank() ||
                    (isOwner && (editingLead.estimatedBudget ?: 0.0) > 0.0)
                )
        )
    }
    var activeDatePickerTarget by remember { mutableStateOf<String?>(null) } // "preferred" | "followup"
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(
        editingLead, clientName, phone, eventType, preferredDate, guestCountText,
        venue, budgetText, followUpDate, source, stage, notes
    ) {
        if (editingLead == null) {
            clientName.isNotBlank() || phone.isNotBlank() || guestCountText.isNotBlank() ||
                venue.isNotBlank() || budgetText.isNotBlank() || notes.isNotBlank()
        } else {
            clientName != editingLead.clientName || phone != editingLead.phone ||
                eventType != editingLead.eventType || preferredDate != editingLead.preferredDate ||
                guestCountText != editingLead.guestCount?.takeIf { it > 0 }?.toString().orEmpty() ||
                venue != editingLead.venue || budgetText != editingLead.estimatedBudget.blankIfZero() ||
                followUpDate != editingLead.followUpDate || source != editingLead.source ||
                stage != editingLead.stage || notes != editingLead.notes
        }
    }

    fun requestClose() {
        if (hasUnsavedChanges) showDiscardConfirm = true else onDismiss()
    }

    Dialog(
        onDismissRequest = ::requestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .heightIn(max = 720.dp)
        ) {
            ModalSheetHeader(
                title = if (editingLead == null) "Add Inquiry Lead" else "Edit Lead",
                subtitle = "Simple inquiry details — add budget & follow-up anytime",
                onClose = ::requestClose,
                closeTestTag = "lead_dialog_close"
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client Name *") },
                    placeholder = { Text("e.g., Ananya Chatterjee") },
                    singleLine = true,
                    colors = leadFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lead_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp") },
                    placeholder = { Text("+91 98XXX XXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = leadFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lead_phone_input")
                )

                EventDeskDropdownField(
                    label = "Event Type",
                    selectedText = eventType,
                    options = LEAD_EVENT_TYPES,
                    optionLabel = { it },
                    onSelect = { eventType = it },
                    testTag = "lead_event_type_dropdown"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { activeDatePickerTarget = "preferred" },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.glassFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("lead_preferred_date_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Preferred Date", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                Text(LeadDateUtils.formatDisplay(preferredDate), style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = guestCountText,
                        onValueChange = { guestCountText = it.filter(Char::isDigit).take(6) },
                        label = { Text("Guests") },
                        placeholder = { Text("e.g., 300") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = leadFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("lead_guests_input")
                    )
                }

                MoreDetailsSection(
                    expanded = showMore,
                    onToggle = { showMore = !showMore },
                    collapsedLabel = "More Details (Optional)",
                    testTag = "lead_more_details_toggle"
                ) {
                    OutlinedTextField(
                        value = venue,
                        onValueChange = { venue = it },
                        label = { Text("Venue / City") },
                        placeholder = { Text("e.g., Royal Garden Banquet") },
                        singleLine = true,
                        colors = leadFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isOwner) {
                        OutlinedTextField(
                            value = budgetText,
                            onValueChange = { budgetText = filterLeadDecimal(it) },
                            label = { Text("Estimated Budget ₹ (Owner Only)") },
                            placeholder = { Text("Leave blank if undecided") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = leadFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lead_budget_input")
                        )
                    }

                    Surface(
                        onClick = { activeDatePickerTarget = "followup" },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.glassFill,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("lead_followup_date_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Follow-Up Date", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                Text(LeadDateUtils.formatDisplay(followUpDate), style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            }
                            if (!followUpDate.isNullOrBlank()) {
                                TextButton(onClick = { followUpDate = null }) {
                                    Text("Clear", color = tokens.textMuted)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EventDeskDropdownField(
                                label = "Lead Source",
                                selectedText = source,
                                options = LEAD_SOURCES,
                                optionLabel = { it },
                                onSelect = { source = it }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EventDeskDropdownField(
                                label = "Stage",
                                selectedText = stage,
                                options = LEAD_STAGES,
                                optionLabel = { it },
                                onSelect = { stage = it }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Client Requirements / Notes") },
                        placeholder = { Text("Menu preferences, decor theme, timings...") },
                        minLines = 2,
                        colors = leadFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = if (editingLead == null) "Save Lead" else "Update Lead",
                primaryEnabled = clientName.trim().isNotEmpty(),
                onCancel = ::requestClose,
                onPrimary = {
                    val entity = LeadEntity(
                        id = editingLead?.id.orEmpty(),
                        workspaceId = editingLead?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = editingLead?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                        updatedAt = System.currentTimeMillis(),
                        updatedBy = activeActorCode,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        clientName = clientName.trim(),
                        phone = phone.trim(),
                        eventType = eventType,
                        preferredDate = preferredDate,
                        guestCount = guestCountText.toIntOrNull()?.takeIf { it > 0 },
                        venue = venue.trim(),
                        estimatedBudget = if (isOwner) budgetText.toDoubleOrNull()?.takeIf { it > 0.0 } else editingLead?.estimatedBudget,
                        stage = stage,
                        followUpDate = followUpDate,
                        source = source,
                        notes = notes.trim(),
                        convertedEventId = editingLead?.convertedEventId
                    )
                    onSave(entity)
                },
                primaryTestTag = "lead_save_button",
                cancelTestTag = "lead_cancel_button"
            )
        }
    }

    activeDatePickerTarget?.let { target ->
        val currentIso = if (target == "preferred") preferredDate else followUpDate
        val initialMillis = LeadDateUtils.isoToEpoch(currentIso) ?: System.currentTimeMillis()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDatePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    val chosen = pickerState.selectedDateMillis?.let(LeadDateUtils::epochToIso)
                    if (target == "preferred") preferredDate = chosen else followUpDate = chosen
                    activeDatePickerTarget = null
                }) {
                    Text("Select", color = tokens.goldText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePickerTarget = null }) {
                    Text("Cancel", color = tokens.textMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDiscardConfirm) {
        DiscardChangesDialog(
            onConfirmDiscard = {
                showDiscardConfirm = false
                onDismiss()
            },
            onKeepEditing = { showDiscardConfirm = false }
        )
    }
}

private data class TierDraft(
    val id: String,
    val tierName: String,
    val perPlateText: String,
    val totalAmountText: String,
    val includedSummary: String,
    val isSelected: Boolean
)

@Composable
fun QuotePackagesDialog(
    lead: LeadEntity,
    existingPackages: List<QuotePackageEntity>,
    businessName: String,
    businessId: String,
    isOwner: Boolean,
    shareLanguage: AppLanguage,
    activeActorCode: String,
    onSavePackages: (List<QuotePackageEntity>, Boolean) -> Unit,
    onConvertWithChoice: (List<QuotePackageEntity>, QuotePackageEntity) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit,
    clientSignature: DocumentSignatureEntity? = null,
    onSaveClientSignature: ((signerName: String, bitmap: android.graphics.Bitmap) -> Unit)? = null,
    onDeleteClientSignature: ((String) -> Unit)? = null
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    var showClientSignPad by remember { mutableStateOf(false) }

    val drafts = remember(lead.id, existingPackages) {
        mutableStateListOf<TierDraft>().apply {
            QUOTE_TIER_NAMES.forEach { tier ->
                val ex = existingPackages.firstOrNull { it.tierName.equals(tier, true) }
                add(
                    TierDraft(
                        id = ex?.id.orEmpty(),
                        tierName = tier,
                        perPlateText = ex?.perPlateRate.blankIfZero(),
                        totalAmountText = ex?.totalPackageAmount.blankIfZero(),
                        includedSummary = ex?.includedSummary.orEmpty(),
                        isSelected = ex?.isSelected ?: false
                    )
                )
            }
        }
    }

    var selectedTierIdx by remember {
        mutableIntStateOf(drafts.indexOfFirst { it.isSelected }.takeIf { it >= 0 } ?: 1) // default Gold
    }

    fun toEntities(): List<QuotePackageEntity> = drafts.map { d ->
        val ex = existingPackages.firstOrNull { it.tierName.equals(d.tierName, true) }
        QuotePackageEntity(
            id = d.id,
            workspaceId = ex?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = ex?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = System.currentTimeMillis(),
            updatedBy = activeActorCode,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            leadId = lead.id,
            tierName = d.tierName,
            perPlateRate = if (isOwner) d.perPlateText.toDoubleOrNull()?.takeIf { it > 0.0 } else ex?.perPlateRate,
            totalPackageAmount = if (isOwner) d.totalAmountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 else (ex?.totalPackageAmount ?: 0.0),
            includedSummary = d.includedSummary.trim(),
            isSelected = d.isSelected
        )
    }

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
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .heightIn(max = 760.dp)
        ) {
            ModalSheetHeader(
                title = "3-Tier Quote • ${lead.clientName}",
                subtitle = "${lead.eventType} • ${lead.guestCount?.let { "$it guests" } ?: "Guests TBD"}",
                onClose = onDismiss,
                closeTestTag = "quote_dialog_close"
            )

            // Tier selector pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                drafts.forEachIndexed { idx, draft ->
                    val active = idx == selectedTierIdx
                    Surface(
                        onClick = { selectedTierIdx = idx },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) tokens.goldAccent else tokens.chipFill,
                        border = BorderStroke(
                            1.dp,
                            when {
                                active -> tokens.goldAccent
                                draft.isSelected -> StatusEmerald
                                else -> tokens.subtleBorder
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("quote_tier_tab_${draft.tierName.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (draft.isSelected) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = "Selected",
                                    tint = if (active) Color(0xFF0B0F1A) else StatusEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = draft.tierName,
                                style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color(0xFF0B0F1A) else tokens.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            val current = drafts[selectedTierIdx]

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isOwner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = current.perPlateText,
                            onValueChange = { raw ->
                                val filtered = filterLeadDecimal(raw)
                                val rate = filtered.toDoubleOrNull()
                                val autoTotal = if (rate != null && lead.guestCount != null && lead.guestCount > 0) {
                                    (rate * lead.guestCount).roundToLong().toString()
                                } else current.totalAmountText
                                drafts[selectedTierIdx] = current.copy(
                                    perPlateText = filtered,
                                    totalAmountText = if (current.totalAmountText.isBlank() || (rate != null && lead.guestCount != null && lead.guestCount > 0)) autoTotal else current.totalAmountText
                                )
                            },
                            label = { Text("Per-Plate ₹") },
                            placeholder = { Text("Optional") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = leadFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quote_per_plate_input")
                        )

                        OutlinedTextField(
                            value = current.totalAmountText,
                            onValueChange = { raw ->
                                drafts[selectedTierIdx] = current.copy(totalAmountText = filterLeadDecimal(raw))
                            },
                            label = { Text("Total Package ₹") },
                            placeholder = { Text("Enter total") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = leadFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("quote_total_input")
                        )
                    }
                } else {
                    Surface(
                        color = StatusAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Package pricing is Owner-only. You can review included service highlights below.",
                            style = EventDeskTypography.labelSmall,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = current.includedSummary,
                    onValueChange = { drafts[selectedTierIdx] = current.copy(includedSummary = it) },
                    readOnly = !isOwner,
                    label = { Text("${current.tierName} Included Highlights") },
                    placeholder = { Text("One line per highlight:\nMenu tier\nDecor & lighting\nSound / DJ\nHospitality staff") },
                    minLines = 4,
                    colors = leadFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quote_highlights_input")
                )

                if (isOwner) {
                    Surface(
                        onClick = {
                            for (i in drafts.indices) {
                                drafts[i] = drafts[i].copy(isSelected = i == selectedTierIdx)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (current.isSelected) StatusEmerald.copy(alpha = 0.18f) else tokens.chipFill,
                        border = BorderStroke(1.dp, if (current.isSelected) StatusEmerald else tokens.subtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (current.isSelected) StatusEmerald else tokens.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (current.isSelected) "${current.tierName} marked as Client's Choice"
                                else "Mark ${current.tierName} as Client's Choice",
                                style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (current.isSelected) StatusEmerald else tokens.textPrimary
                            )
                        }
                    }
                }

                // Client Signature for Quote Approval
                if (onSaveClientSignature != null) {
                    if (clientSignature != null) {
                        SavedSignaturePreviewRow(
                            signature = clientSignature,
                            onResign = { showClientSignPad = true },
                            onDelete = { onDeleteClientSignature?.invoke(clientSignature.id) }
                        )
                    } else {
                        Surface(
                            onClick = { showClientSignPad = true },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.chipFill,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("quote_capture_client_signature_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Draw, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Capture Client Signature (${current.tierName})",
                                    style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                }

                // Generate 3-Tier Quote PDF button
                Surface(
                    onClick = {
                        val entities = toEntities()
                        runCatching {
                            val pdf = QuotePdfGenerator.generateThreeTierQuotePdf(
                                context = context,
                                businessName = businessName,
                                businessId = businessId,
                                lead = lead,
                                packages = entities,
                                language = shareLanguage,
                                includePrices = isOwner,
                                clientSignature = clientSignature
                            )
                            QuotePdfGenerator.sharePdf(context, pdf, "${lead.clientName} - 3-Tier Quote")
                        }.onFailure {
                            onToast("Unable to generate Quote PDF")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.goldAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("generate_quote_pdf_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Generate 3-Tier Quote PDF (${shareLanguage.englishName})",
                            style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.goldText
                        )
                    }
                }

                if (isOwner && lead.convertedEventId.isNullOrBlank()) {
                    GoldPrimaryButton(
                        text = "Mark ${current.tierName} & Convert to Event",
                        onClick = {
                            for (i in drafts.indices) {
                                drafts[i] = drafts[i].copy(isSelected = i == selectedTierIdx)
                            }
                            val entities = toEntities()
                            val chosen = entities[selectedTierIdx]
                            onConvertWithChoice(entities, chosen)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quote_convert_event_button"),
                        leadingContent = {
                            Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                        }
                    )
                }
            }

            if (isOwner) {
                EventDeskSheetActions(
                    primaryLabel = "Save Quote Tiers",
                    onCancel = onDismiss,
                    onPrimary = {
                        onSavePackages(toEntities(), true)
                    },
                    primaryTestTag = "quote_save_button",
                    cancelTestTag = "quote_cancel_button"
                )
            } else {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", color = tokens.goldText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showClientSignPad && onSaveClientSignature != null) {
        val activeTierName = drafts.getOrNull(selectedTierIdx)?.tierName ?: "Quote"
        SignaturePadDialog(
            title = "Client Signature • $activeTierName",
            subtitle = "Confirms ${lead.clientName}'s acceptance on the quote PDF",
            initialSignerName = clientSignature?.signerName ?: lead.clientName,
            initialRole = "Client",
            allowedRoles = listOf("Client"),
            roleLocked = true,
            onSave = { name, _, bmp ->
                onSaveClientSignature(name, bmp)
                showClientSignPad = false
            },
            onDismiss = { showClientSignPad = false }
        )
    }
}

@Composable
fun ConfirmLeadDeleteDialog(
    leadName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.bgBottom,
        title = { Text("Delete lead inquiry?", style = EventDeskTypography.titleLarge, color = tokens.textPrimary) },
        text = { Text("Remove $leadName and all linked quotation packages?", style = EventDeskTypography.bodyMedium, color = tokens.textMuted) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = Color.White),
                modifier = Modifier.testTag("lead_delete_confirm_button")
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = tokens.goldText, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
