package com.example.core.database.catering

import android.content.Context
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.SyncStatus
import com.example.feature.catering.domain.CateringCalculators
import com.example.feature.catering.domain.PantryMatchSuggestion
import com.example.feature.catering.domain.SettlementAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.ceil

class CateringRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val sessionDao = db.cateringSessionDao()
    private val recipeDao = db.recipeDao()
    private val dishDao = db.sessionDishDao()
    private val counterDao = db.liveCounterDao()
    private val groceryDao = db.groceryDao()
    private val plateDao = db.plateCountLogDao()
    private val leftoverDao = db.leftoverPantryDao()
    private val rulesDao = db.cateringRulesDao()
    private val recipeRegionDao = db.recipeRegionDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val sessions: Flow<List<CateringSessionEntity>> = sessionDao.observeAll()
    val recipes: Flow<List<RecipeMasterEntity>> = recipeDao.observeRecipes()
    val ingredients: Flow<List<RecipeIngredientEntity>> = recipeDao.observeAllIngredients()
    val sessionDishes: Flow<List<SessionDishEntity>> = dishDao.observeAll()
    val liveCounters: Flow<List<LiveCounterEntity>> = counterDao.observeAll()
    val groceryBatches: Flow<List<GroceryBatchEntity>> = groceryDao.observeAllBatches()
    val groceryItems: Flow<List<GroceryItemEntity>> = groceryDao.observeAllItems()
    val plateLogs: Flow<List<PlateCountLogEntity>> = plateDao.observeAll()
    val leftovers: Flow<List<LeftoverSettlementEntity>> = leftoverDao.observeAllLeftovers()
    val pantryStock: Flow<List<OwnPantryStockEntity>> = leftoverDao.observePantry()
    val rules: Flow<CateringRulesEntity> = rulesDao.observeRules().map { it ?: CateringSeedData.defaultRules() }
    val regions: Flow<List<RecipeRegionEntity>> = recipeRegionDao.observeAll()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (rulesDao.getRules() == null) {
            rulesDao.upsert(CateringSeedData.defaultRules(now))
        }
        if (recipeRegionDao.countAll() == 0) {
            val defaults = listOf("Bengali", "North Indian", "South Indian", "Odia", "Pan-India")
            recipeRegionDao.upsertAll(
                defaults.mapIndexed { idx, name ->
                    val slug = name.lowercase().replace(" ", "_").replace("-", "_")
                    RecipeRegionEntity(
                        id = "reg_default_$slug",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = now,
                        updatedBy = SeedData.OWNER_BUSINESS_ID,
                        syncStatus = SyncStatus.SYNCED.name,
                        isDeleted = false,
                        regionName = name,
                        isDefault = true,
                        isCustom = false,
                        sortOrder = idx
                    )
                }
            )
        }
        if (recipeDao.countRecipes() == 0) {
            val (r, ing) = CateringSeedData.defaultRecipesAndIngredients(now)
            recipeDao.upsertRecipes(r)
            recipeDao.upsertIngredients(ing)
        }
        if (sessionDao.countAll() == 0) {
            sessionDao.upsertAll(CateringSeedData.sampleSessions(now))
        }
        if (dishDao.countAll() == 0) {
            dishDao.upsertAll(CateringSeedData.sampleSessionDishes(now))
        }
        if (counterDao.countAll() == 0) {
            counterDao.upsertAll(CateringSeedData.sampleLiveCounters(now))
        }
        if (leftoverDao.countPantry() == 0) {
            leftoverDao.upsertAllPantry(CateringSeedData.samplePantryStock(now))
        }
        if (plateDao.countAll() == 0) {
            plateDao.seedAll(CateringSeedData.samplePlateLogs(now))
        }
        // Generate initial base grocery list for Wedding Reception so users see instant rich data
        val existingBatches = groceryDao.observeBatchesForSession(CateringSeedData.SESSION_WEDDING_RECEPTION).first()
        if (existingBatches.isEmpty()) {
            generateBaseGroceryBatch(CateringSeedData.SESSION_WEDDING_RECEPTION, SeedData.OWNER_BUSINESS_ID)
        }
    }

    suspend fun saveSession(entity: CateringSessionEntity, actor: String) {
        val now = System.currentTimeMillis()
        sessionDao.upsert(entity.copy(updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("CATERING_SESSION", entity.id, "UPSERT", "Saved session ${entity.sessionName}", actor)
    }

    suspend fun addDishToSession(sessionId: String, recipeId: String, overrideDiet: String?, actor: String) {
        val now = System.currentTimeMillis()
        val id = "sd_${UUID.randomUUID().toString().take(8)}"
        dishDao.upsert(
            SessionDishEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                sessionId = sessionId,
                recipeId = recipeId,
                overrideDietTag = overrideDiet,
                customMultiplier = 1.0
            )
        )
        enqueueAndAudit("SESSION_DISH", id, "ADD", "Added dish $recipeId to $sessionId", actor)
    }

    suspend fun removeDishFromSession(linkId: String, actor: String) {
        dishDao.softDelete(linkId, System.currentTimeMillis())
        enqueueAndAudit("SESSION_DISH", linkId, "DELETE", "Removed dish from session", actor)
    }

    suspend fun updateDishDietOverride(linkId: String, overrideDiet: String?, actor: String) {
        val existing = dishDao.getById(linkId) ?: return
        dishDao.upsert(existing.copy(overrideDietTag = overrideDiet, updatedAt = System.currentTimeMillis(), updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
    }

    suspend fun saveLiveCounter(counter: LiveCounterEntity, sessionTotalPrepGuests: Int, actor: String) {
        val now = System.currentTimeMillis()
        val estUnits = ceil(sessionTotalPrepGuests * (counter.attachmentPercent / 100.0)).toInt()
        val updated = counter.copy(
            estimatedUnits = estUnits,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name
        )
        counterDao.upsert(updated)
        enqueueAndAudit("LIVE_COUNTER", updated.id, "UPSERT", "${updated.counterName} (${updated.attachmentPercent}%)", actor)
    }

    suspend fun deleteLiveCounter(id: String, actor: String) {
        counterDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("LIVE_COUNTER", id, "DELETE", "Removed live counter", actor)
    }

    suspend fun generateBaseGroceryBatch(sessionId: String, actor: String): GroceryBatchEntity? {
        val session = sessionDao.getById(sessionId) ?: return null
        if (session.isBaseGroceryLocked) return null

        val now = System.currentTimeMillis()
        val existingBase = groceryDao.observeBatchesForSession(sessionId).first()
            .firstOrNull { it.batchType == "BASE_LIST" }

        val batchId = existingBase?.id ?: "gb_${UUID.randomUUID().toString().take(8)}"
        val prepGuests = CateringCalculators.totalPrepGuests(session)
        val batch = GroceryBatchEntity(
            id = batchId,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            sessionId = sessionId,
            batchType = "BASE_LIST",
            guestCountCovered = prepGuests,
            label = "Base List ($prepGuests)",
            createdAt = existingBase?.createdAt ?: now,
            isLocked = false
        )

        val dishes = dishDao.observeForSession(sessionId).first()
        val recipesById = recipeDao.observeRecipes().first().associateBy { it.id }
        val ingsByRec = recipeDao.observeAllIngredients().first().groupBy { it.recipeId }
        val counters = counterDao.observeForSession(sessionId).first()
        val rulesEntity = rulesDao.getRules() ?: CateringSeedData.defaultRules(now)

        val computed = CateringCalculators.computeMergedGroceryList(
            targetPrepGuests = prepGuests,
            nonVegPercent = session.nonVegPercent,
            vegPercent = session.vegPercent,
            sessionDishes = dishes,
            recipesById = recipesById,
            ingredientsByRecipeId = ingsByRec,
            liveCounters = counters,
            rules = rulesEntity,
            includeConsumables = true
        )

        // Preserve any purchased flags / costs from existing items of same name & category
        val oldItems = groceryDao.observeItemsForSession(sessionId).first()
            .filter { it.batchId == batchId }
            .associateBy { "${it.ingredientName.lowercase()}::${it.shopCategory}" }

        val newItems = computed.map { line ->
            val prev = oldItems["${line.ingredientName.lowercase()}::${line.shopCategory.name}"]
            GroceryItemEntity(
                id = prev?.id ?: "gi_${UUID.randomUUID().toString().take(8)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                batchId = batchId,
                sessionId = sessionId,
                ingredientName = line.ingredientName,
                shopCategory = line.shopCategory.name,
                autoCalculatedQty = line.quantity,
                unit = line.unit,
                manualAdjustedQty = prev?.manualAdjustedQty,
                actualPurchasedCost = prev?.actualPurchasedCost ?: 0L,
                billPhotoUri = prev?.billPhotoUri,
                isPurchased = prev?.isPurchased ?: false,
                prepNote = line.prepNote,
                pantryDeductedQty = prev?.pantryDeductedQty ?: 0.0
            )
        }

        groceryDao.upsertBatch(batch)
        groceryDao.clearItemsForBatch(batchId)
        groceryDao.upsertItems(newItems)
        enqueueAndAudit("GROCERY_BATCH", batchId, "GENERATE_BASE", "Generated ${newItems.size} merged items for $prepGuests guests", actor)
        return batch
    }

    suspend fun toggleBaseGroceryLock(sessionId: String, lock: Boolean, actor: String) {
        val session = sessionDao.getById(sessionId) ?: return
        val now = System.currentTimeMillis()
        sessionDao.upsert(session.copy(isBaseGroceryLocked = lock, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        val base = groceryDao.observeBatchesForSession(sessionId).first().firstOrNull { it.batchType == "BASE_LIST" }
        if (base != null) {
            groceryDao.upsertBatch(base.copy(isLocked = lock, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        }
        enqueueAndAudit("GROCERY_BATCH", sessionId, if (lock) "LOCK" else "UNLOCK", "Base grocery list ${if (lock) "locked" else "unlocked"}", actor)
    }

    suspend fun createDeltaExtraGuestsBatch(
        sessionId: String,
        extraGuests: Int,
        nonVegPercent: Int,
        vegPercent: Int,
        actor: String
    ): GroceryBatchEntity? {
        if (extraGuests <= 0) return null
        val now = System.currentTimeMillis()
        val batchId = "gb_delta_${UUID.randomUUID().toString().take(8)}"
        val batch = GroceryBatchEntity(
            id = batchId,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            sessionId = sessionId,
            batchType = "DELTA_EXTRA_GUESTS",
            guestCountCovered = extraGuests,
            label = "Delta +$extraGuests",
            createdAt = now,
            isLocked = false
        )

        val dishes = dishDao.observeForSession(sessionId).first()
        val recipesById = recipeDao.observeRecipes().first().associateBy { it.id }
        val ingsByRec = recipeDao.observeAllIngredients().first().groupBy { it.recipeId }
        val counters = counterDao.observeForSession(sessionId).first()
        val rulesEntity = rulesDao.getRules() ?: CateringSeedData.defaultRules(now)

        val computed = CateringCalculators.computeMergedGroceryList(
            targetPrepGuests = extraGuests,
            nonVegPercent = nonVegPercent,
            vegPercent = vegPercent,
            sessionDishes = dishes,
            recipesById = recipesById,
            ingredientsByRecipeId = ingsByRec,
            liveCounters = counters,
            rules = rulesEntity,
            includeConsumables = true
        )

        val items = computed.map { line ->
            GroceryItemEntity(
                id = "gi_${UUID.randomUUID().toString().take(8)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                batchId = batchId,
                sessionId = sessionId,
                ingredientName = line.ingredientName,
                shopCategory = line.shopCategory.name,
                autoCalculatedQty = line.quantity,
                unit = line.unit,
                manualAdjustedQty = null,
                actualPurchasedCost = 0L,
                billPhotoUri = null,
                isPurchased = false,
                prepNote = line.prepNote,
                pantryDeductedQty = 0.0
            )
        }

        groceryDao.upsertBatch(batch)
        groceryDao.upsertItems(items)
        enqueueAndAudit("GROCERY_BATCH", batchId, "GENERATE_DELTA", "Created Delta batch for +$extraGuests extra guests", actor)
        return batch
    }

    suspend fun updateGroceryItem(item: GroceryItemEntity, actor: String) {
        val now = System.currentTimeMillis()
        groceryDao.upsertItem(item.copy(updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("GROCERY_ITEM", item.id, "UPDATE", "${item.ingredientName} updated", actor)
    }

    suspend fun applyPantryDeduction(suggestion: PantryMatchSuggestion, actor: String) {
        val now = System.currentTimeMillis()
        val item = groceryDao.getItemById(suggestion.groceryItemId) ?: return
        val stock = leftoverDao.findPantryByName(suggestion.itemName) ?: return

        groceryDao.upsertItem(
            item.copy(
                pantryDeductedQty = item.pantryDeductedQty + suggestion.deductibleQty,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        leftoverDao.upsertPantry(
            stock.copy(
                availableQty = (stock.availableQty - suggestion.deductibleQty).coerceAtLeast(0.0),
                lastUpdated = now,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        enqueueAndAudit("OWN_PANTRY", stock.id, "DEDUCT", "Deducted ${suggestion.deductibleQty} ${suggestion.unit} of ${suggestion.itemName}", actor)
    }

    /**
     * STRICT APPEND-ONLY Plate Count Log — zero overwrite for sync safety.
     */
    suspend fun appendPlateCount(
        sessionId: String,
        deltaPlates: Int,
        batchNumber: Int,
        note: String,
        loggedByRole: String,
        loggedByName: String
    ) {
        val now = System.currentTimeMillis()
        val id = "pl_${UUID.randomUUID().toString().take(10)}"
        plateDao.appendLog(
            PlateCountLogEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = loggedByName,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                sessionId = sessionId,
                deltaPlates = deltaPlates,
                batchNumber = batchNumber,
                note = note,
                loggedByRole = loggedByRole,
                loggedByName = loggedByName,
                timestamp = now
            )
        )
        enqueueAndAudit("PLATE_LOG", id, "APPEND", "Logged ${if (deltaPlates > 0) "+" else ""}$deltaPlates plates", loggedByName)
    }

    suspend fun advanceSitDownBatch(sessionId: String, targetBatch: Int, actor: String) {
        val session = sessionDao.getById(sessionId) ?: return
        sessionDao.upsert(
            session.copy(
                currentSitDownBatch = targetBatch.coerceAtLeast(1),
                updatedAt = System.currentTimeMillis(),
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
    }

    suspend fun updateStaffAttendanceAndWages(sessionId: String, presentCount: Int, wages: Long, actor: String) {
        val session = sessionDao.getById(sessionId) ?: return
        sessionDao.upsert(
            session.copy(
                staffPresentCount = presentCount.coerceAtLeast(0),
                staffWagesLogged = wages.coerceAtLeast(0L),
                updatedAt = System.currentTimeMillis(),
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        enqueueAndAudit("CATERING_STAFF", sessionId, "UPDATE", "Staff: $presentCount present, wages ₹$wages", actor)
    }

    suspend fun addLeftoverSettlement(
        sessionId: String,
        itemName: String,
        qty: Double,
        unit: String,
        estimatedValue: Long,
        action: SettlementAction,
        notes: String,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        val id = "lft_${UUID.randomUUID().toString().take(8)}"
        leftoverDao.upsertLeftover(
            LeftoverSettlementEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                sessionId = sessionId,
                itemName = itemName.trim(),
                quantity = qty.coerceAtLeast(0.1),
                unit = unit.trim(),
                estimatedValue = estimatedValue.coerceAtLeast(0L),
                settlementAction = action.name,
                notes = notes.trim()
            )
        )
        if (action == SettlementAction.MOVED_TO_OWN_PANTRY) {
            val existing = leftoverDao.findPantryByName(itemName.trim())
            if (existing != null) {
                leftoverDao.upsertPantry(
                    existing.copy(
                        availableQty = existing.availableQty + qty,
                        lastUpdated = now,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            } else {
                leftoverDao.upsertPantry(
                    OwnPantryStockEntity(
                        id = "pan_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        itemName = itemName.trim(),
                        availableQty = qty,
                        unit = unit.trim(),
                        lastUpdated = now
                    )
                )
            }
        }
        enqueueAndAudit("LEFTOVER", id, action.name, "$itemName ($qty $unit) -> ${action.label}", actor)
    }

    suspend fun saveRules(rules: CateringRulesEntity, actor: String) {
        val now = System.currentTimeMillis()
        rulesDao.upsert(rules.copy(id = "default_rules", updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("CATERING_RULES", "default_rules", "UPDATE", "Updated editable catering calculation rules", actor)
    }

    suspend fun saveRecipeWithIngredients(
        recipe: RecipeMasterEntity,
        items: List<RecipeIngredientEntity>,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        recipeDao.upsertRecipe(recipe.copy(updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        recipeDao.deleteIngredientsForRecipe(recipe.id)
        recipeDao.upsertIngredients(
            items.map {
                it.copy(
                    recipeId = recipe.id,
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false
                )
            }
        )
        enqueueAndAudit("RECIPE", recipe.id, "UPSERT", "Saved recipe ${recipe.name} (${items.size} items)", actor)
    }

    suspend fun duplicateRecipe(recipeId: String, actor: String) {
        val original = recipeDao.getRecipeById(recipeId) ?: return
        val origIngs = recipeDao.getIngredientsForRecipe(recipeId)
        val newId = "rec_cust_${UUID.randomUUID().toString().take(8)}"
        val copy = original.copy(
            id = newId,
            name = "${original.name} (Copy)",
            isDefaultSeeded = false,
            isCustom = true
        )
        val copyIngs = origIngs.mapIndexed { idx, ing ->
            ing.copy(id = "${newId}_ing_$idx", recipeId = newId)
        }
        saveRecipeWithIngredients(copy, copyIngs, actor)
    }

    suspend fun deleteCustomRecipe(recipeId: String, actor: String) {
        val existing = recipeDao.getRecipeById(recipeId) ?: return
        if (existing.isDefaultSeeded && !existing.isCustom) return
        recipeDao.softDeleteRecipe(recipeId, System.currentTimeMillis())
        enqueueAndAudit("RECIPE", recipeId, "DELETE", "Deleted custom recipe ${existing.name}", actor)
    }

    suspend fun resetDefaultRecipes(actor: String) {
        val now = System.currentTimeMillis()
        recipeDao.clearDefaultIngredients()
        recipeDao.clearDefaultRecipes()
        val (r, ing) = CateringSeedData.defaultRecipesAndIngredients(now)
        recipeDao.upsertRecipes(r)
        recipeDao.upsertIngredients(ing)
        enqueueAndAudit("RECIPE_LIBRARY", "DEFAULT", "RESET", "Reset default Pan-India recipes", actor)
    }

    suspend fun saveRegion(regionName: String, editingId: String?, actor: String): RecipeRegionEntity? {
        val clean = regionName.trim()
        if (clean.isEmpty()) return null
        val now = System.currentTimeMillis()
        val existingList = recipeRegionDao.observeAll().first()
        val existing = editingId?.let { id -> recipeRegionDao.getById(id) }
        val duplicate = existingList.firstOrNull {
            it.regionName.equals(clean, ignoreCase = true) && it.id != editingId
        }
        if (duplicate != null) return duplicate

        val id = existing?.id ?: "reg_cust_${UUID.randomUUID().toString().take(8)}"
        val entity = RecipeRegionEntity(
            id = id,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            regionName = clean,
            isDefault = existing?.isDefault ?: false,
            isCustom = existing?.isCustom ?: true,
            sortOrder = existing?.sortOrder ?: ((existingList.maxOfOrNull { it.sortOrder } ?: 4) + 1)
        )
        recipeRegionDao.upsert(entity)
        enqueueAndAudit("RECIPE_REGION", id, if (existing != null) "UPDATE" else "CREATE", "Saved recipe region $clean", actor)
        return entity
    }

    suspend fun deleteRegion(id: String, actor: String) {
        val existing = recipeRegionDao.getById(id) ?: return
        if (existing.isDefault && !existing.isCustom) return
        recipeRegionDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("RECIPE_REGION", id, "DELETE", "Deleted recipe region ${existing.regionName}", actor)
    }

    private suspend fun enqueueAndAudit(entityType: String, entityId: String, op: String, summary: String, actor: String) {
        val now = System.currentTimeMillis()
        outboxDao.enqueue(
            SyncOutboxEntity(
                id = "out_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                entityType = entityType,
                entityId = entityId,
                operation = op,
                payloadSummary = summary,
                createdAt = now
            )
        )
        auditDao.insert(
            AuditLogEntity(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                action = "$entityType:$op",
                actor = actor,
                details = summary,
                timestamp = now
            )
        )
    }
}
