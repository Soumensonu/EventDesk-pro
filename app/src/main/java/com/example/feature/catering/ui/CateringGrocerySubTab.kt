package com.example.feature.catering.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.catering.GroceryBatchEntity
import com.example.core.database.catering.GroceryItemEntity
import com.example.core.i18n.AppLanguage
import com.example.feature.catering.domain.CateringMode
import com.example.feature.catering.domain.CateringWhatsAppFormatter
import com.example.feature.catering.domain.PantryMatchSuggestion
import com.example.feature.catering.domain.ShopCategory
import com.example.feature.catering.domain.formatQty
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CateringGrocerySubTab(
    eventTitle: String,
    venue: String,
    eventDate: String,
    session: CateringSessionEntity,
    batches: List<GroceryBatchEntity>,
    allItems: List<GroceryItemEntity>,
    pantrySuggestionsProvider: (String) -> List<PantryMatchSuggestion>,
    defaultShareLanguage: AppLanguage,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onGenerateBase: () -> Unit,
    onToggleLock: (Boolean) -> Unit,
    onCreateDelta: (Int, Int, Int) -> Unit,
    onUpdateItem: (GroceryItemEntity) -> Unit,
    onApplyPantryDeduction: (PantryMatchSuggestion) -> Unit,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    val mode = runCatching { CateringMode.valueOf(session.cateringMode) }.getOrDefault(CateringMode.FULL_CATERING)
    val hidePurchaseCosts = mode == CateringMode.LABOR_CONTRACT

    if (mode == CateringMode.OUTSOURCED_VENDOR) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(22.dp)) {
                Text("Outsourced Vendor Mode", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(6.dp))
                Text("Grocery calculator is automatically hidden because catering is outsourced. Use the Menu & Plates tabs to track vendor plates and margins.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
            }
        }
        return
    }

    var selectedBatchId by remember(session.id, batches.size) {
        mutableStateOf(batches.firstOrNull()?.id)
    }
    LaunchedEffect(batches) {
        if (selectedBatchId == null || batches.none { it.id == selectedBatchId }) {
            selectedBatchId = batches.firstOrNull()?.id
        }
    }

    val activeBatch = batches.firstOrNull { it.id == selectedBatchId } ?: batches.firstOrNull()
    val batchItems = remember(activeBatch?.id, allItems) {
        if (activeBatch == null) emptyList() else allItems.filter { it.batchId == activeBatch.id }
    }
    val pantrySuggestions = remember(activeBatch?.id, batchItems) {
        if (activeBatch == null) emptyList() else pantrySuggestionsProvider(activeBatch.id)
    }

    val expandedCats = remember { mutableStateMapOf<ShopCategory, Boolean>().apply { ShopCategory.entries.forEach { put(it, true) } } }
    var showDeltaDialog by remember { mutableStateOf(false) }
    var shareModalCategory by remember { mutableStateOf<ShopCategory?>(null) }
    var costEditItem by remember { mutableStateOf<GroceryItemEntity?>(null) }
    var photoTargetItem by remember { mutableStateOf<GroceryItemEntity?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = photoTargetItem
        if (uri != null && target != null) {
            onUpdateItem(target.copy(billPhotoUri = uri.toString()))
            onToast("Bill photo attached to ${target.ingredientName}")
        }
        photoTargetItem = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Controls: Base vs Delta chips + Generate / Lock
            item {
                if (batches.isEmpty()) {
                    GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                        Text("Auto Grocery Engine Ready", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                        Spacer(Modifier.height(4.dp))
                        Text("Generate a smart, unit-merged shopping list grouped into 5 vendor shops from your menu & rules.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                        Spacer(Modifier.height(14.dp))
                        GoldPrimaryButton(
                            text = "Generate Base Grocery List",
                            onClick = onGenerateBase,
                            modifier = Modifier.fillMaxWidth(),
                            leadingContent = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianBgTop, modifier = Modifier.size(18.dp))
                            }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Grocery Batches", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (activeBatch?.batchType == "BASE_LIST") {
                                Surface(
                                    onClick = { onToggleLock(!session.isBaseGroceryLocked) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (session.isBaseGroceryLocked) StatusAmber.copy(alpha = 0.2f) else tokens.chipFill,
                                    border = BorderStroke(1.dp, if (session.isBaseGroceryLocked) StatusAmber else tokens.subtleBorder),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (session.isBaseGroceryLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = null,
                                            tint = if (session.isBaseGroceryLocked) StatusAmber else tokens.textMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (session.isBaseGroceryLocked) "Locked" else "Lock Base",
                                            style = EventDeskTypography.labelSmall,
                                            color = if (session.isBaseGroceryLocked) StatusAmber else tokens.textPrimary
                                        )
                                    }
                                }
                                if (!session.isBaseGroceryLocked) {
                                    TextButton(onClick = onGenerateBase) {
                                        Text("Refresh", color = tokens.goldText, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(batches, key = { it.id }) { batch ->
                            val selected = batch.id == activeBatch?.id
                            val isDelta = batch.batchType == "DELTA_EXTRA_GUESTS"
                            Surface(
                                onClick = { selectedBatchId = batch.id },
                                shape = RoundedCornerShape(50),
                                color = if (selected) (if (isDelta) StatusEmerald else tokens.goldAccent) else tokens.chipFill,
                                border = BorderStroke(1.dp, if (selected) Color.Transparent else tokens.subtleBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = batch.label,
                                    style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ObsidianBgTop else tokens.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    if (hidePurchaseCosts) {
                        Spacer(Modifier.height(8.dp))
                        StatusPill(label = "LABOR CONTRACT: SHARE-ONLY CLIENT LIST", color = StatusAmber, dotVisible = false)
                    }
                }
            }

            // Own Pantry Smart Alert Banner
            if (pantrySuggestions.isNotEmpty() && activeBatch != null) {
                item {
                    GlassCard(cornerRadius = 16.dp, strong = true, goldBorder = true, contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Own Pantry Match (${pantrySuggestions.size} items in stock)",
                                style = EventDeskTypography.titleMedium,
                                color = tokens.goldText
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        pantrySuggestions.take(3).forEach { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "You have ${formatQty(s.availableQty, s.unit)} ${s.itemName}",
                                    style = EventDeskTypography.bodyMedium,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onApplyPantryDeduction(s) }) {
                                    Text("Deduct ${formatQty(s.deductibleQty, s.unit)}", color = StatusEmerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 5 Collapsible Shop Accordions
            if (activeBatch != null) {
                val grouped = batchItems.groupBy {
                    runCatching { ShopCategory.valueOf(it.shopCategory) }.getOrDefault(ShopCategory.GROCERY_SPICES)
                }
                ShopCategory.entries.forEach { category ->
                    val itemsInShop = grouped[category].orEmpty()
                    if (itemsInShop.isNotEmpty()) {
                        item(key = "shop_${category.name}") {
                            val isExpanded = expandedCats[category] ?: true
                            val boughtCount = itemsInShop.count { it.isPurchased }
                            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedCats[category] = !isExpanded }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(category.label, style = EventDeskTypography.titleMedium, color = tokens.goldText)
                                        Text("$boughtCount/${itemsInShop.size} purchased", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    }
                                    Surface(
                                        onClick = { shareModalCategory = category },
                                        shape = RoundedCornerShape(10.dp),
                                        color = StatusEmerald.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.4f)),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share on WhatsApp", tint = StatusEmerald, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("WhatsApp", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                        }
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = tokens.textMuted,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                                        itemsInShop.forEach { item ->
                                            val rawQty = item.manualAdjustedQty ?: item.autoCalculatedQty
                                            val netQty = (rawQty - item.pantryDeductedQty).coerceAtLeast(0.0)
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = tokens.chipFill
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(
                                                            onClick = { onUpdateItem(item.copy(isPurchased = !item.isPurchased)) }
                                                        ) {
                                                            Icon(
                                                                if (item.isPurchased) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                                contentDescription = "Mark purchased",
                                                                tint = if (item.isPurchased) StatusEmerald else tokens.textMuted,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(item.ingredientName, style = EventDeskTypography.titleMedium.copy(fontSize = 13.sp), color = tokens.textPrimary)
                                                            if (item.prepNote.isNotBlank()) {
                                                                Text(item.prepNote, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                                            }
                                                            if (item.pantryDeductedQty > 0) {
                                                                Text("Deducted ${formatQty(item.pantryDeductedQty, item.unit)} from Pantry", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                                            }
                                                        }
                                                        // Stepper for manual qty adjust
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(
                                                                onClick = {
                                                                    val step = if (item.unit == "pcs" || item.unit == "jar") 1.0 else 0.5
                                                                    val updated = (rawQty - step).coerceAtLeast(0.0)
                                                                    onUpdateItem(item.copy(manualAdjustedQty = updated))
                                                                }
                                                            ) {
                                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                                                            }
                                                            Text(
                                                                text = formatQty(netQty, item.unit),
                                                                style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                                color = tokens.goldText
                                                            )
                                                            IconButton(
                                                                onClick = {
                                                                    val step = if (item.unit == "pcs" || item.unit == "jar") 1.0 else 0.5
                                                                    onUpdateItem(item.copy(manualAdjustedQty = rawQty + step))
                                                                }
                                                            ) {
                                                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = tokens.goldAccent, modifier = Modifier.size(16.dp))
                                                            }
                                                        }
                                                    }

                                                    if (!hidePurchaseCosts) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(start = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Surface(
                                                                onClick = { costEditItem = item },
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = tokens.goldAccent.copy(alpha = 0.14f),
                                                                modifier = Modifier.minimumInteractiveComponentSize()
                                                            ) {
                                                                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                                    CurrencyText(
                                                                        amount = item.actualPurchasedCost,
                                                                        privacyMasked = isOwner && privacyMasked,
                                                                        style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                        color = if (item.actualPurchasedCost > 0) StatusEmerald else tokens.goldText
                                                                    )
                                                                }
                                                            }
                                                            TextButton(onClick = {
                                                                photoTargetItem = item
                                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                            }) {
                                                                Icon(
                                                                    Icons.Rounded.AddAPhoto,
                                                                    contentDescription = null,
                                                                    tint = if (item.billPhotoUri != null) StatusEmerald else tokens.textMuted,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Spacer(Modifier.width(4.dp))
                                                                Text(
                                                                    if (item.billPhotoUri != null) "Bill Attached ✓" else "Attach Bill",
                                                                    color = if (item.billPhotoUri != null) StatusEmerald else tokens.textMuted,
                                                                    fontSize = 11.sp
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating gold + Extra Guests (Delta) button
        if (batches.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                GoldPrimaryButton(
                    text = "+ Extra Guests (Delta)",
                    onClick = { showDeltaDialog = true },
                    modifier = Modifier.testTag("delta_extra_guests_fab")
                )
            }
        }
    }

    if (showDeltaDialog) {
        DeltaExtraGuestsDialog(
            defaultNonVegPct = session.nonVegPercent,
            onDismiss = { showDeltaDialog = false },
            onCreate = { extra, nvPct ->
                onCreateDelta(extra, nvPct, 100 - nvPct)
                showDeltaDialog = false
            }
        )
    }

    if (costEditItem != null) {
        val target = costEditItem!!
        var amtText by remember(target.id) { mutableStateOf(if (target.actualPurchasedCost > 0) target.actualPurchasedCost.toString() else "") }
        Dialog(onDismissRequest = { costEditItem = null }) {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Actual Bill Cost", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                Text(target.ingredientName, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { amtText = it.filter(Char::isDigit) },
                    label = { Text("Actual Cost (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton(
                    text = "Save Cost",
                    onClick = {
                        onUpdateItem(target.copy(actualPurchasedCost = amtText.toLongOrNull() ?: 0L, isPurchased = true))
                        costEditItem = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (shareModalCategory != null && activeBatch != null) {
        val cat = shareModalCategory!!
        val itemsForCat = batchItems.filter { it.shopCategory == cat.name }
        var pickedLang by remember { mutableStateOf(defaultShareLanguage) }
        val preview = CateringWhatsAppFormatter.formatShopList(
            language = pickedLang,
            eventTitle = eventTitle,
            venue = venue,
            eventDate = eventDate,
            sessionName = session.sessionName,
            batchLabel = activeBatch.label,
            guestCount = activeBatch.guestCountCovered,
            shopCategory = cat,
            items = itemsForCat
        )

        Dialog(onDismissRequest = { shareModalCategory = null }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                Text("Share ${cat.label}", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                Spacer(Modifier.height(6.dp))
                Text("Select WhatsApp Share Language (8 Languages):", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val sel = pickedLang == lang
                        Surface(
                            onClick = { pickedLang = lang },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) StatusEmerald.copy(alpha = 0.25f) else tokens.chipFill,
                            border = BorderStroke(1.dp, if (sel) StatusEmerald else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                lang.nativeName,
                                style = EventDeskTypography.labelSmall,
                                color = if (sel) StatusEmerald else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(color = tokens.chipFill, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        preview.take(420) + if (preview.length > 420) "\n..." else "",
                        style = EventDeskTypography.bodyMedium.copy(fontSize = 11.sp),
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(
                    text = "Send via WhatsApp / Share",
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, preview)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Share ${cat.label}"))
                        }.onFailure {
                            onToast("Share intent unavailable on this device")
                        }
                        shareModalCategory = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DeltaExtraGuestsDialog(
    defaultNonVegPct: Int,
    onDismiss: () -> Unit,
    onCreate: (Int, Int) -> Unit
) {
    val tokens = EventDeskTokens.current
    var extraText by remember { mutableStateOf("80") }
    var nvPct by remember { mutableIntStateOf(defaultNonVegPct) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Text("+ Extra Guests (Delta)", style = EventDeskTypography.titleLarge, color = tokens.goldText)
            Text("Creates a separate incremental grocery batch without touching your locked Base List.", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = extraText,
                onValueChange = { extraText = it.filter(Char::isDigit) },
                label = { Text("Extra Guest Count") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text("Delta Split: Non-Veg $nvPct% • Veg ${100 - nvPct}%", style = EventDeskTypography.labelSmall, color = tokens.goldText)
            Slider(value = nvPct.toFloat(), onValueChange = { nvPct = it.toInt() }, valueRange = 0f..100f)
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Generate Delta Batch",
                enabled = (extraText.toIntOrNull() ?: 0) > 0,
                onClick = { onCreate(extraText.toIntOrNull() ?: 0, nvPct) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
