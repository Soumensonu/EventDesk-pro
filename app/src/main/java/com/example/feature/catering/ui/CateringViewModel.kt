package com.example.feature.catering.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.catering.CateringRepository
import com.example.core.database.catering.CateringRulesEntity
import com.example.core.database.catering.CateringSeedData
import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.catering.GroceryBatchEntity
import com.example.core.database.catering.GroceryItemEntity
import com.example.core.database.catering.LeftoverSettlementEntity
import com.example.core.database.catering.LiveCounterEntity
import com.example.core.database.catering.OwnPantryStockEntity
import com.example.core.database.catering.PlateCountLogEntity
import com.example.core.database.catering.RecipeIngredientEntity
import com.example.core.database.catering.RecipeMasterEntity
import com.example.core.database.catering.RecipeRegionEntity
import com.example.core.database.catering.SessionDishEntity
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.catering.domain.CateringCalculators
import com.example.feature.catering.domain.PantryMatchSuggestion
import com.example.feature.catering.domain.SettlementAction
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class CateringDataState(
    val sessions: List<CateringSessionEntity> = emptyList(),
    val recipes: List<RecipeMasterEntity> = emptyList(),
    val ingredients: List<RecipeIngredientEntity> = emptyList(),
    val sessionDishes: List<SessionDishEntity> = emptyList(),
    val liveCounters: List<LiveCounterEntity> = emptyList(),
    val groceryBatches: List<GroceryBatchEntity> = emptyList(),
    val groceryItems: List<GroceryItemEntity> = emptyList(),
    val plateLogs: List<PlateCountLogEntity> = emptyList(),
    val leftovers: List<LeftoverSettlementEntity> = emptyList(),
    val pantryStock: List<OwnPantryStockEntity> = emptyList(),
    val rules: CateringRulesEntity = CateringSeedData.defaultRules(),
    val regions: List<RecipeRegionEntity> = emptyList()
) {
    val recipesById: Map<String, RecipeMasterEntity> get() = recipes.associateBy { it.id }
    val ingredientsByRecipeId: Map<String, List<RecipeIngredientEntity>> get() = ingredients.groupBy { it.recipeId }

    fun sessionsForEvent(eventId: String): List<CateringSessionEntity> =
        sessions.filter { it.eventId == eventId }

    fun dishesForSession(sessionId: String): List<SessionDishEntity> =
        sessionDishes.filter { it.sessionId == sessionId }

    fun countersForSession(sessionId: String): List<LiveCounterEntity> =
        liveCounters.filter { it.sessionId == sessionId }

    fun batchesForSession(sessionId: String): List<GroceryBatchEntity> =
        groceryBatches.filter { it.sessionId == sessionId }

    fun itemsForBatch(batchId: String): List<GroceryItemEntity> =
        groceryItems.filter { it.batchId == batchId }

    fun allItemsForSession(sessionId: String): List<GroceryItemEntity> =
        groceryItems.filter { it.sessionId == sessionId }

    fun plateLogsForSession(sessionId: String): List<PlateCountLogEntity> =
        plateLogs.filter { it.sessionId == sessionId }

    fun servedPlatesForSession(sessionId: String): Int =
        plateLogsForSession(sessionId).sumOf { it.deltaPlates }.coerceAtLeast(0)

    fun leftoversForSession(sessionId: String): List<LeftoverSettlementEntity> =
        leftovers.filter { it.sessionId == sessionId }

    fun pantrySuggestionsForBatch(batchId: String): List<PantryMatchSuggestion> =
        CateringCalculators.findPantrySuggestions(itemsForBatch(batchId), pantryStock)
}

class CateringViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = CateringRepository(application.applicationContext)

    private val corePart = combine(
        repo.sessions,
        repo.recipes,
        repo.ingredients,
        repo.sessionDishes,
        repo.liveCounters
    ) { sessions, recipes, ings, dishes, counters ->
        CorePart(sessions, recipes, ings, dishes, counters)
    }

    private val opsPart = combine(
        repo.groceryBatches,
        repo.groceryItems,
        repo.plateLogs,
        repo.leftovers,
        repo.pantryStock
    ) { batches, items, plates, leftovers, pantry ->
        OpsPart(batches, items, plates, leftovers, pantry)
    }

    val state: StateFlow<CateringDataState> = combine(
        corePart,
        opsPart,
        repo.rules,
        repo.regions
    ) { c, o, rules, regions ->
        CateringDataState(
            sessions = c.sessions,
            recipes = c.recipes,
            ingredients = c.ingredients,
            sessionDishes = c.sessionDishes,
            liveCounters = c.liveCounters,
            groceryBatches = o.batches,
            groceryItems = o.items,
            plateLogs = o.plates,
            leftovers = o.leftovers,
            pantryStock = o.pantry,
            rules = rules,
            regions = regions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CateringDataState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun saveSession(entity: CateringSessionEntity, actor: String, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repo.saveSession(entity, actor)
            onSaved(entity.id)
        }
    }

    fun createNewSession(
        eventId: String,
        subEventId: String?,
        name: String,
        cateringMode: String,
        serviceStyle: String,
        confirmedGuests: Int,
        bufferType: String,
        bufferValue: Int,
        nonVegPercent: Int,
        vegPercent: Int,
        sitDownBatchCapacity: Int,
        vipSitDownGuests: Int,
        clientPlateRate: Long,
        vendorPlateRate: Long,
        laborContractRate: Long,
        actor: String,
        onCreated: (String) -> Unit
    ) {
        val id = "cat_sess_${UUID.randomUUID().toString().take(8)}"
        val entity = CateringSessionEntity(
            id = id,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = System.currentTimeMillis(),
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            eventId = eventId,
            subEventId = subEventId,
            sessionName = name.trim().ifBlank { "Catering Session" },
            cateringMode = cateringMode,
            serviceStyle = serviceStyle,
            confirmedGuests = confirmedGuests.coerceAtLeast(1),
            bufferType = bufferType,
            bufferValue = bufferValue.coerceAtLeast(0),
            nonVegPercent = nonVegPercent.coerceIn(0, 100),
            vegPercent = vegPercent.coerceIn(0, 100),
            sitDownBatchCapacity = sitDownBatchCapacity.coerceAtLeast(20),
            vipSitDownGuests = vipSitDownGuests.coerceAtLeast(0),
            clientPlateRate = clientPlateRate.coerceAtLeast(0L),
            vendorPlateRate = vendorPlateRate.coerceAtLeast(0L),
            laborContractRate = laborContractRate.coerceAtLeast(0L),
            isBaseGroceryLocked = false,
            currentSitDownBatch = 1,
            staffWagesLogged = 0L,
            staffPresentCount = 0,
            outsourcedMenuSummary = ""
        )
        saveSession(entity, actor, onCreated)
    }

    fun addDishToSession(sessionId: String, recipeId: String, overrideDiet: String?, actor: String) {
        viewModelScope.launch { repo.addDishToSession(sessionId, recipeId, overrideDiet, actor) }
    }

    fun removeDishFromSession(linkId: String, actor: String) {
        viewModelScope.launch { repo.removeDishFromSession(linkId, actor) }
    }

    fun updateDishDietOverride(linkId: String, overrideDiet: String?, actor: String) {
        viewModelScope.launch { repo.updateDishDietOverride(linkId, overrideDiet, actor) }
    }

    fun saveLiveCounter(counter: LiveCounterEntity, totalPrepGuests: Int, actor: String) {
        viewModelScope.launch { repo.saveLiveCounter(counter, totalPrepGuests, actor) }
    }

    fun deleteLiveCounter(id: String, actor: String) {
        viewModelScope.launch { repo.deleteLiveCounter(id, actor) }
    }

    fun generateBaseGrocery(sessionId: String, actor: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val batch = repo.generateBaseGroceryBatch(sessionId, actor)
            if (batch != null) onDone("Generated merged grocery list for ${batch.guestCountCovered} guests")
            else onDone("Base list is locked — unlock or use + Extra Guests")
        }
    }

    fun toggleBaseLock(sessionId: String, lock: Boolean, actor: String) {
        viewModelScope.launch { repo.toggleBaseGroceryLock(sessionId, lock, actor) }
    }

    fun createDeltaBatch(
        sessionId: String,
        extraGuests: Int,
        nonVegPercent: Int,
        vegPercent: Int,
        actor: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val batch = repo.createDeltaExtraGuestsBatch(sessionId, extraGuests, nonVegPercent, vegPercent, actor)
            if (batch != null) onCreated(batch.id)
        }
    }

    fun updateGroceryItem(item: GroceryItemEntity, actor: String) {
        viewModelScope.launch { repo.updateGroceryItem(item, actor) }
    }

    fun applyPantryDeduction(suggestion: PantryMatchSuggestion, actor: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.applyPantryDeduction(suggestion, actor)
            onDone()
        }
    }

    fun appendPlateCount(
        sessionId: String,
        delta: Int,
        batchNumber: Int,
        note: String,
        role: String,
        actorName: String
    ) {
        viewModelScope.launch {
            repo.appendPlateCount(sessionId, delta, batchNumber, note, role, actorName)
        }
    }

    fun advanceSitDownBatch(sessionId: String, nextBatch: Int, actor: String) {
        viewModelScope.launch { repo.advanceSitDownBatch(sessionId, nextBatch, actor) }
    }

    fun updateStaffAndWages(sessionId: String, presentCount: Int, wages: Long, actor: String) {
        viewModelScope.launch { repo.updateStaffAttendanceAndWages(sessionId, presentCount, wages, actor) }
    }

    fun addLeftoverSettlement(
        sessionId: String,
        itemName: String,
        qty: Double,
        unit: String,
        estimatedValue: Long,
        action: SettlementAction,
        notes: String,
        actor: String
    ) {
        viewModelScope.launch {
            repo.addLeftoverSettlement(sessionId, itemName, qty, unit, estimatedValue, action, notes, actor)
        }
    }

    fun saveRules(rules: CateringRulesEntity, actor: String) {
        viewModelScope.launch { repo.saveRules(rules, actor) }
    }

    fun saveRecipe(recipe: RecipeMasterEntity, items: List<RecipeIngredientEntity>, actor: String) {
        viewModelScope.launch { repo.saveRecipeWithIngredients(recipe, items, actor) }
    }

    fun createAndAddCustomRecipe(
        sessionId: String,
        recipe: RecipeMasterEntity,
        items: List<RecipeIngredientEntity>,
        overrideDiet: String? = null,
        actor: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.saveRecipeWithIngredients(recipe, items, actor)
            repo.addDishToSession(sessionId, recipe.id, overrideDiet, actor)
            onDone()
        }
    }

    fun duplicateRecipe(recipeId: String, actor: String) {
        viewModelScope.launch { repo.duplicateRecipe(recipeId, actor) }
    }

    fun deleteCustomRecipe(recipeId: String, actor: String) {
        viewModelScope.launch { repo.deleteCustomRecipe(recipeId, actor) }
    }

    fun resetDefaultRecipes(actor: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.resetDefaultRecipes(actor)
            onDone()
        }
    }

    fun saveRegion(regionName: String, editingId: String?, actor: String, onSaved: (RecipeRegionEntity?) -> Unit = {}) {
        viewModelScope.launch {
            val saved = repo.saveRegion(regionName, editingId, actor)
            onSaved(saved)
        }
    }

    fun deleteRegion(regionId: String, actor: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteRegion(regionId, actor)
            onDone()
        }
    }

    private data class CorePart(
        val sessions: List<CateringSessionEntity>,
        val recipes: List<RecipeMasterEntity>,
        val ingredients: List<RecipeIngredientEntity>,
        val sessionDishes: List<SessionDishEntity>,
        val liveCounters: List<LiveCounterEntity>
    )

    private data class OpsPart(
        val batches: List<GroceryBatchEntity>,
        val items: List<GroceryItemEntity>,
        val plates: List<PlateCountLogEntity>,
        val leftovers: List<LeftoverSettlementEntity>,
        val pantry: List<OwnPantryStockEntity>
    )
}
