package com.example.feature.catering.recipe

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.catering.RecipeIngredientEntity
import com.example.core.database.catering.RecipeMasterEntity
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.catering.domain.DietTag
import com.example.feature.catering.domain.RecipeCategory
import com.example.feature.catering.domain.RegionTag
import com.example.feature.catering.domain.ShopCategory
import com.example.feature.catering.ui.CateringDataState
import com.example.ui.components.DiscardChangesDialog
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.components.ModalSheetHeader
import com.example.ui.components.rememberNonSwipeDismissSheetState
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import java.util.UUID

@Composable
fun RecipeStudioScreen(
    cateringState: CateringDataState,
    onSaveRecipe: (RecipeMasterEntity, List<RecipeIngredientEntity>) -> Unit,
    onDuplicateRecipe: (String) -> Unit,
    onDeleteCustomRecipe: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = EventDeskTokens.current
    BackHandler { onBack() }

    var search by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf<RegionTag?>(null) }
    var selectedDiet by remember { mutableStateOf<DietTag?>(null) }
    var editingRecipe by remember { mutableStateOf<RecipeMasterEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = cateringState.recipes.filter { r ->
        (search.isBlank() || r.name.contains(search, true)) &&
            (selectedRegion == null || r.regionTag == selectedRegion!!.name) &&
            (selectedDiet == null || r.dietTag == selectedDiet!!.name)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("recipe_studio_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Recipe Studio", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text("${cateringState.recipes.size} editable Pan-India templates", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
            }
            TextButton(onClick = onResetDefaults) {
                Icon(Icons.Rounded.Restore, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset", color = StatusAmber)
            }
        }

        Column(modifier = Modifier.padding(horizontal = 14.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search Mutton Kosha, Biryani, Avial...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChipPill("All Regions", selectedRegion == null) { selectedRegion = null }
                }
                items(RegionTag.entries) { reg ->
                    FilterChipPill(reg.label, selectedRegion == reg) { selectedRegion = reg }
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChipPill("All Diets", selectedDiet == null) { selectedDiet = null }
                }
                items(DietTag.entries) { d ->
                    FilterChipPill(d.label, selectedDiet == d) { selectedDiet = d }
                }
            }
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(
                text = "+ Create Custom Recipe",
                onClick = {
                    editingRecipe = null
                    showEditor = true
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { recipe ->
                val ingList = cateringState.ingredientsByRecipeId[recipe.id].orEmpty()
                val dietColor = when (recipe.dietTag) {
                    "NON_VEG_ONLY" -> StatusCrimson
                    "VEG_ONLY" -> StatusEmerald
                    else -> tokens.goldAccent
                }
                GlassCard(cornerRadius = 18.dp, goldBorder = recipe.isCustom, contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(recipe.name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(
                                text = "${recipe.regionTag.replace("_", " ")} • Base ${recipe.baseGuestCount} guests • ${ingList.size} ingredients",
                                style = EventDeskTypography.labelMedium,
                                color = tokens.textMuted
                            )
                        }
                        StatusPill(
                            label = runCatching { DietTag.valueOf(recipe.dietTag).label }.getOrDefault("All"),
                            color = dietColor,
                            dotVisible = false
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = {
                            editingRecipe = recipe
                            showEditor = true
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit recipe", tint = tokens.goldText, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDuplicateRecipe(recipe.id) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate recipe", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                        if (recipe.isCustom) {
                            IconButton(onClick = { onDeleteCustomRecipe(recipe.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete custom recipe", tint = StatusCrimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        RecipeEditorSheet(
            editing = editingRecipe,
            existingIngredients = editingRecipe?.let { cateringState.ingredientsByRecipeId[it.id].orEmpty() }.orEmpty(),
            onSave = { r, ings ->
                onSaveRecipe(r, ings)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = EventDeskTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.goldAccent else tokens.chipFill,
        border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            label,
            style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) ObsidianBgTop else tokens.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

private val COMMON_UNITS = listOf("kg", "g", "L", "ml", "pcs", "pkt", "dozen", "box", "bundle", "tin")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecipeEditorSheet(
    editing: RecipeMasterEntity?,
    existingIngredients: List<RecipeIngredientEntity>,
    onSave: (RecipeMasterEntity, List<RecipeIngredientEntity>) -> Unit,
    onDismiss: () -> Unit,
    primaryButtonLabel: String = "Save Recipe"
) {
    val tokens = EventDeskTokens.current
    val sheetState = rememberNonSwipeDismissSheetState()

    val initName = editing?.name ?: ""
    val initBase = (editing?.baseGuestCount ?: 100).toString()
    val initCategory = runCatching { RecipeCategory.valueOf(editing?.category ?: "") }.getOrDefault(RecipeCategory.MAIN_COURSE)
    val initRegion = runCatching { RegionTag.valueOf(editing?.regionTag ?: "") }.getOrDefault(RegionTag.PAN_INDIA)
    val initDiet = runCatching { DietTag.valueOf(editing?.dietTag ?: "") }.getOrDefault(DietTag.ALL)

    var name by remember { mutableStateOf(initName) }
    var baseGuestsText by remember { mutableStateOf(initBase) }
    var category by remember { mutableStateOf(initCategory) }
    var region by remember { mutableStateOf(initRegion) }
    var diet by remember { mutableStateOf(initDiet) }
    var showDiscard by remember { mutableStateOf(false) }

    val draftIngredients = remember {
        mutableStateListOf<RecipeIngredientEntity>().apply {
            if (existingIngredients.isNotEmpty()) addAll(existingIngredients)
            else add(
                RecipeIngredientEntity(
                    id = "ing_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = System.currentTimeMillis(),
                    updatedBy = SeedData.OWNER_BUSINESS_ID,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    recipeId = "",
                    ingredientName = "",
                    quantityForBase = 1.0,
                    unit = "kg",
                    shopCategory = ShopCategory.GROCERY_SPICES.name,
                    prepNote = ""
                )
            )
        }
    }

    val isDirty = name != initName ||
        baseGuestsText != initBase ||
        category != initCategory ||
        region != initRegion ||
        diet != initDiet ||
        draftIngredients.any { it.ingredientName.isNotBlank() && editing == null }

    val requestClose: () -> Unit = {
        if (isDirty) showDiscard = true else onDismiss()
    }
    BackHandler { requestClose() }

    if (showDiscard) {
        DiscardChangesDialog(
            onConfirmDiscard = {
                showDiscard = false
                onDismiss()
            },
            onKeepEditing = { showDiscard = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestClose,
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
                title = if (editing == null) "New Recipe" else "Edit Recipe",
                subtitle = "Define dish category, region, diet tag & base ingredients",
                onClose = requestClose,
                closeTestTag = "recipe_editor_close"
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dish Name *") },
                    singleLine = true,
                    modifier = Modifier.weight(2f)
                )
                OutlinedTextField(
                    value = baseGuestsText,
                    onValueChange = { baseGuestsText = it.filter(Char::isDigit) },
                    label = { Text("Base Guests") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            EventDeskDropdownField(
                label = "Dish Category",
                selectedText = category.label,
                options = RecipeCategory.entries,
                optionLabel = { it.label },
                onSelect = { category = it },
                testTag = "recipe_category_dropdown"
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EventDeskDropdownField(
                    label = "Region",
                    selectedText = region.label,
                    options = RegionTag.entries,
                    optionLabel = { it.label },
                    onSelect = { region = it },
                    modifier = Modifier.weight(1f),
                    testTag = "recipe_region_dropdown"
                )
                EventDeskDropdownField(
                    label = "Diet Tag",
                    selectedText = diet.label,
                    options = DietTag.entries,
                    optionLabel = { it.label },
                    onSelect = { diet = it },
                    modifier = Modifier.weight(1f),
                    testTag = "recipe_diet_dropdown"
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("INGREDIENTS (${draftIngredients.size})", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                TextButton(onClick = {
                    draftIngredients.add(
                        RecipeIngredientEntity(
                            id = "ing_${UUID.randomUUID().toString().take(8)}",
                            workspaceId = SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = SeedData.OWNER_BUSINESS_ID,
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            recipeId = "",
                            ingredientName = "",
                            quantityForBase = 1.0,
                            unit = "kg",
                            shopCategory = ShopCategory.GROCERY_SPICES.name,
                            prepNote = ""
                        )
                    )
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                    Text("Add Row", color = tokens.goldText)
                }
            }

            draftIngredients.forEachIndexed { idx, ing ->
                val currentShop = runCatching { ShopCategory.valueOf(ing.shopCategory) }.getOrDefault(ShopCategory.GROCERY_SPICES)
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    cornerRadius = 14.dp,
                    goldBorder = false,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = ing.ingredientName,
                            onValueChange = { draftIngredients[idx] = ing.copy(ingredientName = it) },
                            label = { Text("Item") },
                            singleLine = true,
                            modifier = Modifier.weight(1.7f)
                        )
                        OutlinedTextField(
                            value = if (ing.quantityForBase == 0.0) "" else ing.quantityForBase.toString(),
                            onValueChange = { draftIngredients[idx] = ing.copy(quantityForBase = it.toDoubleOrNull() ?: 0.0) },
                            label = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        IconButton(
                            onClick = { if (draftIngredients.size > 1) draftIngredients.removeAt(idx) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EventDeskDropdownField(
                            label = "Unit",
                            selectedText = ing.unit,
                            options = COMMON_UNITS,
                            optionLabel = { it },
                            onSelect = { draftIngredients[idx] = ing.copy(unit = it) },
                            modifier = Modifier.weight(0.9f)
                        )
                        EventDeskDropdownField(
                            label = "Shop Category",
                            selectedText = currentShop.label,
                            options = ShopCategory.entries,
                            optionLabel = { it.label },
                            onSelect = { draftIngredients[idx] = ing.copy(shopCategory = it.name) },
                            modifier = Modifier.weight(1.6f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = requestClose,
                    modifier = Modifier
                        .weight(0.35f)
                        .height(48.dp)
                ) {
                    Text("Cancel", color = tokens.textMuted, fontWeight = FontWeight.SemiBold)
                }
                GoldPrimaryButton(
                    text = primaryButtonLabel,
                    enabled = name.isNotBlank(),
                    onClick = {
                        val recId = editing?.id ?: "rec_cust_${UUID.randomUUID().toString().take(8)}"
                        val rec = RecipeMasterEntity(
                            id = recId,
                            workspaceId = SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(),
                            updatedBy = SeedData.OWNER_BUSINESS_ID,
                            syncStatus = SyncStatus.PENDING.name,
                            isDeleted = false,
                            name = name.trim(),
                            category = category.name,
                            regionTag = region.name,
                            dietTag = diet.name,
                            baseGuestCount = baseGuestsText.toIntOrNull()?.coerceAtLeast(1) ?: 100,
                            isDefaultSeeded = editing?.isDefaultSeeded ?: false,
                            isCustom = editing?.isCustom ?: true
                        )
                        val cleanIngs = draftIngredients.filter { it.ingredientName.isNotBlank() && it.quantityForBase > 0.0 }
                        onSave(rec, cleanIngs)
                    },
                    modifier = Modifier.weight(0.65f)
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
