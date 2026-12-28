package com.example.feature.ai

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.ai.AiConfigStore
import com.example.core.ai.AiResponseLanguage
import com.example.core.ai.GeminiApiClient
import com.example.core.ai.GeminiResult
import com.example.ui.components.EventDeskDropdownField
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(
    onBack: () -> Unit,
    onSettingsChanged: () -> Unit = {},
    onToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = EventDeskTokens.current
    val scope = rememberCoroutineScope()
    val store = remember { AiConfigStore(context) }

    var snapshot by remember { mutableStateOf(store.loadSnapshot()) }
    var apiKeyInput by remember { mutableStateOf("") }
    var showKeyText by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    var isLoadingModels by remember { mutableStateOf(false) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }
    var modelsStatusMsg by remember { mutableStateOf<String?>(null) }
    var modelsStatusIsError by remember { mutableStateOf(false) }

    var isTestingConnection by remember { mutableStateOf(false) }
    var testResultMsg by remember { mutableStateOf<String?>(null) }
    var testResultIsError by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("ai_settings_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("ai_settings_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Assistant Settings", style = EventDeskTypography.headlineMedium, color = tokens.goldText)
                Text("Secure local key • Dynamic model selector", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            }
            StatusPill(
                label = if (snapshot.isEnabled && snapshot.hasApiKey && snapshot.selectedModelId.isNotBlank()) "READY" else "OFFLINE",
                color = if (snapshot.isEnabled && snapshot.hasApiKey && snapshot.selectedModelId.isNotBlank()) StatusEmerald else StatusAmber,
                dotVisible = true
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Enable / Disable AI
            GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.goldAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.goldText)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable AI Assistant", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Text(
                            text = "App works 100% offline even when AI is turned off",
                            style = EventDeskTypography.labelMedium,
                            color = tokens.textMuted
                        )
                    }
                    Switch(
                        checked = snapshot.isEnabled,
                        onCheckedChange = { enabled ->
                            store.setAiEnabled(enabled)
                            snapshot = store.loadSnapshot()
                            onSettingsChanged()
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = tokens.bgTop, checkedTrackColor = tokens.goldAccent),
                        modifier = Modifier.testTag("ai_enable_switch")
                    )
                }
            }

            // Encrypted API Key Storage
            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = tokens.goldText)
                        Spacer(Modifier.width(8.dp))
                        Text("Gemini API Key", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    }
                    if (snapshot.hasApiKey) {
                        StatusPill(label = "Saved", color = StatusEmerald, dotVisible = true)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Encrypted on-device with Android Keystore (AES-256-GCM)",
                        style = EventDeskTypography.labelSmall,
                        color = tokens.textMuted
                    )
                }
                if (snapshot.hasApiKey) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.chipFill,
                        border = BorderStroke(1.dp, tokens.subtleBorder)
                    ) {
                        Text(
                            text = "Stored key: ${snapshot.maskedApiKey}",
                            style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.goldText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text(if (snapshot.hasApiKey) "Replace API Key" else "Paste Gemini API Key") },
                    singleLine = true,
                    visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKeyText = !showKeyText }) {
                            Icon(
                                imageVector = if (showKeyText) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showKeyText) "Hide API key" else "Show API key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_api_key_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldPrimaryButton(
                        text = "Save Key",
                        enabled = apiKeyInput.isNotBlank(),
                        onClick = {
                            val ok = store.saveApiKey(apiKeyInput)
                            if (ok) {
                                store.setAiEnabled(true)
                                apiKeyInput = ""
                                snapshot = store.loadSnapshot()
                                onSettingsChanged()
                                onToast("API key encrypted and saved locally")
                            } else {
                                onToast("Could not encrypt API key on this device")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_save_key_button")
                    )
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        enabled = snapshot.hasApiKey,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (snapshot.hasApiKey) StatusCrimson.copy(alpha = 0.55f) else tokens.subtleBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_clear_key_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = if (snapshot.hasApiKey) StatusCrimson else tokens.textMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", color = if (snapshot.hasApiKey) StatusCrimson else tokens.textMuted)
                    }
                }
            }

            // Dynamic Model Loader (NO hardcoded model IDs)
            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Model Selection", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    if (snapshot.selectedModelId.isNotBlank()) {
                        StatusPill(
                            label = snapshot.selectedModelId,
                            color = StatusSapphire,
                            dotVisible = false
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Load models directly from Google's server and select any model supporting generateContent.",
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textMuted
                )
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = if (isLoadingModels) "Loading Models…" else "Load All Models",
                    enabled = snapshot.hasApiKey && !isLoadingModels,
                    onClick = {
                        isLoadingModels = true
                        modelsStatusMsg = null
                        scope.launch {
                            val key = store.getApiKey()
                            when (val result = GeminiApiClient.fetchAvailableModels(key)) {
                                is GeminiResult.Success -> {
                                    store.saveCachedModels(result.data)
                                    val currentSelected = store.getSelectedModelId()
                                    if (currentSelected.isBlank() || currentSelected !in result.data) {
                                        store.saveSelectedModelId(result.data.first())
                                    }
                                    snapshot = store.loadSnapshot()
                                    onSettingsChanged()
                                    modelsStatusIsError = false
                                    modelsStatusMsg = "Loaded ${result.data.size} models in ${result.latencyMs} ms."
                                }
                                is GeminiResult.Error -> {
                                    modelsStatusIsError = true
                                    modelsStatusMsg = result.serverMessage
                                }
                            }
                            isLoadingModels = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_load_models_button"),
                    leadingContent = {
                        if (isLoadingModels) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF0B0F1A)
                            )
                        } else {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp))
                        }
                    }
                )

                Spacer(Modifier.height(12.dp))
                ExposedDropdownMenuBox(
                    expanded = modelDropdownExpanded,
                    onExpandedChange = {
                        if (snapshot.availableModels.isNotEmpty()) {
                            modelDropdownExpanded = !modelDropdownExpanded
                        }
                    }
                ) {
                    OutlinedTextField(
                        value = snapshot.selectedModelId.ifBlank {
                            if (snapshot.availableModels.isEmpty()) "Tap 'Load All Models' first" else "Select a model"
                        },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Active Model") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("ai_model_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = modelDropdownExpanded,
                        onDismissRequest = { modelDropdownExpanded = false }
                    ) {
                        snapshot.availableModels.forEach { modelName ->
                            DropdownMenuItem(
                                text = { Text(modelName, maxLines = 1) },
                                onClick = {
                                    store.saveSelectedModelId(modelName)
                                    snapshot = store.loadSnapshot()
                                    modelDropdownExpanded = false
                                    onSettingsChanged()
                                }
                            )
                        }
                    }
                }

                modelsStatusMsg?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    StatusBanner(
                        message = msg,
                        isError = modelsStatusIsError
                    )
                }
            }

            // Response Language
            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
                Text("Response Language", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                Spacer(Modifier.height(8.dp))
                EventDeskDropdownField(
                    label = "AI Reply Language",
                    selectedText = snapshot.responseLanguage.label,
                    options = AiResponseLanguage.entries,
                    optionLabel = { it.label },
                    onSelect = { lang ->
                        store.saveResponseLanguage(lang)
                        snapshot = store.loadSnapshot()
                        onSettingsChanged()
                    },
                    testTag = "ai_response_language_dropdown"
                )
            }

            // Test Connection
            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
                Text("Connection Check", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Verify your key and selected model with a quick live check (60s timeout).",
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textMuted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        isTestingConnection = true
                        testResultMsg = null
                        scope.launch {
                            val key = store.getApiKey()
                            val model = store.getSelectedModelId().trim()
                            when (val result = GeminiApiClient.testConnection(key, model)) {
                                is GeminiResult.Success -> {
                                    testResultIsError = false
                                    testResultMsg = "Connected (${result.latencyMs} ms) • Model: $model\nResponse: ${result.data.take(180)}"
                                }
                                is GeminiResult.Error -> {
                                    testResultIsError = true
                                    testResultMsg = "Failed (${result.latencyMs} ms) • ${result.serverMessage}"
                                }
                            }
                            isTestingConnection = false
                        }
                    },
                    enabled = snapshot.hasApiKey && snapshot.selectedModelId.isNotBlank() && !isTestingConnection,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("ai_test_connection_button")
                ) {
                    if (isTestingConnection) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.goldText)
                        Spacer(Modifier.width(8.dp))
                        Text("Testing…", color = tokens.goldText)
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Test Connection", color = tokens.goldText, style = EventDeskTypography.labelLarge)
                    }
                }

                testResultMsg?.let { msg ->
                    Spacer(Modifier.height(10.dp))
                    StatusBanner(message = msg, isError = testResultIsError)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear saved API key?") },
            text = { Text("This removes your encrypted Gemini API key from this device and turns off online AI requests until you save a new key.") },
            confirmButton = {
                TextButton(onClick = {
                    store.clearApiKey()
                    apiKeyInput = ""
                    modelsStatusMsg = null
                    testResultMsg = null
                    snapshot = store.loadSnapshot()
                    showClearConfirm = false
                    onSettingsChanged()
                    onToast("Saved API key cleared")
                }) {
                    Text("Clear Key", color = StatusCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatusBanner(message: String, isError: Boolean) {
    val accent = if (isError) StatusCrimson else StatusEmerald
    val tokens = EventDeskTokens.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = EventDeskTypography.labelMedium,
                color = if (isError) StatusCrimson else tokens.textPrimary
            )
        }
    }
}
