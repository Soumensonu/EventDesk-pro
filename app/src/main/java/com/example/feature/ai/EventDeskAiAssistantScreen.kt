package com.example.feature.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.ai.AiActionExecutor
import com.example.core.ai.AiActionStatus
import com.example.core.ai.AiActionType
import com.example.core.ai.AiChatMessage
import com.example.core.ai.AiConfigStore
import com.example.core.ai.AiContextBuilder
import com.example.core.ai.AiProposedAction
import com.example.core.ai.GeminiApiClient
import com.example.core.ai.GeminiResult
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.catering.ui.CateringViewModel
import com.example.feature.finance.domain.SeasonFinanceSummary
import com.example.feature.finance.ui.FinanceDataState
import com.example.feature.finance.ui.FinanceViewModel
import com.example.feature.maintenance.OpsDataState
import com.example.feature.maintenance.OpsViewModel
import com.example.feature.leads.LeadsDataState
import com.example.feature.leads.LeadsViewModel
import com.example.feature.stock.ui.StockDataState
import com.example.feature.stock.ui.StockViewModel
import com.example.feature.team.TeamPlanningDataState
import com.example.features.workspace.EventDeskUiState
import com.example.features.workspace.EventDeskViewModel
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.StatusSapphire
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun EventDeskAiAssistantScreen(
    state: EventDeskUiState,
    stockState: StockDataState,
    cateringState: CateringDataState,
    opsState: OpsDataState,
    financeState: FinanceDataState,
    seasonFinance: SeasonFinanceSummary,
    eventViewModel: EventDeskViewModel,
    stockViewModel: StockViewModel,
    cateringViewModel: CateringViewModel,
    opsViewModel: OpsViewModel,
    financeViewModel: FinanceViewModel,
    teamState: TeamPlanningDataState? = null,
    leadsState: LeadsDataState? = null,
    leadsViewModel: LeadsViewModel? = null,
    scheduleState: com.example.feature.timeline.ScheduleDataState? = null,
    batch5State: com.example.feature.passes.Batch5DataState? = null,
    onOpenAiSettings: () -> Unit,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = EventDeskTokens.current
    val scope = rememberCoroutineScope()
    val store = remember { AiConfigStore(context) }
    val config = remember { store.loadSnapshot() }
    val listState = rememberLazyListState()

    val isReady = config.isEnabled && config.hasApiKey && config.selectedModelId.isNotBlank()
    val privacyMasked = state.prefs.privacyMasked || !state.isOwner

    val quickPrompts = remember(state.isOwner) {
        buildList {
            add("Today's summary")
            if (state.isOwner) add("Pending dues")
            add("Low stock alert")
            add("Create new event")
            add("Stock in fuel/items")
            add("Generate menu & grocery list")
            add("Vehicle expiry alerts")
        }
    }

    val messages = remember {
        mutableStateListOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = if (state.isOwner) {
                    "Hello! Ask me about events, godown stock (ltr/ml/gm/pcs), catering menus, grocery lists, vendors, maintenance, or your P&L & dues. Every change shows a preview card before saving."
                } else {
                    "Hello! Ask me about assigned events, godown stock, catering menus, grocery lists, or maintenance & vehicle expiry alerts. Every change shows a preview card before saving."
                }
            )
        )
    }

    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var pendingDeleteStep1 by remember { mutableStateOf<Pair<String, AiProposedAction>?>(null) }
    var pendingDeleteStep2 by remember { mutableStateOf<Pair<String, AiProposedAction>?>(null) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun updateActionState(messageId: String, actionId: String, status: AiActionStatus, note: String? = null) {
        val idx = messages.indexOfFirst { it.id == messageId }
        if (idx == -1) return
        val msg = messages[idx]
        messages[idx] = msg.copy(
            actions = msg.actions.map { act ->
                if (act.id == actionId) act.copy(status = status, resultNote = note) else act
            }
        )
    }

    fun executeConfirmedAction(messageId: String, action: AiProposedAction) {
        AiActionExecutor.executeAction(
            action = action,
            state = state,
            stockState = stockState,
            cateringState = cateringState,
            opsState = opsState,
            eventViewModel = eventViewModel,
            stockViewModel = stockViewModel,
            cateringViewModel = cateringViewModel,
            opsViewModel = opsViewModel,
            financeViewModel = financeViewModel,
            leadsViewModel = leadsViewModel
        ) { success, msg ->
            updateActionState(
                messageId = messageId,
                actionId = action.id,
                status = if (success) AiActionStatus.CONFIRMED else AiActionStatus.FAILED,
                note = msg
            )
            onToast(msg)
        }
    }

    fun sendPrompt(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isBlank() || isSending) return
        inputText = ""
        messages.add(
            AiChatMessage(
                id = "usr_${UUID.randomUUID().toString().take(8)}",
                isUser = true,
                text = trimmed
            )
        )

        val liveSnapshot = store.loadSnapshot()
        if (!liveSnapshot.isEnabled || !liveSnapshot.hasApiKey || liveSnapshot.selectedModelId.isBlank()) {
            messages.add(
                AiChatMessage(
                    id = "off_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    text = "AI is currently offline or not configured. Open AI Settings to add your API key & load a model — or tap 'Paste JSON' to preview and import a structured command offline.",
                    isError = true
                )
            )
            return
        }

        isSending = true
        val history = messages
            .filter { !it.isError && it.id != "welcome" }
            .dropLast(1)
            .takeLast(6)
            .map { (if (it.isUser) "user" else "model") to it.text }

        val systemInstruction = AiContextBuilder.buildSystemInstruction(
            responseLanguage = liveSnapshot.responseLanguage,
            appLanguage = state.prefs.uiLanguage,
            isOwner = state.isOwner,
            roleTitle = state.activeRole.title,
            privacyMasked = privacyMasked
        )
        val contextSnapshot = AiContextBuilder.buildLiveContextSnapshot(
            state = state,
            stockState = stockState,
            cateringState = cateringState,
            opsState = opsState,
            financeState = financeState,
            seasonFinance = seasonFinance,
            teamState = teamState,
            leadsState = leadsState,
            scheduleState = scheduleState,
            batch5State = batch5State
        )

        scope.launch {
            val result = GeminiApiClient.generateContent(
                apiKey = store.getApiKey(),
                modelId = liveSnapshot.selectedModelId,
                systemInstruction = systemInstruction,
                conversation = history,
                userPrompt = "$contextSnapshot\n\nUSER_REQUEST:\n$trimmed"
            )
            isSending = false
            when (result) {
                is GeminiResult.Success -> {
                    val parsed = AiActionExecutor.parseResponse(result.data, state.isOwner)
                    messages.add(
                        AiChatMessage(
                            id = "ai_${UUID.randomUUID().toString().take(8)}",
                            isUser = false,
                            text = parsed.reply,
                            actions = parsed.actions,
                            isRawFallback = parsed.wasMalformedJson,
                            latencyMs = result.latencyMs
                        )
                    )
                }
                is GeminiResult.Error -> {
                    messages.add(
                        AiChatMessage(
                            id = "err_${UUID.randomUUID().toString().take(8)}",
                            isUser = false,
                            text = result.serverMessage,
                            isError = true,
                            latencyMs = result.latencyMs
                        )
                    )
                }
            }
        }
    }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("ai_assistant_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Assistant", style = EventDeskTypography.headlineMedium, color = tokens.goldText)
                }
                Text(
                    text = if (isReady) config.selectedModelId else "Offline fallback ready",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { showPasteJsonDialog = true },
                modifier = Modifier.testTag("ai_paste_json_button")
            ) {
                Icon(Icons.Rounded.DataObject, contentDescription = "Import JSON command", tint = tokens.textPrimary)
            }
            IconButton(
                onClick = onOpenAiSettings,
                modifier = Modifier.testTag("ai_open_settings_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "AI Settings", tint = tokens.goldText)
            }
        }

        // Offline notice pill if not configured
        if (!isReady) {
            Surface(
                onClick = onOpenAiSettings,
                shape = RoundedCornerShape(14.dp),
                color = StatusAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Configure your API key & model in AI Settings to chat online, or tap { } to import JSON offline.",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick-prompt chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                Surface(
                    onClick = { sendPrompt(prompt) },
                    shape = RoundedCornerShape(50),
                    color = tokens.chipFill,
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = prompt,
                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.goldText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // Chat Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val displayText = if (!msg.isUser && privacyMasked) maskRupeeAmounts(msg.text) else msg.text
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.isUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 18.dp
                        ),
                        color = when {
                            msg.isUser -> tokens.goldAccent.copy(alpha = 0.24f)
                            msg.isError -> StatusCrimson.copy(alpha = 0.14f)
                            else -> tokens.glassFillStrong
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                msg.isUser -> tokens.goldAccent.copy(alpha = 0.5f)
                                msg.isError -> StatusCrimson.copy(alpha = 0.5f)
                                else -> tokens.glassBorder
                            }
                        ),
                        modifier = Modifier.widthIn(max = 330.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = displayText,
                                style = EventDeskTypography.bodyMedium,
                                color = if (msg.isError) StatusCrimson else tokens.textPrimary
                            )
                            if (msg.isRawFallback || msg.latencyMs != null) {
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (msg.isRawFallback) {
                                        Text("Plain text reply", style = EventDeskTypography.labelSmall.copy(fontSize = 10.sp), color = StatusAmber)
                                    }
                                    msg.latencyMs?.let { ms ->
                                        Text("${ms} ms", style = EventDeskTypography.labelSmall.copy(fontSize = 10.sp), color = tokens.textMuted)
                                    }
                                }
                            }
                        }
                    }

                    // Action Preview Cards
                    if (msg.actions.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        msg.actions.forEach { action ->
                            AiActionPreviewCard(
                                action = action,
                                privacyMasked = privacyMasked,
                                onConfirm = {
                                    if (action.type.isDelete) {
                                        pendingDeleteStep1 = msg.id to action
                                    } else {
                                        executeConfirmedAction(msg.id, action)
                                    }
                                },
                                onCancel = {
                                    updateActionState(msg.id, action.id, AiActionStatus.CANCELLED, "Cancelled")
                                },
                                onCopy = { text ->
                                    copyToClipboard(context, text)
                                    onToast("Copied to clipboard")
                                },
                                onShare = { text ->
                                    shareText(context, text)
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }

            if (isSending) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.goldText)
                        Spacer(Modifier.width(8.dp))
                        Text("Thinking…", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    }
                }
            }
        }

        // Bottom Input Bar (supports text & voice keyboard in Bengali/English/Hindi)
        Surface(
            color = tokens.glassFillStrong,
            border = BorderStroke(1.dp, tokens.glassBorder),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask or give a command (EN / বাংলা / हिन्दी)…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = { sendPrompt(inputText) },
                    enabled = inputText.isNotBlank() && !isSending,
                    shape = RoundedCornerShape(14.dp),
                    color = if (inputText.isNotBlank() && !isSending) tokens.goldAccent else tokens.chipFill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_send_button")
                ) {
                    Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (inputText.isNotBlank() && !isSending) Color(0xFF0B0F1A) else tokens.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    // Offline JSON Paste / Import Dialog
    if (showPasteJsonDialog) {
        PasteJsonCommandDialog(
            onImport = { rawJson ->
                val parsed = AiActionExecutor.parseResponse(rawJson, state.isOwner)
                messages.add(
                    AiChatMessage(
                        id = "json_${UUID.randomUUID().toString().take(8)}",
                        isUser = false,
                        text = parsed.reply.ifBlank { "Imported offline command preview:" },
                        actions = parsed.actions,
                        isRawFallback = parsed.wasMalformedJson
                    )
                )
                showPasteJsonDialog = false
            },
            onDismiss = { showPasteJsonDialog = false }
        )
    }

    // Delete Guard — Step 1
    pendingDeleteStep1?.let { (msgId, action) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteStep1 = null },
            title = { Text("Confirm Delete Request") },
            text = { Text("The assistant wants to delete: ${action.summary}. Continue to final confirmation?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteStep1 = null
                    pendingDeleteStep2 = msgId to action
                }) { Text("Continue", color = StatusAmber, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteStep1 = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Guard — Step 2 (Final)
    pendingDeleteStep2?.let { (msgId, action) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteStep2 = null },
            title = { Text("Final Delete Confirmation") },
            text = { Text("Are you sure you want to remove this record from your workspace?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteStep2 = null
                    executeConfirmedAction(msgId, action)
                }) { Text("Delete Now", color = StatusCrimson, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteStep2 = null }) { Text("Keep Record") }
            }
        )
    }
}

@Composable
private fun AiActionPreviewCard(
    action: AiProposedAction,
    privacyMasked: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val shareableText = when (action.type) {
        AiActionType.DRAFT_WHATSAPP_MESSAGE -> action.data["messageText"].orEmpty().ifBlank { action.summary }
        AiActionType.GENERATE_GROCERY_LIST -> action.data["itemsText"].orEmpty().ifBlank { action.summary }
        else -> ""
    }
    val icon = when (action.type) {
        AiActionType.ADD_STOCK_ITEM, AiActionType.STOCK_IN, AiActionType.UPDATE_STOCK_QTY, AiActionType.LOG_REPAIR_OR_LOST -> Icons.Rounded.Inventory2
        AiActionType.GENERATE_EVENT_MENU, AiActionType.GENERATE_GROCERY_LIST -> Icons.Rounded.Restaurant
        AiActionType.CREATE_MAINTENANCE_LOG -> Icons.Rounded.Build
        AiActionType.DELETE_RECORD -> Icons.Rounded.DeleteForever
        else -> Icons.Rounded.AutoAwesome
    }
    val accentColor = when {
        action.status == AiActionStatus.CONFIRMED -> StatusEmerald
        action.status == AiActionStatus.FAILED || action.type.isDelete -> StatusCrimson
        action.type.ownerOnly -> StatusAmber
        else -> StatusSapphire
    }

    GlassCard(
        cornerRadius = 16.dp,
        strong = true,
        goldBorder = action.status == AiActionStatus.PENDING && !action.type.isDelete,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 330.dp)
            .testTag("ai_action_card_${action.type.name.lowercase()}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(action.title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                StatusPill(label = action.type.label, color = accentColor, dotVisible = false)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (privacyMasked) maskRupeeAmounts(action.summary) else action.summary,
            style = EventDeskTypography.labelMedium,
            color = tokens.textPrimary
        )

        val previewEntries = action.data.entries.filter { it.value.isNotBlank() && it.key != "messageText" && it.key != "itemsText" }.take(6)
        if (previewEntries.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.chipFill,
                border = BorderStroke(1.dp, tokens.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    previewEntries.forEach { (k, v) ->
                        val isMoneyKey = k.contains("amount", true) || k.contains("budget", true) || k.contains("cost", true) || k.contains("price", true) || k.contains("rate", true)
                        val renderedVal = if (privacyMasked && isMoneyKey) "₹••••" else v
                        Text(
                            text = "${k.replaceFirstChar(Char::uppercase)}: $renderedVal",
                            style = EventDeskTypography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                }
            }
        }

        if (shareableText.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.chipFill,
                border = BorderStroke(1.dp, tokens.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (privacyMasked) maskRupeeAmounts(shareableText) else shareableText,
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        when (action.status) {
            AiActionStatus.PENDING -> {
                if (shareableText.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onCopy(shareableText) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        GoldPrimaryButton(
                            text = "Share",
                            onClick = { onShare(shareableText) },
                            modifier = Modifier.weight(1f),
                            leadingContent = {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Text("Cancel", color = tokens.textPrimary)
                        }
                        GoldPrimaryButton(
                            text = if (action.type.isDelete) "Delete…" else "Confirm & Save",
                            onClick = onConfirm,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }
            AiActionStatus.CONFIRMED -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(action.resultNote ?: "Saved", style = EventDeskTypography.labelMedium, color = StatusEmerald)
                }
            }
            AiActionStatus.CANCELLED -> {
                Text("Cancelled — no changes were made.", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            }
            AiActionStatus.FAILED -> {
                Text(action.resultNote ?: "Action failed", style = EventDeskTypography.labelSmall, color = StatusCrimson)
            }
        }
    }
}

@Composable
private fun PasteJsonCommandDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var raw by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Import JSON Command", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                }
            }
            Text(
                text = "Paste a structured JSON command to preview and safely run offline.",
                style = EventDeskTypography.labelMedium,
                color = tokens.textMuted
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = raw,
                onValueChange = { raw = it },
                placeholder = { Text("{\"reply\":\"...\",\"actions\":[{\"type\":\"STOCK_IN\",...}]}") },
                minLines = 5,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) { Text("Cancel") }
                GoldPrimaryButton(
                    text = "Preview Command",
                    enabled = raw.isNotBlank(),
                    onClick = { onImport(raw) },
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

private val RUPEE_REGEX = Regex("""₹\s?[0-9,]+(\.[0-9]+)?""")

private fun maskRupeeAmounts(text: String): String =
    RUPEE_REGEX.replace(text, "₹••••")

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("EventDesk AI", text))
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share via"))
}
