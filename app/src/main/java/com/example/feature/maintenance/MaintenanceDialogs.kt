package com.example.feature.maintenance

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.database.ops.MaintenanceRecordEntity
import com.example.core.database.ops.VehicleComplianceEntity
import com.example.core.database.proof.ProofPhotoEntity
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.ui.components.DiscardChangesDialog
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.MoreDetailsSection
import com.example.ui.components.PhotoProofSection
import androidx.compose.foundation.layout.heightIn
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusEmerald
import java.util.Calendar

private val NON_DISMISS_DIALOG = DialogProperties(
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false
)

@Composable
fun LogMaintenanceFullDialog(
    existing: MaintenanceRecordEntity?,
    inventoryItems: List<InventoryMasterEntity>,
    onSave: (MaintenanceRecordEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    val returnableItems = remember(inventoryItems) {
        inventoryItems.filter { it.stockType != "ONE_TIME_CONSUMABLE" }
    }

    var category by remember {
        mutableStateOf(
            runCatching { MaintenanceCategory.valueOf(existing?.category ?: MaintenanceCategory.CATERING_EQUIPMENT.name) }
                .getOrDefault(MaintenanceCategory.CATERING_EQUIPMENT)
        )
    }
    var serviceType by remember {
        mutableStateOf(
            runCatching { ServiceType.valueOf(existing?.serviceType ?: ServiceType.REPAIR.name) }
                .getOrDefault(ServiceType.REPAIR)
        )
    }
    var linkedItem by remember(returnableItems) {
        mutableStateOf(returnableItems.firstOrNull { it.id == existing?.inventoryItemId })
    }
    var itemName by remember { mutableStateOf(existing?.itemName ?: "") }
    var qtyStr by remember { mutableStateOf(existing?.quantity?.takeIf { it > 0 }?.toString() ?: "") }
    var issueDesc by remember { mutableStateOf(existing?.issueDescription ?: "") }
    var workshopName by remember { mutableStateOf(existing?.workshopOrTechName ?: "") }
    var workshopPhone by remember { mutableStateOf(existing?.workshopPhone ?: "") }
    var estimatedCostStr by remember {
        mutableStateOf(if ((existing?.estimatedCost ?: 0.0) > 0.0) existing?.estimatedCost?.toLong().toString() else "")
    }
    var expectedReturnMs by remember {
        mutableStateOf<Long?>(existing?.expectedReturnDate)
    }
    var billPhotoUri by remember { mutableStateOf(existing?.billPhotoUri) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showDiscard by remember { mutableStateOf(false) }
    var showMoreDetails by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) billPhotoUri = uri.toString()
    }

    val isDirty = itemName != (existing?.itemName ?: "") ||
        issueDesc != (existing?.issueDescription ?: "") ||
        workshopName != (existing?.workshopOrTechName ?: "") ||
        estimatedCostStr.isNotEmpty()

    val requestClose = {
        if (isDirty) showDiscard = true else onDismiss()
    }

    if (showDiscard) {
        DiscardChangesDialog(
            onConfirmDiscard = {
                showDiscard = false
                onDismiss()
            },
            onKeepEditing = { showDiscard = false }
        )
    }

    Dialog(onDismissRequest = {}, properties = NON_DISMISS_DIALOG) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.backgroundBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existing == null) "Log Service / Repair" else "Edit Service Ticket",
                        style = EventDeskTypography.headlineLarge,
                        color = tokens.goldText
                    )
                    Text("Linked assets are auto-locked until marked completed", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
                IconButton(onClick = requestClose, modifier = Modifier.testTag("maintenance_form_close")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textPrimary)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item / Vehicle Name *") },
                    placeholder = { Text("e.g., 125 kVA Generator / WB-02-AB-1234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("maintenance_item_name_input")
                )

                OutlinedTextField(
                    value = issueDesc,
                    onValueChange = { issueDesc = it },
                    label = { Text("Issue Summary *") },
                    placeholder = { Text("e.g., Welding, wiring check, oil change") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("maintenance_issue_input")
                )

                EventDeskDropdownField(
                    label = "Service Type",
                    selectedText = serviceType.label,
                    options = ServiceType.entries,
                    optionLabel = { it.label },
                    onSelect = { serviceType = it },
                    testTag = "maintenance_service_type_dropdown"
                )

                MoreDetailsSection(
                    expanded = showMoreDetails,
                    onToggle = { showMoreDetails = !showMoreDetails },
                    testTag = "maintenance_more_details_toggle"
                ) {
                    EventDeskDropdownField(
                        label = "Category",
                        selectedText = category.label,
                        options = MaintenanceCategory.entries,
                        optionLabel = { it.label },
                        onSelect = { category = it },
                        testTag = "maintenance_category_dropdown"
                    )

                    val itemOptions = listOf<InventoryMasterEntity?>(null) + returnableItems
                    EventDeskDropdownField(
                        label = "Linked Stock Item (Auto-Lock)",
                        selectedText = linkedItem?.let { "${it.itemName} (Own ${it.totalOwnQty})" } ?: "None / External Vehicle",
                        options = itemOptions,
                        optionLabel = { it?.let { item -> "${item.itemName} (Own ${item.totalOwnQty} ${item.unit})" } ?: "None / External Vehicle" },
                        onSelect = { chosen ->
                            linkedItem = chosen
                            if (chosen != null && itemName.isBlank()) itemName = chosen.itemName
                        },
                        testTag = "maintenance_linked_item_dropdown"
                    )

                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it.filter(Char::isDigit) },
                        label = { Text("Qty") },
                        placeholder = { Text("e.g., 1") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = workshopName,
                            onValueChange = { workshopName = it },
                            label = { Text("Workshop / Technician") },
                            placeholder = { Text("e.g., Saha Engineering") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = workshopPhone,
                            onValueChange = { workshopPhone = it },
                            label = { Text("Workshop Phone") },
                            placeholder = { Text("e.g., 98300XXXXX") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = estimatedCostStr,
                            onValueChange = { estimatedCostStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Estimated Cost (₹)") },
                            placeholder = { Text("e.g., 2500") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    expectedReturnMs?.let { timeInMillis = it }
                                }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = Calendar.getInstance().apply {
                                            set(y, m, d, 18, 0, 0)
                                        }
                                        expectedReturnMs = picked.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = expectedReturnMs?.let { formatOpsDate(it) } ?: "Return Date",
                                color = tokens.textPrimary,
                                style = EventDeskTypography.labelMedium
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (billPhotoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = if (billPhotoUri != null) StatusEmerald else tokens.goldText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (billPhotoUri != null) "Photo Attached (Tap to change)" else "Attach Damage / Bill Photo",
                            color = tokens.textPrimary
                        )
                    }

                    if (billPhotoUri != null) {
                        AsyncImage(
                            model = billPhotoUri,
                            contentDescription = "Service photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Extra Notes") },
                        placeholder = { Text("Spare parts, warranty info...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = if (existing == null) "Save Ticket" else "Update Ticket",
                primaryEnabled = itemName.isNotBlank() && issueDesc.isNotBlank(),
                onPrimary = {
                    val now = System.currentTimeMillis()
                    onSave(
                        MaintenanceRecordEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = now,
                            updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            inventoryItemId = linkedItem?.id,
                            itemName = itemName.trim(),
                            category = category.name,
                            quantity = qtyStr.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            issueDescription = issueDesc.trim(),
                            serviceType = serviceType.name,
                            workshopOrTechName = workshopName.trim(),
                            workshopPhone = workshopPhone.trim(),
                            sentDate = existing?.sentDate ?: now,
                            expectedReturnDate = expectedReturnMs,
                            completedDate = existing?.completedDate,
                            estimatedCost = estimatedCostStr.toDoubleOrNull() ?: 0.0,
                            actualCost = existing?.actualCost ?: 0.0,
                            billPhotoUri = billPhotoUri,
                            status = existing?.status ?: MaintenanceStatus.IN_SERVICE.name,
                            notes = notes.trim()
                        )
                    )
                },
                onCancel = requestClose,
                primaryTestTag = "maintenance_save_button"
            )
        }
    }
}

@Composable
fun CompleteMaintenanceDialog(
    record: MaintenanceRecordEntity,
    onConfirm: (actualCost: Double, billPhotoUri: String?, note: String) -> Unit,
    onDismiss: () -> Unit,
    proofPhotos: List<ProofPhotoEntity> = emptyList(),
    onCaptureProofPhoto: ((Uri, String) -> Unit)? = null,
    onDeleteProofPhoto: ((ProofPhotoEntity) -> Unit)? = null,
    onToast: (String) -> Unit = {}
) {
    val tokens = EventDeskTokens.current
    var costStr by remember {
        mutableStateOf(
            if (record.estimatedCost > 0.0) record.estimatedCost.toLong().toString() else ""
        )
    }
    var photoUri by remember { mutableStateOf(record.billPhotoUri) }
    var note by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) photoUri = uri.toString()
    }

    Dialog(onDismissRequest = {}, properties = NON_DISMISS_DIALOG) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 700.dp),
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
                    Text("Mark Completed", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    Text("${record.itemName} (Qty ${record.quantity})", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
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
                Text(
                    text = if (record.inventoryItemId != null) {
                        "Linked stock (${record.quantity}) will unlock automatically and the final cost will be logged to Business Expenses."
                    } else {
                        "The final bill cost will automatically be recorded in Business Expenses."
                    },
                    style = EventDeskTypography.bodyMedium,
                    color = tokens.textMuted
                )

                OutlinedTextField(
                    value = costStr,
                    onValueChange = { costStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Final Actual Cost (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("complete_maintenance_cost_input")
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
                    Text(if (photoUri != null) "Bill Photo Attached" else "Attach Final Bill Photo", color = tokens.textPrimary)
                }

                if (onCaptureProofPhoto != null) {
                    PhotoProofSection(
                        title = "Before / After Repair Proof",
                        beforeLabel = "Before (Fault)",
                        afterLabel = "After (Repaired)",
                        photos = proofPhotos,
                        onPhotoCaptured = onCaptureProofPhoto,
                        onDeletePhoto = { onDeleteProofPhoto?.invoke(it) },
                        onToast = onToast
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Completion Note (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            EventDeskSheetActions(
                primaryLabel = "Complete & Unlock",
                onPrimary = { onConfirm(costStr.toDoubleOrNull() ?: 0.0, photoUri, note.trim()) },
                onCancel = onDismiss,
                primaryTestTag = "complete_maintenance_save_button"
            )
        }
    }
}

@Composable
fun VehicleComplianceEditorDialog(
    existing: VehicleComplianceEntity?,
    onSave: (VehicleComplianceEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    var vehicleNumber by remember { mutableStateOf(existing?.vehicleNumber ?: "") }
    var vehicleLabel by remember { mutableStateOf(existing?.vehicleLabel ?: "") }
    var docType by remember {
        mutableStateOf(
            runCatching { ComplianceDocType.valueOf(existing?.documentType ?: ComplianceDocType.INSURANCE.name) }
                .getOrDefault(ComplianceDocType.INSURANCE)
        )
    }
    var docNumber by remember { mutableStateOf(existing?.documentNumber ?: "") }
    var expiryDateMs by remember {
        mutableLongStateOf(existing?.expiryDate ?: (System.currentTimeMillis() + 30L * 86_400_000L))
    }
    var reminderDays by remember { mutableStateOf((existing?.reminderDaysBefore ?: 15).toString()) }
    var renewalCost by remember {
        mutableStateOf(if ((existing?.renewalCost ?: 0.0) > 0.0) existing?.renewalCost?.toLong().toString() else "")
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    Dialog(onDismissRequest = {}, properties = NON_DISMISS_DIALOG) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Add Vehicle Document" else "Edit Document",
                    style = EventDeskTypography.headlineLarge,
                    color = tokens.goldText
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }

            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vehicleNumber,
                        onValueChange = { vehicleNumber = it.uppercase() },
                        label = { Text("Vehicle No. *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("compliance_vehicle_no_input")
                    )
                    OutlinedTextField(
                        value = vehicleLabel,
                        onValueChange = { vehicleLabel = it },
                        label = { Text("Vehicle Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                EventDeskDropdownField(
                    label = "Document Type",
                    selectedText = docType.label,
                    options = ComplianceDocType.entries,
                    optionLabel = { it.label },
                    onSelect = { docType = it },
                    testTag = "compliance_doc_type_dropdown"
                )

                OutlinedTextField(
                    value = docNumber,
                    onValueChange = { docNumber = it },
                    label = { Text("Policy / Certificate Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = expiryDateMs }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply { set(y, m, d, 23, 59, 0) }
                                expiryDateMs = picked.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Expiry Date: ${formatOpsDate(expiryDateMs)}", color = tokens.textPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reminderDays,
                        onValueChange = { reminderDays = it.filter(Char::isDigit) },
                        label = { Text("Remind Days Before") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = renewalCost,
                        onValueChange = { renewalCost = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Renewal Cost (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            EventDeskSheetActions(
                primaryLabel = "Save Document",
                primaryEnabled = vehicleNumber.isNotBlank(),
                onPrimary = {
                    onSave(
                        VehicleComplianceEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            vehicleId = existing?.vehicleId,
                            vehicleNumber = vehicleNumber.trim().uppercase(),
                            vehicleLabel = vehicleLabel.trim().ifBlank { vehicleNumber.trim().uppercase() },
                            documentType = docType.name,
                            documentNumber = docNumber.trim(),
                            expiryDate = expiryDateMs,
                            reminderDaysBefore = reminderDays.toIntOrNull()?.coerceAtLeast(1) ?: 15,
                            renewalCost = renewalCost.toDoubleOrNull() ?: 0.0,
                            notes = notes.trim()
                        )
                    )
                },
                onCancel = onDismiss,
                primaryTestTag = "compliance_save_button"
            )
        }
    }
}
