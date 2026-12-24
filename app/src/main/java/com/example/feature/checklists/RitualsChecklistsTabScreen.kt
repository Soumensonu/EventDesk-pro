package com.example.feature.checklists

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.database.logistics.EventChecklistEntity
import com.example.core.db.SeedData
import com.example.core.types.EventRecord
import com.example.core.types.MasterLibraryItem
import com.example.core.types.SyncStatus
import com.example.feature.logistics.domain.ChecklistCategory
import com.example.feature.logistics.domain.ChecklistTemplateLibrary
import com.example.feature.logistics.domain.formatLogisticsDateTime
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.logistics.ui.LogisticsMiniChip
import com.example.feature.logistics.ui.LogisticsToggleRow
import com.example.feature.logistics.ui.LogisticsViewModel
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

private const val KEY_SHOW_DEPENDENCY = "CHECKLIST::show_dependency"
private const val KEY_SHOW_DUE_TIME = "CHECKLIST::show_due_time"
private const val KEY_HIDE_COMPLETED = "CHECKLIST::hide_completed"

@Composable
fun RitualsChecklistsTabScreen(
    event: EventRecord,
    logisticsState: LogisticsDataState,
    viewModel: LogisticsViewModel,
    masterLibrary: List<MasterLibraryItem>,
    isOwner: Boolean,
    activeActorCode: String,
    privacyMasked: Boolean,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    val allItems = logisticsState.checklistsForEvent(event.id)
    val showDependency = event.subFeatureOverrides[KEY_SHOW_DEPENDENCY] ?: true
    val showDueTime = event.subFeatureOverrides[KEY_SHOW_DUE_TIME] ?: true
    val hideCompleted = event.subFeatureOverrides[KEY_HIDE_COMPLETED] ?: false

    var selectedCategory by remember { mutableStateOf<ChecklistCategory?>(null) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<EventChecklistEntity?>(null) }
    var showTier3 by remember { mutableStateOf(false) }

    val filteredItems = remember(allItems, selectedCategory, hideCompleted) {
        allItems.filter { item ->
            (selectedCategory == null || item.category == selectedCategory?.name) &&
                (!hideCompleted || !item.isCompleted)
        }
    }
    val completedCount = allItems.count { it.isCompleted }
    val progressRatio = if (allItems.isEmpty()) 0f else completedCount.toFloat() / allItems.size.toFloat()
    val templatePacks = remember(masterLibrary) { ChecklistTemplateLibrary.buildAvailablePacks(masterLibrary) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("rituals_checklists_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress Summary Card
        item {
            GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Run-of-Show Progress", style = EventDeskTypography.titleMedium, color = tokens.goldText, modifier = Modifier.weight(1f))
                    StatusPill(label = "$completedCount / ${allItems.size} DONE", color = if (completedCount == allItems.size && allItems.isNotEmpty()) StatusEmerald else tokens.goldAccent, dotVisible = false)
                    IconButton(onClick = { showTier3 = true }, modifier = Modifier.testTag("checklist_tier3_gear")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Checklist controls", tint = tokens.goldAccent)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressRatio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = StatusEmerald,
                    trackColor = tokens.chipFill,
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldPrimaryButton(
                        text = "Load Template",
                        onClick = { showTemplatePicker = true },
                        leadingContent = { Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1.2f).testTag("load_checklist_template_button")
                    )
                    OutlinedButton(
                        onClick = { showAddTask = true },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Task")
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    LogisticsMiniChip(label = "All", selected = selectedCategory == null, onClick = { selectedCategory = null })
                }
                items(ChecklistCategory.entries) { cat ->
                    LogisticsMiniChip(label = cat.label, selected = selectedCategory == cat, onClick = { selectedCategory = cat })
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                    Text("No tasks under this filter. Tap 'Load Template' to load Wedding, Corporate, Birthday, or Public Event rituals.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val cat = runCatching { ChecklistCategory.valueOf(item.category).label }.getOrDefault(item.category)
                GlassCard(
                    cornerRadius = 16.dp,
                    goldBorder = !item.isCompleted,
                    onClick = {
                        viewModel.saveChecklistItem(item.copy(isCompleted = !item.isCompleted), activeActorCode)
                    },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Toggle task",
                            tint = if (item.isCompleted) StatusEmerald else tokens.goldAccent,
                            modifier = Modifier.size(22.dp).padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = item.title,
                                style = EventDeskTypography.titleMedium.copy(
                                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.isCompleted) tokens.textMuted else tokens.textPrimary
                            )
                            Text("$cat • ${item.assignedPersonOrVendor.ifBlank { "Team" }}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            if (showDependency && item.dependencyNote.isNotBlank()) {
                                Text("↪ ${item.dependencyNote}", style = EventDeskTypography.labelSmall, color = StatusAmber)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (showDueTime && item.dueDateTime != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(formatLogisticsDateTime(item.dueDateTime), style = EventDeskTypography.labelSmall, color = tokens.goldText)
                                    }
                                }
                                if (isOwner && item.estimatedCost > 0L) {
                                    CurrencyText(item.estimatedCost, privacyMasked, EventDeskTypography.labelSmall, StatusEmerald)
                                }
                            }
                        }
                        if (item.phone.isNotBlank()) {
                            IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.phone}"))) }) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call vendor", tint = StatusEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { editingTask = item }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit task", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.deleteChecklistItem(item.id, activeActorCode) { onToast("Deleted task") } }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    // 1-Tap Load Editable Template Picker
    if (showTemplatePicker) {
        Dialog(onDismissRequest = { showTemplatePicker = false }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Load Editable Template", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                    IconButton(onClick = { showTemplatePicker = false }) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
                }
                Text("Starter packs + custom templates from Settings → Master Library.", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(templatePacks, key = { it.id }) { pack ->
                        GlassCard(
                            cornerRadius = 14.dp,
                            goldBorder = pack.id == "tpl_master_custom",
                            onClick = {
                                viewModel.loadChecklistTemplatePack(event.id, pack, activeActorCode) { count ->
                                    onToast("Loaded $count tasks from ${pack.name}")
                                }
                                showTemplatePicker = false
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(pack.name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(pack.description, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            Spacer(Modifier.height(4.dp))
                            StatusPill(label = "${pack.items.size} TASKS", color = StatusEmerald, dotVisible = false)
                        }
                    }
                }
            }
        }
    }

    if (showTier3) {
        Dialog(onDismissRequest = { showTier3 = false }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Checklist & Ritual Controls", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                LogisticsToggleRow("Show Dependency Notes", "Display 'After Pandal truss' & prerequisite cues", showDependency) { onToggleSubFeature(KEY_SHOW_DEPENDENCY, it) }
                Spacer(Modifier.height(8.dp))
                LogisticsToggleRow("Show Due-Time Badges", "Display target completion times on each task", showDueTime) { onToggleSubFeature(KEY_SHOW_DUE_TIME, it) }
                Spacer(Modifier.height(8.dp))
                LogisticsToggleRow("Hide Completed Tasks", "Focus only on remaining open run-of-show cues", hideCompleted) { onToggleSubFeature(KEY_HIDE_COMPLETED, it) }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(text = "Done", onClick = { showTier3 = false }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showAddTask || editingTask != null) {
        val existing = editingTask
        var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
        var category by remember(existing) {
            mutableStateOf(
                runCatching { ChecklistCategory.valueOf(existing?.category ?: ChecklistCategory.RITUAL_DASHAKARMA.name) }
                    .getOrDefault(ChecklistCategory.RITUAL_DASHAKARMA)
            )
        }
        var catMenu by remember { mutableStateOf(false) }
        var assignee by remember(existing) { mutableStateOf(existing?.assignedPersonOrVendor ?: "") }
        var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
        var dependency by remember(existing) { mutableStateOf(existing?.dependencyNote ?: "") }
        var estCost by remember(existing) { mutableStateOf((existing?.estimatedCost ?: 0L).toString()) }

        Dialog(onDismissRequest = { showAddTask = false; editingTask = null }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text(if (existing == null) "Add Checklist / Ritual Task" else "Edit Checklist Task", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    com.example.ui.components.EventDeskDropdownField(
                        label = "Category",
                        selectedText = category.label,
                        options = ChecklistCategory.entries,
                        optionLabel = { it.label },
                        onSelect = { category = it },
                        testTag = "checklist_category_dropdown"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = assignee, onValueChange = { assignee = it }, label = { Text("Assigned To") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = dependency, onValueChange = { dependency = it }, label = { Text("Dependency Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (isOwner) {
                        OutlinedTextField(value = estCost, onValueChange = { estCost = it.filter(Char::isDigit) }, label = { Text("Estimated Cost ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(
                    text = if (existing == null) "Save Task" else "Update Task",
                    enabled = title.isNotBlank(),
                    onClick = {
                        viewModel.saveChecklistItem(
                            EventChecklistEntity(
                                id = existing?.id ?: "",
                                workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                                ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                                updatedAt = System.currentTimeMillis(), updatedBy = "", syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                                eventId = event.id, subEventId = existing?.subEventId, category = category.name, title = title.trim(),
                                assignedPersonOrVendor = assignee.trim(), phone = phone.trim(),
                                estimatedCost = if (isOwner) estCost.toLongOrNull() ?: 0L else (existing?.estimatedCost ?: 0L),
                                dueDateTime = existing?.dueDateTime ?: (System.currentTimeMillis() + 6 * 3600_000L),
                                dependencyNote = dependency.trim(), isCompleted = existing?.isCompleted ?: false, notes = existing?.notes ?: ""
                            ),
                            activeActorCode
                        ) { onToast(if (existing == null) "Added task: ${title.trim()}" else "Updated task: ${title.trim()}") }
                        showAddTask = false
                        editingTask = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
