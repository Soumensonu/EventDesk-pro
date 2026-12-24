package com.example.feature.catering.domain

import com.example.core.database.catering.CateringRulesEntity
import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.catering.GroceryItemEntity
import com.example.core.database.catering.LeftoverSettlementEntity
import com.example.core.database.catering.LiveCounterEntity
import com.example.core.database.catering.OwnPantryStockEntity
import com.example.core.database.catering.RecipeIngredientEntity
import com.example.core.database.catering.RecipeMasterEntity
import com.example.core.database.catering.SessionDishEntity
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

data class ComputedGroceryLine(
    val ingredientName: String,
    val shopCategory: ShopCategory,
    val quantity: Double,
    val unit: String,
    val prepNote: String
)

object CateringCalculators {

    fun calculateBufferGuests(confirmed: Int, bufferType: BufferType, bufferValue: Int): Int =
        when (bufferType) {
            BufferType.NONE -> 0
            BufferType.PERCENT -> ((confirmed * bufferValue) / 100.0).roundToInt().coerceAtLeast(0)
            BufferType.FIXED -> bufferValue.coerceAtLeast(0)
        }

    fun totalPrepGuests(session: CateringSessionEntity): Int {
        val type = runCatching { BufferType.valueOf(session.bufferType) }.getOrDefault(BufferType.NONE)
        return (session.confirmedGuests + calculateBufferGuests(session.confirmedGuests, type, session.bufferValue))
            .coerceAtLeast(0)
    }

    fun targetGuestsForDish(
        totalPrepGuests: Int,
        dietTag: DietTag,
        nonVegPercent: Int,
        vegPercent: Int
    ): Int = when (dietTag) {
        DietTag.ALL -> totalPrepGuests
        DietTag.NON_VEG_ONLY -> ((totalPrepGuests * nonVegPercent) / 100.0).roundToInt()
        DietTag.VEG_ONLY -> ((totalPrepGuests * vegPercent) / 100.0).roundToInt()
    }

    /**
     * Normalizes g -> kg when >= 1000g and ml -> L when >= 1000ml.
     */
    fun normalizeQuantityAndUnit(qty: Double, unit: String): Pair<Double, String> {
        val cleanUnit = unit.trim()
        return when {
            cleanUnit.equals("g", ignoreCase = true) && qty >= 1000.0 ->
                round2(qty / 1000.0) to "kg"
            cleanUnit.equals("ml", ignoreCase = true) && qty >= 1000.0 ->
                round2(qty / 1000.0) to "L"
            else -> round2(qty) to cleanUnit
        }
    }

    private fun baseUnitFamily(unit: String): String = when {
        unit.equals("g", true) || unit.equals("kg", true) -> "MASS"
        unit.equals("ml", true) || unit.equals("L", true) -> "VOLUME"
        else -> unit.lowercase()
    }

    private fun toBaseUnit(qty: Double, unit: String): Pair<Double, String> = when {
        unit.equals("kg", true) -> qty * 1000.0 to "g"
        unit.equals("L", true) -> qty * 1000.0 to "ml"
        else -> qty to unit
    }

    /**
     * Smart Merging Engine: computes merged grocery lines across all session dishes + fuel/consumables + own live counters.
     */
    fun computeMergedGroceryList(
        targetPrepGuests: Int,
        nonVegPercent: Int,
        vegPercent: Int,
        sessionDishes: List<SessionDishEntity>,
        recipesById: Map<String, RecipeMasterEntity>,
        ingredientsByRecipeId: Map<String, List<RecipeIngredientEntity>>,
        liveCounters: List<LiveCounterEntity>,
        rules: CateringRulesEntity,
        includeConsumables: Boolean = true
    ): List<ComputedGroceryLine> {
        data class Accumulator(
            val displayName: String,
            val shopCategory: ShopCategory,
            var baseQty: Double,
            val baseUnit: String,
            val notes: MutableSet<String>
        )

        val merged = linkedMapOf<String, Accumulator>()

        fun addLine(name: String, cat: ShopCategory, qty: Double, unit: String, note: String) {
            if (qty <= 0.0) return
            val (baseQty, baseUnit) = toBaseUnit(qty, unit)
            val key = "${name.trim().lowercase()}::${baseUnitFamily(unit)}::${cat.name}"
            val existing = merged[key]
            if (existing == null) {
                merged[key] = Accumulator(
                    displayName = name.trim(),
                    shopCategory = cat,
                    baseQty = baseQty,
                    baseUnit = baseUnit,
                    notes = if (note.isNotBlank()) mutableSetOf(note.trim()) else mutableSetOf()
                )
            } else {
                existing.baseQty += baseQty
                if (note.isNotBlank()) existing.notes.add(note.trim())
            }
        }

        // 1. Dish ingredients scaled by Veg/Non-Veg target guests
        sessionDishes.forEach { link ->
            val recipe = recipesById[link.recipeId] ?: return@forEach
            val baseGuests = recipe.baseGuestCount.coerceAtLeast(1)
            val effectiveDiet = runCatching {
                DietTag.valueOf(link.overrideDietTag ?: recipe.dietTag)
            }.getOrDefault(DietTag.ALL)
            val dishGuests = targetGuestsForDish(targetPrepGuests, effectiveDiet, nonVegPercent, vegPercent)
            val factor = (dishGuests.toDouble() / baseGuests.toDouble()) * link.customMultiplier.coerceAtLeast(0.1)

            val ingredients = ingredientsByRecipeId[recipe.id].orEmpty()
            ingredients.forEach { ing ->
                val cat = runCatching { ShopCategory.valueOf(ing.shopCategory) }
                    .getOrDefault(ShopCategory.GROCERY_SPICES)
                addLine(
                    name = ing.ingredientName,
                    cat = cat,
                    qty = ing.quantityForBase * factor,
                    unit = ing.unit,
                    note = ing.prepNote
                )
            }
        }

        // 2. Own Live Counter consumables
        liveCounters
            .filter { it.counterMode == CounterMode.OWN_COUNTER.name }
            .forEach { counter ->
                val estUnits = ceil(targetPrepGuests * (counter.attachmentPercent / 100.0)).toInt()
                val lower = counter.counterName.lowercase()
                when {
                    lower.contains("coffee") || lower.contains("tea") -> {
                        addLine("Paper Cups (150ml)", ShopCategory.FUEL_CONSUMABLES, estUnits * 1.1, "pcs", "For ${counter.counterName}")
                        addLine("Full Cream Milk", ShopCategory.DAIRY_SWEETS, estUnits * 0.12, "L", "For ${counter.counterName}")
                        addLine("Sugar Sachets / Loose", ShopCategory.GROCERY_SPICES, estUnits * 0.015, "kg", "For ${counter.counterName}")
                    }
                    lower.contains("mocktail") -> {
                        addLine("Mocktail Cups / Glasses", ShopCategory.FUEL_CONSUMABLES, estUnits * 1.15, "pcs", "For ${counter.counterName}")
                        addLine("Crushed Ice Blocks", ShopCategory.FUEL_CONSUMABLES, max(1.0, ceil(estUnits / 80.0)), "pcs", "For chillers")
                    }
                    lower.contains("pani puri") || lower.contains("chaat") -> {
                        addLine("Chaat Leaf Plates", ShopCategory.FUEL_CONSUMABLES, estUnits * 1.1, "pcs", "For ${counter.counterName}")
                        addLine("Mineral Water (Tasting)", ShopCategory.FUEL_CONSUMABLES, max(1.0, ceil(estUnits / 120.0)), "jar", "20L Jar")
                    }
                    else -> {
                        addLine("${counter.counterName} Disposable Plates", ShopCategory.FUEL_CONSUMABLES, estUnits * 1.05, "pcs", "Own live counter")
                    }
                }
            }

        // 3. Auto-suggested Fuel & Consumables using editable CateringRulesEntity
        if (includeConsumables && targetPrepGuests > 0) {
            val cylinders = max(1, ceil(targetPrepGuests / rules.gasCylinder19KgPerGuests.coerceAtLeast(1).toDouble()).toInt())
            val waterJars = max(1, ceil(targetPrepGuests / rules.waterJar20LPerGuests.coerceAtLeast(1).toDouble()).toInt())
            val hotDishes = sessionDishes.count {
                val cat = recipesById[it.recipeId]?.category
                cat == RecipeCategory.MAIN_COURSE.name || cat == RecipeCategory.DAL_CURRY.name || cat == RecipeCategory.RICE_BREAD.name
            }.coerceAtLeast(2)
            val fuelGels = hotDishes * 2 * rules.chafingDishFuelGelPer2Hrs.coerceAtLeast(1)

            addLine("Commercial Gas Cylinder (19kg)", ShopCategory.FUEL_CONSUMABLES, cylinders.toDouble(), "pcs", "1 per ${rules.gasCylinder19KgPerGuests} guests")
            addLine("Drinking Water Jar (20L)", ShopCategory.FUEL_CONSUMABLES, waterJars.toDouble(), "jar", "1 per ${rules.waterJar20LPerGuests} guests")
            addLine("Tandoor Coal / Charcoal", ShopCategory.FUEL_CONSUMABLES, rules.coalKgPerTandoorSession.toDouble(), "kg", "Standard session rule")
            addLine("Chafing Dish Fuel Gel Cans", ShopCategory.FUEL_CONSUMABLES, fuelGels.toDouble(), "tin", "For $hotDishes hot dishes")
            addLine("Tissue Paper Packs", ShopCategory.FUEL_CONSUMABLES, max(2.0, ceil(targetPrepGuests / 50.0)), "pkt", "100 pulls/pkt")
            addLine("Disposable Glasses (200ml)", ShopCategory.FUEL_CONSUMABLES, ceil(targetPrepGuests * 1.4), "pcs", "Includes welcome drinks")
            addLine("Aluminium Foil Rolls", ShopCategory.FUEL_CONSUMABLES, max(2.0, ceil(targetPrepGuests / 150.0)), "pcs", "72m packing roll")
            addLine("Dishwashing Liquid / Soap", ShopCategory.FUEL_CONSUMABLES, max(1.0, ceil(targetPrepGuests / 250.0)), "L", "Kitchen hygiene")
        }

        return merged.values
            .map { acc ->
                val (normQty, normUnit) = normalizeQuantityAndUnit(acc.baseQty, acc.baseUnit)
                ComputedGroceryLine(
                    ingredientName = acc.displayName,
                    shopCategory = acc.shopCategory,
                    quantity = normQty,
                    unit = normUnit,
                    prepNote = acc.notes.joinToString("; ")
                )
            }
            .sortedWith(compareBy({ it.shopCategory.order }, { it.ingredientName }))
    }

    /**
     * Cross-checks generated grocery items against Own Pantry stock to suggest deductions.
     */
    fun findPantrySuggestions(
        groceryItems: List<GroceryItemEntity>,
        pantryStock: List<OwnPantryStockEntity>
    ): List<PantryMatchSuggestion> {
        val stockByKey = pantryStock
            .filter { it.availableQty > 0.0 }
            .associateBy { it.itemName.trim().lowercase() }

        return groceryItems.mapNotNull { item ->
            val stock = stockByKey[item.ingredientName.trim().lowercase()] ?: return@mapNotNull null
            val currentNeed = ((item.manualAdjustedQty ?: item.autoCalculatedQty) - item.pantryDeductedQty)
            if (currentNeed <= 0.0) return@mapNotNull null
            if (baseUnitFamily(item.unit) != baseUnitFamily(stock.unit)) return@mapNotNull null

            val (needBase, _) = toBaseUnit(currentNeed, item.unit)
            val (stockBase, _) = toBaseUnit(stock.availableQty, stock.unit)
            val deductBase = minOf(needBase, stockBase)
            val (deductDisplay, _) = normalizeQuantityAndUnit(deductBase, if (baseUnitFamily(item.unit) == "MASS") "g" else if (baseUnitFamily(item.unit) == "VOLUME") "ml" else item.unit)
            val deductibleInItemUnit = if (item.unit.equals("kg", true) && baseUnitFamily(item.unit) == "MASS") {
                round2(deductBase / 1000.0)
            } else if (item.unit.equals("L", true) && baseUnitFamily(item.unit) == "VOLUME") {
                round2(deductBase / 1000.0)
            } else {
                round2(deductDisplay)
            }

            if (deductibleInItemUnit <= 0.0) null
            else PantryMatchSuggestion(
                groceryItemId = item.id,
                pantryId = stock.id,
                itemName = item.ingredientName,
                neededQty = round2(currentNeed),
                availableQty = stock.availableQty,
                unit = item.unit,
                deductibleQty = deductibleInItemUnit
            )
        }
    }

    /**
     * Buffet vs Sit-Down vs Hybrid auto estimator using editable CateringRulesEntity.
     */
    fun estimateStaffAndCrockery(
        session: CateringSessionEntity,
        hotDishCount: Int,
        rules: CateringRulesEntity
    ): StaffCrockeryEstimate {
        val totalGuests = totalPrepGuests(session)
        val style = runCatching { ServiceStyle.valueOf(session.serviceStyle) }.getOrDefault(ServiceStyle.BUFFET)

        val sitDownGuests = when (style) {
            ServiceStyle.BUFFET -> 0
            ServiceStyle.SIT_DOWN -> totalGuests
            ServiceStyle.HYBRID -> session.vipSitDownGuests.coerceIn(0, totalGuests)
        }
        val buffetGuests = (totalGuests - sitDownGuests).coerceAtLeast(0)
        val batchCap = session.sitDownBatchCapacity.coerceAtLeast(20)
        val totalBatches = if (sitDownGuests > 0) ceil(sitDownGuests.toDouble() / batchCap).toInt() else 0

        val buffetServing = if (buffetGuests > 0) ceil(buffetGuests.toDouble() / rules.buffetStaffPerGuests.coerceAtLeast(1)).toInt() else 0
        val sitDownServing = if (sitDownGuests > 0) ceil(batchCap.toDouble() / rules.sitDownStaffPerBatchGuests.coerceAtLeast(1)).toInt() else 0
        val sitDownCleaners = if (sitDownGuests > 0) rules.sitDownCleanersPerBatch.coerceAtLeast(1) else 0
        val headCook = max(1, ceil(totalGuests / 300.0).toInt())
        val helpers = max(2, ceil(totalGuests / 75.0).toInt())

        val boneChinaPlates = if (buffetGuests > 0) ceil(buffetGuests * rules.buffetPlateBufferMultiplier).toInt() else 0
        val sitDownPlates = if (sitDownGuests > 0) ceil(sitDownGuests * 1.10).toInt() else 0
        val glasses = ceil(totalGuests * 1.35).toInt()
        val effectiveHotDishes = hotDishCount.coerceAtLeast(if (buffetGuests > 0) 4 else 2)
        val chafingDishes = if (buffetGuests > 0) effectiveHotDishes else 0
        val fuelGels = chafingDishes * 2 * rules.chafingDishFuelGelPer2Hrs.coerceAtLeast(1)
        val buffetTables = if (buffetGuests > 0) max(2, ceil(buffetGuests / 90.0).toInt() + 1) else 0
        val sitDownTables = if (sitDownGuests > 0) ceil(batchCap / 8.0).toInt() else 0
        val chairs = if (sitDownGuests > 0) batchCap else ceil(buffetGuests * 0.45).toInt()
        val servingBuckets = if (sitDownGuests > 0) max(4, sitDownTables * 2) else 0
        val waterJars = max(1, ceil(totalGuests / rules.waterJar20LPerGuests.coerceAtLeast(1).toDouble()).toInt())
        val gasCylinders = max(1, ceil(totalGuests / rules.gasCylinder19KgPerGuests.coerceAtLeast(1).toDouble()).toInt())

        return StaffCrockeryEstimate(
            buffetGuests = buffetGuests,
            sitDownGuests = sitDownGuests,
            totalBatches = totalBatches,
            headCook = headCook,
            helpers = helpers,
            servingStaff = buffetServing + sitDownServing,
            cleaners = sitDownCleaners,
            totalStaff = headCook + helpers + buffetServing + sitDownServing + sitDownCleaners,
            boneChinaPlates = boneChinaPlates,
            sitDownPlates = sitDownPlates,
            glasses = glasses,
            chafingDishes = chafingDishes,
            fuelGels = fuelGels,
            buffetTables = buffetTables,
            sitDownTables = sitDownTables,
            chairs = chairs,
            servingBuckets = servingBuckets,
            waterJars20L = waterJars,
            gasCylinders19Kg = gasCylinders
        )
    }

    /**
     * Real-Time Per-Plate Cost & Profit Radar (Owner-Only).
     */
    fun calculateProfitRadar(
        session: CateringSessionEntity,
        servedPlatesTotal: Int,
        groceryItems: List<GroceryItemEntity>,
        leftovers: List<LeftoverSettlementEntity>,
        counters: List<LiveCounterEntity>
    ): ProfitRadarSummary {
        val mode = runCatching { CateringMode.valueOf(session.cateringMode) }.getOrDefault(CateringMode.FULL_CATERING)
        val effectivePlates = max(1, if (servedPlatesTotal > 0) servedPlatesTotal else session.confirmedGuests)

        val rawGroceryCost = groceryItems
            .filter { it.shopCategory != ShopCategory.FUEL_CONSUMABLES.name }
            .sumOf { it.actualPurchasedCost }
        val fuelCost = groceryItems
            .filter { it.shopCategory == ShopCategory.FUEL_CONSUMABLES.name }
            .sumOf { it.actualPurchasedCost }

        val vendorReturns = leftovers
            .filter { it.settlementAction == SettlementAction.RETURNED_TO_VENDOR.name }
            .sumOf { it.estimatedValue }
        val movedToPantry = leftovers
            .filter { it.settlementAction == SettlementAction.MOVED_TO_OWN_PANTRY.name }
            .sumOf { it.estimatedValue }

        val outsourcedCountersCost = counters
            .filter { it.counterMode == CounterMode.VENDOR_OUTSOURCED.name }
            .sumOf { counter ->
                if (counter.vendorPricingType == VendorPricingType.FIXED_CONTRACT.name) {
                    counter.rate
                } else {
                    counter.rate * counter.estimatedUnits.toLong()
                }
            }

        val netTotalCost = when (mode) {
            CateringMode.OUTSOURCED_VENDOR ->
                (session.vendorPlateRate * effectivePlates.toLong()) + outsourcedCountersCost
            CateringMode.LABOR_CONTRACT ->
                session.staffWagesLogged + fuelCost + outsourcedCountersCost
            CateringMode.FULL_CATERING ->
                (rawGroceryCost - vendorReturns - movedToPantry + fuelCost + session.staffWagesLogged + outsourcedCountersCost)
                    .coerceAtLeast(0L)
        }

        val netPlateCost = netTotalCost / effectivePlates.toLong()
        val effectiveClientRate = if (mode == CateringMode.LABOR_CONTRACT) session.laborContractRate else session.clientPlateRate
        val netProfitPerPlate = effectiveClientRate - netPlateCost
        val totalMargin = (effectiveClientRate * effectivePlates.toLong()) - netTotalCost

        return ProfitRadarSummary(
            effectivePlates = effectivePlates,
            totalActualGroceryCost = rawGroceryCost,
            fuelConsumablesCost = fuelCost,
            staffWages = session.staffWagesLogged,
            outsourcedCountersCost = outsourcedCountersCost,
            vendorReturnsDeduction = vendorReturns,
            movedToPantryDeduction = movedToPantry,
            netTotalCost = netTotalCost,
            netPlateCost = netPlateCost,
            clientPlateRate = effectiveClientRate,
            netProfitPerPlate = netProfitPerPlate,
            totalMargin = totalMargin,
            vendorPlateRate = session.vendorPlateRate
        )
    }

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
