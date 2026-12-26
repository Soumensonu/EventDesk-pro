package com.example.core.database.catering

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CateringSessionDao {
    @Query("SELECT * FROM catering_sessions WHERE eventId = :eventId AND isDeleted = 0 ORDER BY updatedAt ASC")
    fun observeForEvent(eventId: String): Flow<List<CateringSessionEntity>>

    @Query("SELECT * FROM catering_sessions WHERE isDeleted = 0")
    fun observeAll(): Flow<List<CateringSessionEntity>>

    @Query("SELECT COUNT(*) FROM catering_sessions")
    suspend fun countAll(): Int

    @Query("SELECT * FROM catering_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CateringSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CateringSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CateringSessionEntity>)
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipe_master WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeRecipes(): Flow<List<RecipeMasterEntity>>

    @Query("SELECT * FROM recipe_ingredients WHERE isDeleted = 0 ORDER BY shopCategory ASC, ingredientName ASC")
    fun observeAllIngredients(): Flow<List<RecipeIngredientEntity>>

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :recipeId AND isDeleted = 0")
    suspend fun getIngredientsForRecipe(recipeId: String): List<RecipeIngredientEntity>

    @Query("SELECT * FROM recipe_master WHERE id = :id LIMIT 1")
    suspend fun getRecipeById(id: String): RecipeMasterEntity?

    @Query("SELECT COUNT(*) FROM recipe_master")
    suspend fun countRecipes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(entity: RecipeMasterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipes(entities: List<RecipeMasterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredient(entity: RecipeIngredientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredients(entities: List<RecipeIngredientEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: String)

    @Query("UPDATE recipe_master SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :recipeId")
    suspend fun softDeleteRecipe(recipeId: String, now: Long)

    @Query("DELETE FROM recipe_master WHERE isDefaultSeeded = 1")
    suspend fun clearDefaultRecipes()

    @Query("DELETE FROM recipe_ingredients WHERE recipeId IN (SELECT id FROM recipe_master WHERE isDefaultSeeded = 1)")
    suspend fun clearDefaultIngredients()
}

@Dao
interface SessionDishDao {
    @Query("SELECT * FROM session_dishes WHERE sessionId = :sessionId AND isDeleted = 0 ORDER BY updatedAt ASC")
    fun observeForSession(sessionId: String): Flow<List<SessionDishEntity>>

    @Query("SELECT * FROM session_dishes WHERE isDeleted = 0")
    fun observeAll(): Flow<List<SessionDishEntity>>

    @Query("SELECT COUNT(*) FROM session_dishes")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SessionDishEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SessionDishEntity>)

    @Query("UPDATE session_dishes SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("SELECT * FROM session_dishes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SessionDishEntity?
}

@Dao
interface LiveCounterDao {
    @Query("SELECT * FROM live_counters WHERE sessionId = :sessionId AND isDeleted = 0 ORDER BY updatedAt ASC")
    fun observeForSession(sessionId: String): Flow<List<LiveCounterEntity>>

    @Query("SELECT * FROM live_counters WHERE isDeleted = 0")
    fun observeAll(): Flow<List<LiveCounterEntity>>

    @Query("SELECT COUNT(*) FROM live_counters")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LiveCounterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LiveCounterEntity>)

    @Query("UPDATE live_counters SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface GroceryDao {
    @Query("SELECT * FROM grocery_batches WHERE sessionId = :sessionId AND isDeleted = 0 ORDER BY createdAt ASC")
    fun observeBatchesForSession(sessionId: String): Flow<List<GroceryBatchEntity>>

    @Query("SELECT * FROM grocery_batches WHERE isDeleted = 0 ORDER BY createdAt ASC")
    fun observeAllBatches(): Flow<List<GroceryBatchEntity>>

    @Query("SELECT * FROM grocery_items WHERE sessionId = :sessionId AND isDeleted = 0 ORDER BY shopCategory ASC, ingredientName ASC")
    fun observeItemsForSession(sessionId: String): Flow<List<GroceryItemEntity>>

    @Query("SELECT * FROM grocery_items WHERE isDeleted = 0 ORDER BY shopCategory ASC, ingredientName ASC")
    fun observeAllItems(): Flow<List<GroceryItemEntity>>

    @Query("SELECT * FROM grocery_batches WHERE id = :id LIMIT 1")
    suspend fun getBatchById(id: String): GroceryBatchEntity?

    @Query("SELECT * FROM grocery_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): GroceryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBatch(entity: GroceryBatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(entity: GroceryItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(entities: List<GroceryItemEntity>)

    @Query("DELETE FROM grocery_items WHERE batchId = :batchId")
    suspend fun clearItemsForBatch(batchId: String)
}

@Dao
interface PlateCountLogDao {
    @Query("SELECT * FROM plate_count_logs WHERE sessionId = :sessionId AND isDeleted = 0 ORDER BY timestamp DESC")
    fun observeForSession(sessionId: String): Flow<List<PlateCountLogEntity>>

    @Query("SELECT * FROM plate_count_logs WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<PlateCountLogEntity>>

    @Query("SELECT COUNT(*) FROM plate_count_logs")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun appendLog(entity: PlateCountLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun seedAll(entities: List<PlateCountLogEntity>)
}

@Dao
interface LeftoverPantryDao {
    @Query("SELECT * FROM leftover_settlements WHERE sessionId = :sessionId AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeLeftoversForSession(sessionId: String): Flow<List<LeftoverSettlementEntity>>

    @Query("SELECT * FROM leftover_settlements WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAllLeftovers(): Flow<List<LeftoverSettlementEntity>>

    @Query("SELECT * FROM own_pantry_stock WHERE isDeleted = 0 ORDER BY itemName ASC")
    fun observePantry(): Flow<List<OwnPantryStockEntity>>

    @Query("SELECT COUNT(*) FROM own_pantry_stock")
    suspend fun countPantry(): Int

    @Query("SELECT * FROM own_pantry_stock WHERE LOWER(itemName) = LOWER(:name) AND isDeleted = 0 LIMIT 1")
    suspend fun findPantryByName(name: String): OwnPantryStockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeftover(entity: LeftoverSettlementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPantry(entity: OwnPantryStockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllPantry(entities: List<OwnPantryStockEntity>)
}

@Dao
interface CateringRulesDao {
    @Query("SELECT * FROM catering_rules WHERE id = 'default_rules' LIMIT 1")
    fun observeRules(): Flow<CateringRulesEntity?>

    @Query("SELECT * FROM catering_rules WHERE id = 'default_rules' LIMIT 1")
    suspend fun getRules(): CateringRulesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CateringRulesEntity)
}

@Dao
interface RecipeRegionDao {
    @Query("SELECT * FROM recipe_regions WHERE isDeleted = 0 ORDER BY sortOrder ASC, regionName ASC")
    fun observeAll(): Flow<List<RecipeRegionEntity>>

    @Query("SELECT COUNT(*) FROM recipe_regions")
    suspend fun countAll(): Int

    @Query("SELECT * FROM recipe_regions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecipeRegionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecipeRegionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<RecipeRegionEntity>)

    @Query("UPDATE recipe_regions SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}
