package com.example.feature.catering.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.catering.LiveCounterEntity
import com.example.core.database.catering.RecipeIngredientEntity
import com.example.core.database.catering.RecipeMasterEntity
import com.example.core.database.catering.SessionDishEntity
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.catering.domain.CateringCalculators
import com.example.feature.catering.domain.CateringMode
import com.example.feature.catering.domain.CounterMode
import com.example.feature.catering.domain.DietTag
import com.example.feature.catering.domain.RecipeCategory
import com.example.feature.catering.domain.RegionTag
import com.example.feature.catering.domain.ServiceStyle
import com.example.feature.catering.domain.VendorPricingType
import com.example.feature.catering.recipe.RecipeEditorSheet
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.ModalSheetHeader
import com.example.ui.components.rememberNonSwipeDismissSheetState
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import java.util.UUID
import kotlin.math.ceil

@Composable
fun CateringMenuSubTab(
    session: CateringSessionEntity,
    dishes: List<SessionDishEntity>,
    recipes: List<RecipeMasterEntity>,
    counters: List<LiveCounterEntity>,
    showLiveCounters: Boolean,
    isOwner: Boolean,
    privacyMasked: Boolean,
    onEditSession: () -> Unit,
    onAddDish: (String, String?) -> Unit,
    onCreateAndAddCustomDish: (RecipeMasterEntity, List<RecipeIngredientEntity>) -> Unit,
    onRemoveDish: (String) -> Unit,
    onSaveCounter: (LiveCounterEntity, Int) -> Unit,
    onDeleteCounter: (String) -> Unit,
    onOpenRecipeStudio: () -> Unit,
    onUpdateOutsourcedSummary: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val mode = runCatching { CateringMode.valueOf(session.cateringMode) }.getOrDefault(CateringMode.FULL_CATERING)
    val style = runCatching { ServiceStyle.valueOf(session.serviceStyle) }.getOrDefault(ServiceStyle.BUFFET)
    val totalPrep = CateringCalculators.totalPrepGuests(session)
    val recipesById = recipes.associateBy { it.id }

    var showAddDishSheet by remember { mutableStateOf(false) }
    var showCustomRecipeSheet by remember { mutableStateOf(false) }
    var showAddCounterDialog by remember { mutableStateOf(false) }
    var outsourcedText by remember(session.id) { mutableStateOf(session.outsourcedMenuSummary) }

    val groupedDishes = dishes.groupBy { link ->
        val cat = recipesById[link.recipeId]?.category ?: RecipeCategory.MAIN_COURSE.name
        runCatching { RecipeCategory.valueOf(cat) }.getOrDefault(RecipeCategory.MAIN_COURSE)
    }.toSortedMap(compareBy { it.order })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Session Summary Glass Card + Veg/Non-Veg Ratio Bar
        item {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(label = mode.shortLabel.uppercase(), color = tokens.goldAccent, dotVisible = false)
                        StatusPill(label = style.name.replace("_", "-"), color = StatusEmerald, dotVisible = false)
                    }
                    IconButton(onClick = onEditSession) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit session", tint = tokens.goldText, modifier = Modifier.size(19.dp))
                    }
                }
                Text(session.sessionName, style = EventDeskTypography.headlineLarge, color = tokens.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Confirmed: ${session.confirmedGuests}  •  Prep Total: $totalPrep guests",
                    style = EventDeskTypography.bodyMedium,
                    color = tokens.textMuted
                )

                // Color-coded Non-Veg vs Veg Ratio Bar
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Non-Veg ${session.nonVegPercent}% (${(totalPrep * session.nonVegPercent) / 100})", style = EventDeskTypography.labelSmall, color = StatusCrimson)
                    Text("Veg ${session.vegPercent}% (${(totalPrep * session.vegPercent) / 100})", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                }
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                ) {
                    if (session.nonVegPercent > 0) {
                        Box(
                            modifier = Modifier
                                .weight(session.nonVegPercent.toFloat())
                                .height(8.dp)
                                .background(StatusCrimson)
                        )
                    }
                    if (session.vegPercent > 0) {
                        Box(
                            modifier = Modifier
                                .weight(session.vegPercent.toFloat())
                                .height(8.dp)
                                .background(StatusEmerald)
                        )
                    }
                }
            }
        }

        // Mode-aware menu area
        if (mode == CateringMode.OUTSOURCED_VENDOR) {
            item {
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                    Text("Outsourced Vendor Menu Summary", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                    Text("Recipe Builder & Grocery Calculator are auto-hidden in Outsourced Vendor mode.", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = outsourcedText,
                        onValueChange = { outsourcedText = it },
                        label = { Text("Agreed Vendor Menu") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton(
                        text = "Save Vendor Menu",
                        onClick = { onUpdateOutsourcedSummary(outsourcedText) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Menu (${dishes.size} dishes)", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onOpenRecipeStudio) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Recipe Studio", color = tokens.goldText)
                        }
                    }
                }
                GoldPrimaryButton(
                    text = "+ Add Dish from Recipe Studio",
                    onClick = { showAddDishSheet = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (dishes.isEmpty()) {
                item {
                    GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                        Text("No dishes linked yet", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                        Text("Tap above to add regional Pan-India recipes for auto grocery scaling.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    }
                }
            } else {
                groupedDishes.forEach { (category, links) ->
                    item(key = "hdr_${category.name}") {
                        Text(category.label.uppercase(), style = EventDeskTypography.labelSmall, color = tokens.goldText)
                    }
                    items(links, key = { "dish_${it.id}" }) { link ->
                        val recipe = recipesById[link.recipeId]
                        val effectiveDiet = runCatching {
                            DietTag.valueOf(link.overrideDietTag ?: recipe?.dietTag ?: "ALL")
                        }.getOrDefault(DietTag.ALL)
                        val targetGuests = CateringCalculators.targetGuestsForDish(totalPrep, effectiveDiet, session.nonVegPercent, session.vegPercent)
                        val dietColor = when (effectiveDiet) {
                            DietTag.NON_VEG_ONLY -> StatusCrimson
                            DietTag.VEG_ONLY -> StatusEmerald
                            DietTag.ALL -> tokens.goldAccent
                        }
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            goldBorder = false,
                            contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = dietColor, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recipe?.name ?: "Custom Dish",
                                        style = EventDeskTypography.titleMedium,
                                        color = tokens.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Scaled for $targetGuests guests • ${recipe?.regionTag?.replace("_", " ") ?: ""}",
                                        style = EventDeskTypography.labelMedium,
                                        color = tokens.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(label = effectiveDiet.label, color = dietColor, dotVisible = false)
                                IconButton(
                                    onClick = { onRemoveDish(link.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove dish", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Counters Section (Tier 3 controlled)
        if (showLiveCounters) {
            item(key = "live_counters_hdr") {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Counters (${counters.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    TextButton(onClick = { showAddCounterDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                        Text("Add Counter", color = tokens.goldText)
                    }
                }
            }
            items(counters, key = { "counter_${it.id}" }) { counter ->
                val isOwn = counter.counterMode == CounterMode.OWN_COUNTER.name
                val estUnits = ceil(totalPrep * (counter.attachmentPercent / 100.0)).toInt()
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    goldBorder = isOwn,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = if (isOwn) StatusEmerald else StatusAmber, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = counter.counterName,
                                style = EventDeskTypography.titleMedium,
                                color = tokens.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Est. $estUnits servings (${counter.attachmentPercent}%)",
                                style = EventDeskTypography.labelMedium,
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(label = if (isOwn) "OWN" else "VENDOR", color = if (isOwn) StatusEmerald else StatusAmber, dotVisible = false)
                        IconButton(
                            onClick = { onDeleteCounter(counter.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete counter", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Slider(
                        value = counter.attachmentPercent.toFloat(),
                        onValueChange = { newPct ->
                            onSaveCounter(counter.copy(attachmentPercent = newPct.toInt()), totalPrep)
                        },
                        valueRange = 10f..100f,
                        colors = SliderDefaults.colors(thumbColor = tokens.goldAccent, activeTrackColor = tokens.goldAccent)
                    )
                    if (!isOwn && isOwner) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (counter.vendorPricingType == VendorPricingType.FIXED_CONTRACT.name) "Fixed Contract" else "Per Unit (₹${counter.rate})",
                                style = EventDeskTypography.labelMedium,
                                color = tokens.textMuted
                            )
                            val cost = if (counter.vendorPricingType == VendorPricingType.FIXED_CONTRACT.name) counter.rate else counter.rate * estUnits.toLong()
                            CurrencyText(cost, privacyMasked, EventDeskTypography.labelLarge, StatusAmber)
                        }
                    }
                }
            }
        }
    }

    if (showAddDishSheet) {
        AddDishPickerSheet(
            recipes = recipes,
            onPick = { recId, dietOverride ->
                onAddDish(recId, dietOverride)
                showAddDishSheet = false
            },
            onOpenFullCustomRecipe = {
                showAddDishSheet = false
                showCustomRecipeSheet = true
            },
            onQuickAddCustomDish = { name, category, diet ->
                val recId = "rec_quick_${UUID.randomUUID().toString().take(8)}"
                val quickRecipe = RecipeMasterEntity(
                    id = recId,
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = System.currentTimeMillis(),
                    updatedBy = SeedData.OWNER_BUSINESS_ID,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    name = name.trim(),
                    category = category.name,
                    regionTag = RegionTag.PAN_INDIA.name,
                    dietTag = diet.name,
                    baseGuestCount = 100,
                    isDefaultSeeded = false,
                    isCustom = true
                )
                onCreateAndAddCustomDish(quickRecipe, emptyList())
                showAddDishSheet = false
            },
            onDismiss = { showAddDishSheet = false }
        )
    }

    if (showCustomRecipeSheet) {
        RecipeEditorSheet(
            editing = null,
            existingIngredients = emptyList(),
            primaryButtonLabel = "Save & Add to Menu",
            onSave = { rec, ings ->
                onCreateAndAddCustomDish(rec, ings)
                showCustomRecipeSheet = false
            },
            onDismiss = { showCustomRecipeSheet = false }
        )
    }

    if (showAddCounterDialog) {
        AddLiveCounterDialog(
            sessionId = session.id,
            totalPrepGuests = totalPrep,
            onSave = {
                onSaveCounter(it, totalPrep)
                showAddCounterDialog = false
            },
            onDismiss = { showAddCounterDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDishPickerSheet(
    recipes: List<RecipeMasterEntity>,
    onPick: (String, String?) -> Unit,
    onOpenFullCustomRecipe: () -> Unit,
    onQuickAddCustomDish: (String, RecipeCategory, DietTag) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val sheetState = rememberNonSwipeDismissSheetState()
    BackHandler { onDismiss() }

    var search by remember { mutableStateOf("") }
    var showQuickAdd by remember { mutableStateOf(false) }
    var quickName by remember { mutableStateOf("") }
    var quickDiet by remember { mutableStateOf(DietTag.ALL) }
    var quickCategory by remember { mutableStateOf(RecipeCategory.MAIN_COURSE) }

    val filtered = recipes.filter { search.isBlank() || it.name.contains(search, true) || it.regionTag.contains(search, true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            ModalSheetHeader(
                title = "Add Dish to Menu",
                subtitle = "Create a custom recipe or pick from your library",
                onClose = onDismiss,
                closeTestTag = "add_dish_sheet_close"
            )

            // Pinned prominent Custom Dish button at top
            GoldPrimaryButton(
                text = "+ Create Custom Dish / New Recipe",
                onClick = onOpenFullCustomRecipe,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_custom_dish_button")
            )
            Spacer(Modifier.height(8.dp))

            // Quick inline custom dish option
            OutlinedButton(
                onClick = { showQuickAdd = !showQuickAdd },
                border = BorderStroke(1.dp, tokens.glassBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("toggle_quick_custom_dish")
            ) {
                Text(
                    text = if (showQuickAdd) "Hide Quick Custom Dish" else "Add Dish Name Only (Quick Custom)",
                    color = tokens.goldText,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(visible = showQuickAdd) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    cornerRadius = 16.dp,
                    goldBorder = true,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    OutlinedTextField(
                        value = quickName,
                        onValueChange = { quickName = it },
                        label = { Text("Custom Dish Name *") },
                        placeholder = { Text("e.g. Royal Malai Kofta") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_custom_dish_name")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EventDeskDropdownField(
                            label = "Diet Tag",
                            selectedText = quickDiet.label,
                            options = DietTag.entries,
                            optionLabel = { it.label },
                            onSelect = { quickDiet = it },
                            modifier = Modifier.weight(1f),
                            testTag = "quick_dish_diet_dropdown"
                        )
                        EventDeskDropdownField(
                            label = "Category",
                            selectedText = quickCategory.label,
                            options = RecipeCategory.entries,
                            optionLabel = { it.label },
                            onSelect = { quickCategory = it },
                            modifier = Modifier.weight(1.2f),
                            testTag = "quick_dish_category_dropdown"
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton(
                        text = "Add to Menu",
                        enabled = quickName.isNotBlank(),
                        onClick = { onQuickAddCustomDish(quickName, quickCategory, quickDiet) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_custom_dish_add_button")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = tokens.subtleBorder)
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search Bengali, Mutton, Paneer, Biryani...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filtered.take(25).forEach { recipe ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        goldBorder = false,
                        onClick = { onPick(recipe.id, null) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = recipe.name,
                                    style = EventDeskTypography.titleMedium,
                                    color = tokens.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${recipe.regionTag.replace("_", " ")} • Base ${recipe.baseGuestCount} guests",
                                    style = EventDeskTypography.labelMedium,
                                    color = tokens.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(
                                label = runCatching { DietTag.valueOf(recipe.dietTag).label }.getOrDefault("All"),
                                color = when (recipe.dietTag) {
                                    "NON_VEG_ONLY" -> StatusCrimson
                                    "VEG_ONLY" -> StatusEmerald
                                    else -> tokens.goldAccent
                                },
                                dotVisible = false
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AddLiveCounterDialog(
    sessionId: String,
    totalPrepGuests: Int,
    onSave: (LiveCounterEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf("Ice Cream Parlour") }
    var isOwn by remember { mutableStateOf(true) }
    var pct by remember { mutableIntStateOf(85) }
    var rateText by remember { mutableStateOf("18000") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Text("Add Live Counter", style = EventDeskTypography.titleLarge, color = tokens.goldText)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Counter Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isOwn) "Own Counter (Auto Grocery)" else "Outsourced Vendor", style = EventDeskTypography.bodyMedium, color = tokens.textPrimary)
                Switch(checked = isOwn, onCheckedChange = { isOwn = it })
            }
            Text("Guest Attachment: $pct% (~${ceil(totalPrepGuests * (pct / 100.0)).toInt()} servings)", style = EventDeskTypography.labelMedium, color = tokens.goldText)
            Slider(value = pct.toFloat(), onValueChange = { pct = it.toInt() }, valueRange = 15f..100f)
            if (!isOwn) {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter(Char::isDigit) },
                    label = { Text("Fixed Vendor Rate (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Live Counter",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        LiveCounterEntity(
                            id = "lc_${UUID.randomUUID().toString().take(8)}",
                            workspaceId = SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = SeedData.OWNER_BUSINESS_ID,
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            sessionId = sessionId,
                            counterName = name.trim(),
                            counterMode = if (isOwn) CounterMode.OWN_COUNTER.name else CounterMode.VENDOR_OUTSOURCED.name,
                            attachmentPercent = pct,
                            vendorPricingType = VendorPricingType.FIXED_CONTRACT.name,
                            rate = if (isOwn) 0L else (rateText.toLongOrNull() ?: 0L),
                            estimatedUnits = ceil(totalPrepGuests * (pct / 100.0)).toInt(),
                            notes = ""
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
