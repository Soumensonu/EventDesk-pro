package com.example.core.database.catering

import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.catering.domain.BufferType
import com.example.feature.catering.domain.CateringMode
import com.example.feature.catering.domain.CounterMode
import com.example.feature.catering.domain.DietTag
import com.example.feature.catering.domain.RecipeCategory
import com.example.feature.catering.domain.RegionTag
import com.example.feature.catering.domain.ServiceStyle
import com.example.feature.catering.domain.ShopCategory
import com.example.feature.catering.domain.VendorPricingType

object CateringSeedData {
    private val WS = SeedData.OWNER_WORKSPACE_ID
    private val BIZ = SeedData.OWNER_BUSINESS_ID

    const val SESSION_WEDDING_RECEPTION = "cat_sess_wed_rec"
    const val SESSION_WEDDING_MEHENDI = "cat_sess_wed_meh"
    const val SESSION_BIRTHDAY_DINNER = "cat_sess_bday_din"

    fun defaultRules(now: Long = System.currentTimeMillis()): CateringRulesEntity =
        CateringRulesEntity(
            id = "default_rules",
            workspaceId = WS,
            ownerBusinessId = BIZ,
            updatedAt = now,
            updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            buffetStaffPerGuests = 25,
            sitDownStaffPerBatchGuests = 12,
            sitDownCleanersPerBatch = 4,
            buffetPlateBufferMultiplier = 1.3,
            gasCylinder19KgPerGuests = 250,
            waterJar20LPerGuests = 50,
            coalKgPerTandoorSession = 15,
            chafingDishFuelGelPer2Hrs = 1
        )

    fun defaultRecipesAndIngredients(now: Long = System.currentTimeMillis()): Pair<List<RecipeMasterEntity>, List<RecipeIngredientEntity>> {
        val recipes = mutableListOf<RecipeMasterEntity>()
        val ingredients = mutableListOf<RecipeIngredientEntity>()

        fun addRecipe(
            id: String,
            name: String,
            cat: RecipeCategory,
            region: RegionTag,
            diet: DietTag,
            base: Int = 100,
            items: List<QuadIng>
        ) {
            recipes.add(
                RecipeMasterEntity(
                    id = id,
                    workspaceId = WS,
                    ownerBusinessId = BIZ,
                    updatedAt = now,
                    updatedBy = BIZ,
                    syncStatus = SyncStatus.SYNCED.name,
                    isDeleted = false,
                    name = name,
                    category = cat.name,
                    regionTag = region.name,
                    dietTag = diet.name,
                    baseGuestCount = base,
                    isDefaultSeeded = true,
                    isCustom = false
                )
            )
            items.forEachIndexed { i, q ->
                ingredients.add(
                    RecipeIngredientEntity(
                        id = "${id}_ing_$i",
                        workspaceId = WS,
                        ownerBusinessId = BIZ,
                        updatedAt = now,
                        updatedBy = BIZ,
                        syncStatus = SyncStatus.SYNCED.name,
                        isDeleted = false,
                        recipeId = id,
                        ingredientName = q.name,
                        quantityForBase = q.qty,
                        unit = q.unit,
                        shopCategory = q.shop.name,
                        prepNote = q.note
                    )
                )
            }
        }

        addRecipe(
            "rec_fish_fry", "Kolkata Bhetki Fish Fry", RecipeCategory.STARTER, RegionTag.BENGALI, DietTag.NON_VEG_ONLY, 100,
            listOf(
                QuadIng("Bhetki Fillet", 8.5, "kg", ShopCategory.MEAT_FISH_EGGS, "12-14 pcs per kg"),
                QuadIng("Bread Crumbs", 3.0, "kg", ShopCategory.GROCERY_SPICES, "Coarse golden"),
                QuadIng("Refined Sunflower Oil", 4.5, "L", ShopCategory.GROCERY_SPICES, "Deep frying"),
                QuadIng("Coriander & Mint Leaves", 1.2, "kg", ShopCategory.FRESH_VEG_FRUITS, "Fresh paste"),
                QuadIng("Lemon", 40.0, "pcs", ShopCategory.FRESH_VEG_FRUITS, "Marinade & garnish")
            )
        )

        addRecipe(
            "rec_basanti_pulao", "Basanti Pulao", RecipeCategory.RICE_BREAD, RegionTag.BENGALI, DietTag.ALL, 100,
            listOf(
                QuadIng("Gobindobhog Basmati Rice", 9.0, "kg", ShopCategory.GROCERY_SPICES, "Aged premium"),
                QuadIng("Pure Cow Ghee", 1.8, "kg", ShopCategory.DAIRY_SWEETS, ""),
                QuadIng("Cashew Nuts", 0.8, "kg", ShopCategory.GROCERY_SPICES, "Broken whole"),
                QuadIng("Golden Raisins", 0.6, "kg", ShopCategory.GROCERY_SPICES, ""),
                QuadIng("Saffron / Yellow Color", 2.0, "pkt", ShopCategory.GROCERY_SPICES, "")
            )
        )

        addRecipe(
            "rec_mutton_kosha", "Royal Mutton Kosha", RecipeCategory.MAIN_COURSE, RegionTag.BENGALI, DietTag.NON_VEG_ONLY, 100,
            listOf(
                QuadIng("Fresh Goat Mutton", 14.0, "kg", ShopCategory.MEAT_FISH_EGGS, "16-18 pcs per kg curry cut"),
                QuadIng("Mustard Oil", 2.8, "L", ShopCategory.GROCERY_SPICES, "Kachi ghani"),
                QuadIng("Red Onion", 7.0, "kg", ShopCategory.FRESH_VEG_FRUITS, "Fine sliced"),
                QuadIng("Ginger Garlic Paste", 1.5, "kg", ShopCategory.FRESH_VEG_FRUITS, ""),
                QuadIng("Sour Curd (Dahi)", 2.5, "kg", ShopCategory.DAIRY_SWEETS, "Thick")
            )
        )

        addRecipe(
            "rec_paneer_pasanda", "Paneer Pasanda", RecipeCategory.MAIN_COURSE, RegionTag.NORTH_INDIAN, DietTag.VEG_ONLY, 100,
            listOf(
                QuadIng("Malai Paneer", 10.0, "kg", ShopCategory.DAIRY_SWEETS, "Fresh soft slabs"),
                QuadIng("Tomato", 6.0, "kg", ShopCategory.FRESH_VEG_FRUITS, "Ripe red for gravy"),
                QuadIng("Cashew Nuts", 1.2, "kg", ShopCategory.GROCERY_SPICES, "Paste"),
                QuadIng("Fresh Cream", 2.0, "L", ShopCategory.DAIRY_SWEETS, ""),
                QuadIng("Pure Cow Ghee", 1.0, "kg", ShopCategory.DAIRY_SWEETS, "")
            )
        )

        addRecipe(
            "rec_hyd_biryani", "Hyderabadi Chicken Biryani", RecipeCategory.RICE_BREAD, RegionTag.SOUTH_INDIAN, DietTag.NON_VEG_ONLY, 100,
            listOf(
                QuadIng("Chicken (Biryani Cut)", 13.0, "kg", ShopCategory.MEAT_FISH_EGGS, "8-10 pcs per kg"),
                QuadIng("Long Grain Basmati Rice", 10.0, "kg", ShopCategory.GROCERY_SPICES, "Double chabi"),
                QuadIng("Red Onion", 6.0, "kg", ShopCategory.FRESH_VEG_FRUITS, "For birista"),
                QuadIng("Sour Curd (Dahi)", 3.0, "kg", ShopCategory.DAIRY_SWEETS, ""),
                QuadIng("Refined Sunflower Oil", 2.5, "L", ShopCategory.GROCERY_SPICES, "")
            )
        )

        addRecipe(
            "rec_dal_makhani", "Dal Makhani", RecipeCategory.DAL_CURRY, RegionTag.NORTH_INDIAN, DietTag.ALL, 100,
            listOf(
                QuadIng("Whole Black Urad Dal", 4.5, "kg", ShopCategory.GROCERY_SPICES, "Soaked overnight"),
                QuadIng("White Butter", 2.0, "kg", ShopCategory.DAIRY_SWEETS, "Unsalted"),
                QuadIng("Tomato", 5.0, "kg", ShopCategory.FRESH_VEG_FRUITS, "Puree"),
                QuadIng("Fresh Cream", 1.5, "L", ShopCategory.DAIRY_SWEETS, "")
            )
        )

        addRecipe(
            "rec_kerala_avial", "Kerala Avial & Sambar", RecipeCategory.DAL_CURRY, RegionTag.SOUTH_INDIAN, DietTag.VEG_ONLY, 100,
            listOf(
                QuadIng("Mixed Sambar Vegetables", 11.0, "kg", ShopCategory.FRESH_VEG_FRUITS, "Drumstick, carrot, pumpkin"),
                QuadIng("Fresh Grated Coconut", 4.0, "kg", ShopCategory.FRESH_VEG_FRUITS, ""),
                QuadIng("Toor Dal", 3.5, "kg", ShopCategory.GROCERY_SPICES, ""),
                QuadIng("Coconut Oil", 1.2, "L", ShopCategory.GROCERY_SPICES, "Cold pressed")
            )
        )

        addRecipe(
            "rec_odia_dalma", "Odia Temple Dalma", RecipeCategory.DAL_CURRY, RegionTag.ODIA, DietTag.ALL, 100,
            listOf(
                QuadIng("Toor Dal", 4.0, "kg", ShopCategory.GROCERY_SPICES, ""),
                QuadIng("Raw Papaya & Sweet Potato", 7.5, "kg", ShopCategory.FRESH_VEG_FRUITS, "Cubed"),
                QuadIng("Pure Cow Ghee", 0.8, "kg", ShopCategory.DAIRY_SWEETS, "Tempering"),
                QuadIng("Panch Phutan Spice", 250.0, "g", ShopCategory.GROCERY_SPICES, "")
            )
        )

        addRecipe(
            "rec_gulab_jamun", "Warm Gulab Jamun", RecipeCategory.DESSERT, RegionTag.PAN_INDIA, DietTag.ALL, 100,
            listOf(
                QuadIng("Gulab Jamun Mix / Khoya", 4.5, "kg", ShopCategory.DAIRY_SWEETS, "2 pcs per guest"),
                QuadIng("Refined Sugar", 6.0, "kg", ShopCategory.GROCERY_SPICES, "Syrup"),
                QuadIng("Refined Sunflower Oil", 2.0, "L", ShopCategory.GROCERY_SPICES, "Frying")
            )
        )

        addRecipe(
            "rec_rosogolla", "Sponge Rosogolla", RecipeCategory.DESSERT, RegionTag.BENGALI, DietTag.ALL, 100,
            listOf(
                QuadIng("Fresh Rosogolla (Chhena)", 220.0, "pcs", ShopCategory.DAIRY_SWEETS, "2 pcs/guest + 10%"),
                QuadIng("Cardamom Pods", 80.0, "g", ShopCategory.GROCERY_SPICES, "")
            )
        )

        return recipes to ingredients
    }

    private data class QuadIng(
        val name: String,
        val qty: Double,
        val unit: String,
        val shop: ShopCategory,
        val note: String
    )

    fun sampleSessions(now: Long = System.currentTimeMillis()): List<CateringSessionEntity> = listOf(
        CateringSessionEntity(
            id = SESSION_WEDDING_RECEPTION,
            workspaceId = WS,
            ownerBusinessId = BIZ,
            updatedAt = now - 60000L,
            updatedBy = BIZ,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            subEventId = "sub_w4",
            sessionName = "Grand Reception Dinner",
            cateringMode = CateringMode.FULL_CATERING.name,
            serviceStyle = ServiceStyle.HYBRID.name,
            confirmedGuests = 500,
            bufferType = BufferType.PERCENT.name,
            bufferValue = 10,
            nonVegPercent = 80,
            vegPercent = 20,
            sitDownBatchCapacity = 100,
            vipSitDownGuests = 150,
            clientPlateRate = 950L,
            vendorPlateRate = 0L,
            laborContractRate = 0L,
            isBaseGroceryLocked = false,
            currentSitDownBatch = 1,
            staffWagesLogged = 48000L,
            staffPresentCount = 34,
            outsourcedMenuSummary = ""
        ),
        CateringSessionEntity(
            id = SESSION_WEDDING_MEHENDI,
            workspaceId = WS,
            ownerBusinessId = BIZ,
            updatedAt = now - 120000L,
            updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            subEventId = "sub_w1",
            sessionName = "Mehendi Brunch",
            cateringMode = CateringMode.LABOR_CONTRACT.name,
            serviceStyle = ServiceStyle.BUFFET.name,
            confirmedGuests = 220,
            bufferType = BufferType.FIXED.name,
            bufferValue = 20,
            nonVegPercent = 0,
            vegPercent = 100,
            sitDownBatchCapacity = 80,
            vipSitDownGuests = 0,
            clientPlateRate = 0L,
            vendorPlateRate = 0L,
            laborContractRate = 240L,
            isBaseGroceryLocked = false,
            currentSitDownBatch = 1,
            staffWagesLogged = 22000L,
            staffPresentCount = 14,
            outsourcedMenuSummary = ""
        ),
        CateringSessionEntity(
            id = SESSION_BIRTHDAY_DINNER,
            workspaceId = WS,
            ownerBusinessId = BIZ,
            updatedAt = now - 300000L,
            updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            eventId = SeedData.EVENT_BIRTHDAY_ID,
            subEventId = "sub_b1",
            sessionName = "Birthday Banquet",
            cateringMode = CateringMode.OUTSOURCED_VENDOR.name,
            serviceStyle = ServiceStyle.BUFFET.name,
            confirmedGuests = 140,
            bufferType = BufferType.NONE.name,
            bufferValue = 0,
            nonVegPercent = 70,
            vegPercent = 30,
            sitDownBatchCapacity = 60,
            vipSitDownGuests = 0,
            clientPlateRate = 780L,
            vendorPlateRate = 560L,
            laborContractRate = 0L,
            isBaseGroceryLocked = false,
            currentSitDownBatch = 1,
            staffWagesLogged = 0L,
            staffPresentCount = 8,
            outsourcedMenuSummary = "Welcome Mocktail, 2 Starters, Veg & Chicken Main, Biryani, Live Pasta, Dessert"
        )
    )

    fun sampleSessionDishes(now: Long = System.currentTimeMillis()): List<SessionDishEntity> = listOf(
        SessionDishEntity("sd_1", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "rec_fish_fry", null, 1.0),
        SessionDishEntity("sd_2", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "rec_basanti_pulao", null, 1.0),
        SessionDishEntity("sd_3", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "rec_mutton_kosha", null, 1.0),
        SessionDishEntity("sd_4", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "rec_paneer_pasanda", null, 1.0),
        SessionDishEntity("sd_5", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "rec_dal_makhani", null, 1.0),
        SessionDishEntity("sd_6", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "rec_rosogolla", null, 1.0),
        SessionDishEntity("sd_7", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_MEHENDI, "rec_odia_dalma", "ALL", 1.0),
        SessionDishEntity("sd_8", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_MEHENDI, "rec_paneer_pasanda", "ALL", 1.0),
        SessionDishEntity("sd_9", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_MEHENDI, "rec_gulab_jamun", "ALL", 1.0)
    )

    fun sampleLiveCounters(now: Long = System.currentTimeMillis()): List<LiveCounterEntity> = listOf(
        LiveCounterEntity("lc_1", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "Pani Puri & Chaat", CounterMode.OWN_COUNTER.name, 70, VendorPricingType.FIXED_CONTRACT.name, 0L, 385, "Mint & tamarind chilled water"),
        LiveCounterEntity("lc_2", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "Artisan Coffee / Tea", CounterMode.OWN_COUNTER.name, 60, VendorPricingType.FIXED_CONTRACT.name, 0L, 330, "Espresso + Darjeeling tea"),
        LiveCounterEntity("lc_3", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "Mocktail Bar", CounterMode.VENDOR_OUTSOURCED.name, 50, VendorPricingType.FIXED_CONTRACT.name, 28000L, 275, "Bartender crew included"),
        LiveCounterEntity("lc_4", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, "Banarasi Paan", CounterMode.VENDOR_OUTSOURCED.name, 40, VendorPricingType.PER_UNIT.name, 25L, 220, "Fire & sweet meetha paan")
    )

    fun samplePantryStock(now: Long = System.currentTimeMillis()): List<OwnPantryStockEntity> = listOf(
        OwnPantryStockEntity("pan_1", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, "Gobindobhog Basmati Rice", 18.0, "kg", now),
        OwnPantryStockEntity("pan_2", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, "Mustard Oil", 10.0, "L", now),
        OwnPantryStockEntity("pan_3", WS, BIZ, now, BIZ, SyncStatus.SYNCED.name, false, "Refined Sunflower Oil", 12.0, "L", now)
    )

    fun samplePlateLogs(now: Long = System.currentTimeMillis()): List<PlateCountLogEntity> = listOf(
        PlateCountLogEntity("pl_1", WS, BIZ, now - 3600000L, "EDP-4829-STF01", SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, 100, 1, "VIP Sit-down Batch 1", "KITCHEN_SUPERVISOR", "Ramesh Halwai", now - 3600000L),
        PlateCountLogEntity("pl_2", WS, BIZ, now - 1800000L, "EDP-4829-STF01", SyncStatus.SYNCED.name, false, SESSION_WEDDING_RECEPTION, 120, 2, "Buffet rush start", "KITCHEN_SUPERVISOR", "Ramesh Halwai", now - 1800000L),
        PlateCountLogEntity("pl_3", WS, BIZ, now - 900000L, "EDP-4829-STF01", SyncStatus.PENDING.name, false, SESSION_WEDDING_RECEPTION, 50, 2, "Peak dinner plates", "KITCHEN_SUPERVISOR", "Ramesh Halwai", now - 900000L),
        PlateCountLogEntity("pl_4", WS, BIZ, now - 7200000L, BIZ, SyncStatus.SYNCED.name, false, SESSION_BIRTHDAY_DINNER, 148, 1, "Final signed host slip", "OWNER", "Owner", now - 7200000L)
    )
}
