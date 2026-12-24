package com.example.feature.finance.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.database.finance.ClientQuotationEntity
import com.example.core.database.finance.PaymentSlabEntity
import com.example.core.database.finance.StaffAttendanceEntity
import com.example.core.db.SeedData
import com.example.core.types.AppRole
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import com.example.feature.finance.domain.LedgerCategory
import com.example.feature.finance.domain.PaymentMode
import com.example.feature.finance.domain.QuotationStatus
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusEmerald

@Composable
fun QuotationEditorDialog(
    event: EventRecord,
    existing: ClientQuotationEntity?,
    onDismiss: () -> Unit,
    onSave: (ClientQuotationEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    var qNo by remember { mutableStateOf(existing?.quotationNumber ?: "QT-2026-${(101..999).random()}") }
    var invNo by remember { mutableStateOf(existing?.invoiceNumber ?: "INV-2026-${(101..999).random()}") }
    var clientName by remember { mutableStateOf(existing?.clientName ?: event.clientName) }
    var clientPhone by remember { mutableStateOf(existing?.clientPhone ?: event.clientPhone) }
    var clientAddr by remember { mutableStateOf(existing?.clientAddress ?: event.venue) }
    var baseAmt by remember { mutableStateOf((existing?.basePackageAmount ?: event.totalBudget).toString()) }
    var plateRate by remember { mutableStateOf((existing?.extraPlateRate ?: 850L).toString()) }
    var discount by remember { mutableStateOf((existing?.discountAmount ?: 0L).toString()) }
    var gstEnabled by remember { mutableStateOf(existing?.gstEnabled ?: true) }
    var gstPct by remember { mutableStateOf((existing?.gstPercent ?: 18.0).toString()) }
    var terms by remember { mutableStateOf(existing?.termsAndNotes ?: "Balance payable on final actuals.") }
    var status by remember { mutableStateOf(existing?.status ?: QuotationStatus.DRAFT.name) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogHeader("Client Quotation & GST", onDismiss)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qNo, { qNo = it }, label = { Text("Quote #") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(invNo, { invNo = it }, label = { Text("Invoice #") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(clientName, { clientName = it }, label = { Text("Client Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(clientPhone, { clientPhone = it }, label = { Text("Client Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(clientAddr, { clientAddr = it }, label = { Text("Client Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        baseAmt, { baseAmt = it.filter(Char::isDigit) },
                        label = { Text("Base Package ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        plateRate, { plateRate = it.filter(Char::isDigit) },
                        label = { Text("Extra Plate ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        discount, { discount = it.filter(Char::isDigit) },
                        label = { Text("Discount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        gstPct, { gstPct = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("GST %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Apply GST on Invoice", style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                    Switch(checked = gstEnabled, onCheckedChange = { gstEnabled = it })
                }
                val activeStatus = runCatching { QuotationStatus.valueOf(status) }.getOrDefault(QuotationStatus.DRAFT)
                EventDeskDropdownField(
                    label = "Quotation Status",
                    selectedText = activeStatus.label,
                    options = QuotationStatus.entries,
                    optionLabel = { it.label },
                    onSelect = { status = it.name },
                    testTag = "quotation_status_dropdown"
                )
                OutlinedTextField(terms, { terms = it }, label = { Text("Terms & Notes") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                GoldPrimaryButton(
                    text = "Save Quotation",
                    onClick = {
                        onSave(
                            ClientQuotationEntity(
                                id = existing?.id ?: "",
                                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                                updatedAt = System.currentTimeMillis(),
                                updatedBy = SeedData.OWNER_BUSINESS_ID,
                                syncStatus = SyncStatus.PENDING.name,
                                isDeleted = false,
                                eventId = event.id,
                                quotationNumber = qNo.trim().ifBlank { "QT-2026-001" },
                                invoiceNumber = invNo.trim().ifBlank { "INV-2026-001" },
                                clientName = clientName.trim(),
                                clientPhone = clientPhone.trim(),
                                clientAddress = clientAddr.trim(),
                                basePackageAmount = baseAmt.toLongOrNull() ?: 0L,
                                extraPlateRate = plateRate.toLongOrNull() ?: 0L,
                                discountAmount = discount.toLongOrNull() ?: 0L,
                                gstEnabled = gstEnabled,
                                gstPercent = (gstPct.toDoubleOrNull() ?: 18.0).coerceIn(0.0, 40.0),
                                termsAndNotes = terms.trim(),
                                status = status
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PaymentSlabDialog(
    eventId: String,
    quotationId: String,
    onDismiss: () -> Unit,
    onSave: (PaymentSlabEntity) -> Unit
) {
    var title by remember { mutableStateOf("Milestone Installment") }
    var pct by remember { mutableStateOf("30") }
    var amount by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("28 Dec 2026") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogHeader("Add Payment Slab", onDismiss)
                OutlinedTextField(title, { title = it }, label = { Text("Slab Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        pct, { pct = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("%") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(0.4f)
                    )
                    OutlinedTextField(
                        amount, { amount = it.filter(Char::isDigit) },
                        label = { Text("Expected ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(0.6f)
                    )
                }
                OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                GoldPrimaryButton(
                    text = "Save Slab",
                    enabled = title.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L,
                    onClick = {
                        onSave(
                            PaymentSlabEntity(
                                id = "",
                                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                                updatedAt = System.currentTimeMillis(),
                                updatedBy = SeedData.OWNER_BUSINESS_ID,
                                syncStatus = SyncStatus.PENDING.name,
                                isDeleted = false,
                                eventId = eventId,
                                quotationId = quotationId,
                                slabTitle = title.trim(),
                                percent = pct.toDoubleOrNull() ?: 0.0,
                                expectedAmount = amount.toLongOrNull() ?: 0L,
                                dueDate = dueDate.trim(),
                                isPaid = false
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun LedgerEntryDialog(
    defaultCategory: LedgerCategory = LedgerCategory.CLIENT_PAYMENT,
    defaultPartyName: String = "",
    defaultAmount: Long = 0L,
    dialogTitle: String = "Record Ledger Entry",
    onDismiss: () -> Unit,
    onSubmit: (
        category: LedgerCategory,
        partyName: String,
        amount: Long,
        paymentMode: PaymentMode,
        note: String,
        billPhotoUri: String?
    ) -> Unit
) {
    val tokens = EventDeskTokens.current
    var category by remember { mutableStateOf(defaultCategory) }
    var partyName by remember { mutableStateOf(defaultPartyName) }
    var amountText by remember { mutableStateOf(if (defaultAmount > 0L) defaultAmount.toString() else "") }
    var mode by remember { mutableStateOf(PaymentMode.UPI) }
    var note by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        photoUri = uri?.toString()
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogHeader(dialogTitle, onDismiss)
                EventDeskDropdownField(
                    label = "Category",
                    selectedText = category.label,
                    options = LedgerCategory.entries,
                    optionLabel = { it.label },
                    onSelect = { category = it },
                    testTag = "ledger_category_dropdown"
                )
                OutlinedTextField(partyName, { partyName = it }, label = { Text("Party / Vendor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    amountText, { amountText = it.filter(Char::isDigit) },
                    label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                EventDeskDropdownField(
                    label = "Payment Mode",
                    selectedText = mode.label,
                    options = PaymentMode.entries,
                    optionLabel = { it.label },
                    onSelect = { mode = it },
                    testTag = "payment_mode_dropdown"
                )
                OutlinedTextField(note, { note = it }, label = { Text("Reference Note / Bill #") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Surface(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, if (photoUri != null) StatusEmerald else tokens.subtleBorder),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (photoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Attach receipt photo",
                            tint = if (photoUri != null) StatusEmerald else tokens.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (photoUri != null) "Bill photo attached" else "Attach Receipt Photo (Optional)",
                            style = EventDeskTypography.labelMedium,
                            color = if (photoUri != null) StatusEmerald else tokens.textPrimary
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                GoldPrimaryButton(
                    text = "Save Payment Entry",
                    enabled = (amountText.toLongOrNull() ?: 0L) > 0L,
                    onClick = {
                        onSubmit(
                            category,
                            partyName.ifBlank { category.label },
                            amountText.toLongOrNull() ?: 0L,
                            mode,
                            note,
                            photoUri
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PettyCashHandoverDialog(
    events: List<EventRecord>,
    defaultEventId: String,
    onDismiss: () -> Unit,
    onSubmit: (eventId: String, role: AppRole, name: String, amount: Long, notes: String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val supervisorRoles = listOf(AppRole.KITCHEN_SUPERVISOR, AppRole.DECOR_STOCK_SUPERVISOR, AppRole.LOGISTICS_SUPERVISOR)
    var selectedEventId by remember { mutableStateOf(defaultEventId) }
    var selectedRole by remember { mutableStateOf(AppRole.KITCHEN_SUPERVISOR) }
    var supName by remember { mutableStateOf("Suman Ghosh") }
    var amountText by remember { mutableStateOf("10000") }
    var notes by remember { mutableStateOf("Event field float") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogHeader("Hand Over Petty Cash", onDismiss)
                if (events.size > 1) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        events.forEach { ev ->
                            FinanceChip(ev.title.take(18), selectedEventId == ev.id) { selectedEventId = ev.id }
                        }
                    }
                }
                EventDeskDropdownField(
                    label = "Supervisor Role",
                    selectedText = selectedRole.title,
                    options = supervisorRoles,
                    optionLabel = { it.title },
                    onSelect = { role ->
                        selectedRole = role
                        supName = when (role) {
                            AppRole.KITCHEN_SUPERVISOR -> "Suman Ghosh"
                            AppRole.DECOR_STOCK_SUPERVISOR -> "Ananya Roy"
                            else -> "Rajesh Verma"
                        }
                    },
                    testTag = "supervisor_role_dropdown"
                )
                OutlinedTextField(supName, { supName = it }, label = { Text("Supervisor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    amountText, { amountText = it.filter(Char::isDigit) },
                    label = { Text("Cash Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(notes, { notes = it }, label = { Text("Purpose / Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                GoldPrimaryButton(
                    text = "Issue Float",
                    enabled = (amountText.toLongOrNull() ?: 0L) > 0L,
                    onClick = { onSubmit(selectedEventId, selectedRole, supName, amountText.toLongOrNull() ?: 0L, notes) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun StaffAttendanceDialog(
    eventId: String,
    existing: StaffAttendanceEntity? = null,
    onDismiss: () -> Unit,
    onSave: (StaffAttendanceEntity) -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existing?.staffName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var role by remember { mutableStateOf(existing?.staffRole ?: "Steward") }
    var date by remember { mutableStateOf(existing?.shiftDate ?: "24 Dec 2026") }
    var wage by remember { mutableStateOf((existing?.dailyWage ?: 1200L).toString()) }
    var ot by remember { mutableStateOf((existing?.overtimeAmount ?: 0L).toString()) }
    var adv by remember { mutableStateOf((existing?.advancePaid ?: 0L).toString()) }
    var isPresent by remember { mutableStateOf(existing?.isPresent ?: true) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogHeader(if (existing == null) "Add Staff Shift" else "Edit Staff Shift", onDismiss)
                OutlinedTextField(name, { name = it }, label = { Text("Staff Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventDeskDropdownField(
                        label = "Staff Role",
                        selectedText = role,
                        options = listOf("Head Cook", "Sous Chef", "Steward", "Cleaner", "Decorator", "Electrician", "Sound Tech", "Driver", "Coordinator"),
                        optionLabel = { it },
                        onSelect = { role = it },
                        modifier = Modifier.weight(1.1f),
                        testTag = "staff_role_dropdown"
                    )
                    OutlinedTextField(date, { date = it }, label = { Text("Shift Date") }, singleLine = true, modifier = Modifier.weight(0.9f))
                }
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(wage, { wage = it.filter(Char::isDigit) }, label = { Text("Wage ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(ot, { ot = it.filter(Char::isDigit) }, label = { Text("OT ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(adv, { adv = it.filter(Char::isDigit) }, label = { Text("Adv ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Marked Present", style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                    Switch(checked = isPresent, onCheckedChange = { isPresent = it })
                }
                GoldPrimaryButton(
                    text = "Save Attendance",
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSave(
                            StaffAttendanceEntity(
                                id = existing?.id ?: "",
                                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                                updatedAt = System.currentTimeMillis(),
                                updatedBy = SeedData.OWNER_BUSINESS_ID,
                                syncStatus = SyncStatus.PENDING.name,
                                isDeleted = false,
                                eventId = eventId,
                                staffName = name.trim(),
                                phone = phone.trim(),
                                staffRole = role.trim(),
                                shiftDate = date.trim(),
                                dailyWage = wage.toLongOrNull() ?: 0L,
                                overtimeAmount = ot.toLongOrNull() ?: 0L,
                                advancePaid = adv.toLongOrNull() ?: 0L,
                                isPresent = isPresent,
                                isSettled = existing?.isSettled ?: false
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun DialogHeader(title: String, onDismiss: () -> Unit) {
    val tokens = EventDeskTokens.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = EventDeskTypography.titleLarge, color = tokens.goldText)
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
        }
    }
}

@Composable
internal fun FinanceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = EventDeskTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.goldAccent else tokens.chipFill,
        border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = EventDeskTypography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            maxLines = 1
        )
    }
}
