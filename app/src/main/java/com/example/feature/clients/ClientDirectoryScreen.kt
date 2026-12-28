package com.example.feature.clients

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.ops.ClientProfileEntity
import com.example.core.database.ops.OpsRepository
import com.example.core.db.SeedData
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import com.example.feature.finance.domain.SeasonFinanceSummary
import com.example.feature.maintenance.OpsDataState
import com.example.feature.maintenance.OpsViewModel
import com.example.ui.components.EventDeskSheetActions
import com.example.ui.components.MoreDetailsSection
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

private val CLIENT_TAG_OPTIONS = listOf("VIP", "REPEAT", "CORPORATE", "FAMILY")

private data class ClientSummary(
    val profile: ClientProfileEntity,
    val linkedEvents: List<EventRecord>,
    val totalBilled: Long,
    val totalPaid: Long,
    val balanceDue: Long
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClientDirectoryScreen(
    opsState: OpsDataState,
    opsViewModel: OpsViewModel,
    allEvents: List<EventRecord>,
    seasonFinance: SeasonFinanceSummary,
    isOwner: Boolean,
    privacyMasked: Boolean,
    activeActorCode: String,
    onOpenEvent: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    var search by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var selectedClientId by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<ClientProfileEntity?>(null) }

    LaunchedEffect(allEvents.size) {
        if (allEvents.isNotEmpty()) {
            opsViewModel.syncClientsFromEvents(allEvents, activeActorCode)
        }
    }

    val snapshotByEventId = remember(seasonFinance.eventSnapshots) {
        seasonFinance.eventSnapshots.associateBy { it.eventId }
    }

    val summaries = remember(opsState.clientProfiles, allEvents, snapshotByEventId) {
        opsState.clientProfiles.map { profile ->
            val phoneNorm = OpsRepository.normalizePhone(profile.phone)
            val nameLower = profile.clientName.trim().lowercase()
            val matched = allEvents.filter { ev ->
                val evPhone = OpsRepository.normalizePhone(ev.clientPhone)
                (phoneNorm.isNotBlank() && evPhone == phoneNorm) ||
                    ev.clientName.trim().lowercase() == nameLower
            }
            val billed = matched.sumOf { snapshotByEventId[it.id]?.grandClientReceivable ?: it.totalBudget }
            val paid = matched.sumOf { snapshotByEventId[it.id]?.clientCollected ?: 0L }
            val due = (billed - paid).coerceAtLeast(0L)
            ClientSummary(profile, matched, billed, paid, due)
        }
    }

    val filtered = remember(summaries, search, selectedTag) {
        summaries.filter { s ->
            val matchesQuery = search.isBlank() ||
                s.profile.clientName.contains(search, true) ||
                s.profile.phone.contains(search, true) ||
                s.profile.preferencesNote.contains(search, true)
            val tagList = s.profile.tags.split(",").map { it.trim().uppercase() }
            val matchesTag = selectedTag == null || selectedTag in tagList
            matchesQuery && matchesTag
        }
    }

    val selectedSummary = selectedClientId?.let { id -> summaries.firstOrNull { it.profile.id == id } }

    BackHandler {
        if (selectedSummary != null) selectedClientId = null else onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("client_directory_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (selectedSummary != null) selectedClientId = null else onBack() },
                modifier = Modifier.testTag("clients_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedSummary != null) "Client Profile" else "Client Directory",
                    style = EventDeskTypography.headlineLarge,
                    color = tokens.goldText
                )
                Text(
                    text = if (selectedSummary != null) selectedSummary.profile.clientName else "${opsState.clientProfiles.size} saved clients",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )
            }
        }

        if (selectedSummary != null) {
            val profile = selectedSummary.profile
            val tags = profile.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                        Text(profile.clientName, style = EventDeskTypography.displayMedium, color = tokens.textPrimary)
                        if (profile.phone.isNotBlank()) {
                            Text(profile.phone, style = EventDeskTypography.labelLarge, color = tokens.goldText)
                        }
                        if (profile.address.isNotBlank()) {
                            Text(profile.address, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        if (profile.email.isNotBlank()) {
                            Text(profile.email, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        if (tags.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tags.forEach { t ->
                                    StatusPill(
                                        label = t,
                                        color = if (t.equals("VIP", true)) tokens.goldAccent else StatusEmerald,
                                        dotVisible = false
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (profile.phone.isNotBlank()) {
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${profile.phone.trim()}"))
                                        runCatching { context.startActivity(intent) }.onFailure { onToast("Unable to open dialer") }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald, contentColor = Color(0xFF061B12)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val digits = profile.phone.filter(Char::isDigit).let {
                                            if (it.length == 10) "91$it" else it
                                        }
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
                                        runCatching { context.startActivity(intent) }.onFailure { onToast("WhatsApp not available") }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("WhatsApp", color = StatusEmerald)
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingClient = profile
                                    showEditor = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit client", tint = tokens.goldAccent)
                            }
                        }
                    }
                }

                // STRICT RBAC: Owner-only Billing & Udhaari Summary
                if (isOwner) {
                    item {
                        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                            Text("Billing Summary", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Total Billed", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(selectedSummary.totalBilled, privacyMasked, EventDeskTypography.titleLarge, tokens.textPrimary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Received", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(selectedSummary.totalPaid, privacyMasked, EventDeskTypography.titleLarge, StatusEmerald)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Udhaari Due", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(selectedSummary.balanceDue, privacyMasked, EventDeskTypography.titleLarge, if (selectedSummary.balanceDue > 0) StatusCrimson else StatusEmerald)
                                }
                            }
                        }
                    }
                }

                item {
                    GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Preferences & Notes", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Surface(
                                onClick = { editingClient = profile; showEditor = true },
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.goldAccent.copy(alpha = 0.14f),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Edit", color = tokens.goldText, style = EventDeskTypography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = profile.preferencesNote.ifBlank { "No preferences saved yet (e.g., Jain veg counter, punctual billing)." },
                            style = EventDeskTypography.bodyMedium,
                            color = if (profile.preferencesNote.isBlank()) tokens.textMuted else tokens.textPrimary
                        )
                    }
                }

                item {
                    Text("Events (${selectedSummary.linkedEvents.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                }

                if (selectedSummary.linkedEvents.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                            Text("No linked events yet.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                        }
                    }
                } else {
                    items(selectedSummary.linkedEvents, key = { it.id }) { ev ->
                        val snap = snapshotByEventId[ev.id]
                        GlassCard(
                            cornerRadius = 16.dp,
                            goldBorder = false,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.clickable { onOpenEvent(ev.id) }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    val dateText = if (ev.endDate.isBlank() || ev.endDate == ev.startDate) ev.startDate else "${ev.startDate} – ${ev.endDate}"
                                    Text("$dateText • ${ev.venue}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text("${ev.categoryLabel} • ${ev.status}", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                                }
                                if (isOwner && snap != null) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        CurrencyText(snap.grandClientReceivable, privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary)
                                        if (snap.clientBalanceDue > 0L) {
                                            Text("Due", style = EventDeskTypography.labelSmall, color = StatusCrimson)
                                        }
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = tokens.goldText)
                            }
                        }
                    }
                }
            }
        } else {
            // Search & Filter Directory
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search client name, phone, notes...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf<String?>(null) + CLIENT_TAG_OPTIONS).forEach { tag ->
                        val selected = selectedTag == tag
                        Surface(
                            onClick = { selectedTag = tag },
                            shape = RoundedCornerShape(50),
                            color = if (selected) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                tag ?: "All",
                                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) ObsidianBgTop else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = "+ Add Client",
                    onClick = { editingClient = null; showEditor = true },
                    leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth().testTag("add_client_button")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
                            Text("No clients found matching your filter.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                        }
                    }
                }
                items(filtered, key = { it.profile.id }) { summary ->
                    val p = summary.profile
                    val tags = p.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    GlassCard(
                        cornerRadius = 18.dp,
                        goldBorder = tags.any { it.equals("VIP", true) },
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .clickable { selectedClientId = p.id }
                            .testTag("client_card_${p.id}")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.clientName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${p.phone.ifBlank { "No phone" }} • ${summary.linkedEvents.size} event${if (summary.linkedEvents.size == 1) "" else "s"}",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                            if (isOwner && summary.balanceDue > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = StatusCrimson.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Due ", style = EventDeskTypography.labelSmall, color = StatusCrimson)
                                        CurrencyText(summary.balanceDue, privacyMasked, EventDeskTypography.labelSmall, StatusCrimson)
                                    }
                                }
                            }
                            if (isOwner) {
                                IconButton(
                                    onClick = {
                                        opsViewModel.deleteClientProfile(p.id, activeActorCode) {
                                            onToast("Removed ${p.clientName}")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete client", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (tags.isNotEmpty() || p.preferencesNote.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                tags.forEach { t ->
                                    StatusPill(
                                        label = t,
                                        color = if (t.equals("VIP", true)) tokens.goldAccent else StatusEmerald,
                                        dotVisible = false
                                    )
                                }
                                if (p.preferencesNote.isNotBlank()) {
                                    Text(
                                        p.preferencesNote,
                                        style = EventDeskTypography.labelSmall,
                                        color = StatusAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ClientProfileEditorDialog(
            existing = editingClient,
            onSave = { client ->
                opsViewModel.saveClientProfile(client, activeActorCode) {
                    onToast("Saved ${client.clientName}")
                }
                showEditor = false
                editingClient = null
            },
            onDismiss = {
                showEditor = false
                editingClient = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientProfileEditorDialog(
    existing: ClientProfileEntity?,
    onSave: (ClientProfileEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existing?.clientName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var altPhone by remember { mutableStateOf(existing?.alternatePhone ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var prefNote by remember { mutableStateOf(existing?.preferencesNote ?: "") }
    var selectedTags by remember {
        mutableStateOf(
            existing?.tags?.split(",")?.map { it.trim().uppercase() }?.filter { it.isNotBlank() }?.toSet() ?: setOf("FAMILY")
        )
    }
    var showMoreDetails by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 680.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Client" else "Edit Client", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }

            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Client Name *") },
                    placeholder = { Text("e.g., Mukherjee Family") },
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

                Text("Client Tags", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CLIENT_TAG_OPTIONS.forEach { tag ->
                        val active = tag in selectedTags
                        Surface(
                            onClick = {
                                selectedTags = if (active) selectedTags - tag else selectedTags + tag
                            },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (active) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                tag,
                                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) ObsidianBgTop else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                MoreDetailsSection(
                    expanded = showMoreDetails,
                    onToggle = { showMoreDetails = !showMoreDetails },
                    testTag = "client_more_details_toggle"
                ) {
                    OutlinedTextField(
                        value = altPhone,
                        onValueChange = { altPhone = it },
                        label = { Text("Alt Phone") },
                        placeholder = { Text("e.g., 98301XXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        placeholder = { Text("e.g., client@email.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address / Area") },
                        placeholder = { Text("e.g., Salt Lake, Kolkata") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = prefNote,
                        onValueChange = { prefNote = it },
                        label = { Text("Preferences & Billing Notes") },
                        placeholder = { Text("Food preferences, billing instructions...") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EventDeskSheetActions(
                primaryLabel = "Save Client",
                primaryEnabled = name.isNotBlank(),
                onPrimary = {
                    onSave(
                        ClientProfileEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            clientName = name.trim(),
                            phone = phone.trim(),
                            alternatePhone = altPhone.trim(),
                            email = email.trim(),
                            address = address.trim(),
                            preferencesNote = prefNote.trim(),
                            tags = selectedTags.joinToString(","),
                            totalEventsCount = existing?.totalEventsCount ?: 0,
                            totalBilledAmount = existing?.totalBilledAmount ?: 0.0,
                            totalPaidAmount = existing?.totalPaidAmount ?: 0.0,
                            lastEventDate = existing?.lastEventDate
                        )
                    )
                },
                onCancel = onDismiss
            )
        }
    }
}
