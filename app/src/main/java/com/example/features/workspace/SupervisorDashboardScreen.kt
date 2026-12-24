package com.example.features.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.types.AppRole
import com.example.feature.finance.domain.SupervisorWalletSummary
import com.example.feature.finance.domain.formatFinanceDateTime
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusSapphire
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatInr

@Composable
fun SupervisorDashboardScreen(
    state: EventDeskUiState,
    onOpenEvent: (String) -> Unit,
    onUploadBill: (String, Long) -> Unit,
    onQuickActionFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
    walletSummary: SupervisorWalletSummary? = null
) {
    val tokens = EventDeskTokens.current
    var showBillDialog by remember { mutableStateOf(false) }
    val assignedEvent = state.supervisorAssignedEvent

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("supervisor_dashboard_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Strict RBAC Privacy Banner
        item {
            GlassCard(
                cornerRadius = 16.dp,
                goldBorder = false,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Privacy locked",
                        tint = StatusAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.activeRole.title} • ${state.activeWorkspaceCode}",
                            style = EventDeskTypography.labelLarge,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = state.strings.privacyLockedNote,
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textMuted
                        )
                    }
                    StatusPill(
                        label = if (state.activeRole.isTemporary) "48H" else "FIELD",
                        color = StatusAmber,
                        dotVisible = false
                    )
                }
            }
        }

        // Petty Cash Wallet (Only wallet floats — NO client/vendor/profit data!)
        item {
            GlassCard(
                cornerRadius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.testTag("petty_cash_wallet_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.strings.pettyCashWallet,
                        style = EventDeskTypography.titleLarge,
                        color = tokens.goldText
                    )
                    StatusPill(label = "OFFLINE LOG", color = StatusEmerald)
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WalletStatBox(
                        label = "Received",
                        value = formatInr(walletSummary?.totalHandedOver ?: state.supervisorReceivedTotal),
                        color = StatusEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    WalletStatBox(
                        label = "Approved",
                        value = formatInr(walletSummary?.approvedSpent ?: state.supervisorSpentTotal),
                        color = StatusAmber,
                        modifier = Modifier.weight(1f)
                    )
                    WalletStatBox(
                        label = "Balance",
                        value = formatInr(walletSummary?.balanceRemaining ?: state.supervisorBalance),
                        color = tokens.goldText,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (walletSummary != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill("${walletSummary.pendingCount} PENDING", StatusAmber, dotVisible = false)
                        StatusPill("${walletSummary.approvedCount} APPROVED", StatusEmerald, dotVisible = false)
                        StatusPill("${walletSummary.rejectedCount} REJECTED", StatusCrimson, dotVisible = false)
                    }
                }
                Spacer(Modifier.height(16.dp))
                GoldPrimaryButton(
                    text = state.strings.uploadBill,
                    onClick = { showBillDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_bill_button"),
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = Color(0xFF0B0F1A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }
        }

        // Assigned Today's Event Card (No budget/dues shown!)
        if (assignedEvent != null) {
            item {
                Text(
                    text = state.strings.assignedEvent,
                    style = EventDeskTypography.titleLarge,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    cornerRadius = 20.dp,
                    onClick = { onOpenEvent(assignedEvent.id) },
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("supervisor_assigned_event_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(label = assignedEvent.categoryLabel, color = tokens.goldAccent, dotVisible = false)
                        Text(
                            text = assignedEvent.startDate,
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textMuted
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = assignedEvent.title,
                        style = EventDeskTypography.headlineLarge,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(assignedEvent.venue, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${assignedEvent.guestCount} Expected Guests • ${assignedEvent.subEvents.size} Sessions", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Tap to open assigned field checklist →",
                        style = EventDeskTypography.labelLarge,
                        color = tokens.goldText
                    )
                }
            }
        }

        // Big Thumb-Friendly Role Quick Actions
        item {
            Text(
                text = "Quick Field Actions",
                style = EventDeskTypography.titleLarge,
                color = tokens.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            val actions = roleQuickActions(state.activeRole)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (title, subtitle, icon, color) ->
                            GlassCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 18.dp,
                                onClick = { onQuickActionFeedback("$title logged offline for sync") },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text(subtitle, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                            }
                        }
                    }
                }
            }
        }

        // Recent Petty Cash Slips
        item {
            Text(
                text = "My Submitted Slips",
                style = EventDeskTypography.titleLarge,
                color = tokens.textPrimary
            )
        }
        if (walletSummary != null && walletSummary.entries.isNotEmpty()) {
            items(walletSummary.entries, key = { "ldg_${it.id}" }) { entry ->
                val badgeColor = when (entry.approvalStatus) {
                    "APPROVED" -> StatusEmerald
                    "REJECTED" -> StatusCrimson
                    else -> StatusAmber
                }
                val badgeLabel = when (entry.approvalStatus) {
                    "APPROVED" -> "APPROVED"
                    "REJECTED" -> "REJECTED"
                    else -> "PENDING"
                }
                GlassCard(
                    cornerRadius = 16.dp,
                    goldBorder = false,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.referenceNote.ifBlank { entry.partyName }, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(formatFinanceDateTime(entry.timestamp), style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "-${formatInr(entry.amount)}",
                                style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            StatusPill(
                                label = badgeLabel,
                                color = badgeColor,
                                dotVisible = false
                            )
                        }
                    }
                }
            }
        } else {
            items(state.supervisorPettyCashEntries, key = { it.id }) { entry ->
                GlassCard(
                    cornerRadius = 16.dp,
                    goldBorder = false,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = if (entry.isCredit) StatusEmerald else StatusAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(entry.createdAtLabel, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${if (entry.isCredit) "+" else "-"}${formatInr(entry.amount)}",
                                style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (entry.isCredit) StatusEmerald else tokens.textPrimary
                            )
                            StatusPill(
                                label = if (entry.approved) "APPROVED" else "PENDING",
                                color = if (entry.approved) StatusEmerald else StatusAmber,
                                dotVisible = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBillDialog) {
        UploadBillDialog(
            onDismiss = { showBillDialog = false },
            onSubmit = { title, amount ->
                onUploadBill(title, amount)
                showBillDialog = false
            }
        )
    }
}

@Composable
private fun WalletStatBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.chipFill)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun roleQuickActions(role: AppRole): List<Quadruple<String, String, ImageVector, Color>> =
    when (role) {
        AppRole.KITCHEN_SUPERVISOR -> listOf(
            Quadruple("Log Plate Count", "Dining & live stalls", Icons.Rounded.Fastfood, StatusEmerald),
            Quadruple("Staff Attendance", "Chefs & stewards", Icons.Rounded.Groups, StatusSapphire),
            Quadruple("Grocery Indent", "Shortage ping", Icons.Rounded.Checklist, StatusAmber),
            Quadruple("Return Pantry", "Leftover sealed", Icons.Rounded.Inventory2, EventDeskTokens.current.goldAccent)
        )
        AppRole.DECOR_STOCK_SUPERVISOR -> listOf(
            Quadruple("Flower Receipt", "Morning mandi lot", Icons.Rounded.LocalFlorist, StatusEmerald),
            Quadruple("Godown Challan", "Outgoing props", Icons.Rounded.Inventory2, StatusSapphire),
            Quadruple("Damage Report", "Breakage photo", Icons.Rounded.Checklist, StatusAmber),
            Quadruple("Stage Ready", "Sign-off cue", Icons.Rounded.Groups, EventDeskTokens.current.goldAccent)
        )
        else -> listOf(
            Quadruple("Dispatch Tempo", "Truck departure", Icons.Rounded.DirectionsCar, StatusEmerald),
            Quadruple("Airport Pickup", "VIP arrival", Icons.Rounded.Groups, StatusSapphire),
            Quadruple("Fuel / Toll Slip", "Add receipt", Icons.Rounded.ReceiptLong, StatusAmber),
            Quadruple("Crew Roster", "Driver check-in", Icons.Rounded.Checklist, EventDeskTokens.current.goldAccent)
        )
    }

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun UploadBillDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, Long) -> Unit
) {
    val tokens = EventDeskTokens.current
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Upload Field Bill", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Expense description") },
                placeholder = { Text("e.g. Ice blocks & paper cups") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            GoldPrimaryButton(
                text = "Save Bill Offline",
                enabled = title.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L,
                onClick = { onSubmit(title, amountText.toLongOrNull() ?: 0L) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
