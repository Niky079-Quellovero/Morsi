package it.morsi.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import it.morsi.app.data.local.FoodDao
import it.morsi.app.data.local.FoodPortionDao
import it.morsi.app.data.local.FoodPortionEntity
import it.morsi.app.data.local.MealEntryDao
import it.morsi.app.data.local.MealTemplateDao
import it.morsi.app.data.local.MealTemplateEntity
import it.morsi.app.data.local.MealTemplateIngredientEntity
import it.morsi.app.data.local.RecipeDao
import it.morsi.app.data.local.RecipeEntity
import it.morsi.app.data.local.RecipeIngredientEntity
import it.morsi.app.data.local.SampleCatalogData
import it.morsi.app.domain.model.AppSettings
import it.morsi.app.domain.model.AccentPalette
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.FoodPortion
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.FrequentFood
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealTemplate
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.ThemeMode
import it.morsi.app.domain.model.UnitDimension
import it.morsi.app.domain.model.Recipe
import it.morsi.app.domain.model.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

class RoomFoodRepository(
    private val foodDao: FoodDao,
    private val foodPortionDao: FoodPortionDao
) : FoodRepository {

    override fun observeFoodPortions(): Flow<List<FoodPortion>> =
        foodPortionDao.observeAllPortions().map { portions ->
            portions.map { FoodPortion(it.id, it.foodId, it.name, it.grams, it.createdAt) }
        }

    override suspend fun saveFoodPortion(portion: FoodPortion) = withContext(Dispatchers.IO) {
        val name = portion.name.trim()
        require(name.isNotEmpty()) { "Il nome della porzione è obbligatorio" }
        require(portion.grams.isFinite() && portion.grams in 0.1..100000.0) { "Peso della porzione non valido" }
        foodPortionDao.upsertPortion(FoodPortionEntity(
            id = portion.id.ifBlank { UUID.randomUUID().toString() },
            foodId = portion.foodId,
            name = name,
            grams = portion.grams,
            createdAt = if (portion.createdAt > 0L) portion.createdAt else System.currentTimeMillis()
        ))
    }

    override suspend fun deleteFoodPortion(id: String) = withContext(Dispatchers.IO) {
        foodPortionDao.deletePortion(id)
    }


    override fun observeFoods(query: String, onlyFavorites: Boolean): Flow<List<Food>> =
        foodDao.observeFilteredFoods(query = query.trim(), onlyFavorites = onlyFavorites)
            .map { list -> list.map { it.toDomain() } }

    override fun observeFoodCount(): Flow<Int> = foodDao.observeFoodCount()

    override fun observeSampleFoodCount(): Flow<Int> =
        foodDao.observeCountBySource(FoodDataSource.SAMPLE)

    override suspend fun getFoodById(id: String): Food? = withContext(Dispatchers.IO) {
        foodDao.getFoodById(id)?.toDomain()
    }

    override suspend fun saveFood(food: Food): Food = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = food.copy(
            id = food.id.ifBlank { UUID.randomUUID().toString() },
            createdAt = if (food.createdAt > 0L) food.createdAt else now,
            updatedAt = now,
            syncStatus = if (food.dataSource == FoodDataSource.USDA ||
                food.dataSource == FoodDataSource.OPEN_FOOD_FACTS ||
                food.dataSource == FoodDataSource.CREA ||
                food.dataSource == FoodDataSource.SERVER
            ) SyncStatus.SYNCED else SyncStatus.LOCAL_ONLY
        )
        foodDao.upsertFood(updated.toEntity())
        updated
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        foodDao.setFavorite(
            id = id,
            isFavorite = isFavorite,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.LOCAL_ONLY
        )
    }

    override suspend fun deleteFood(id: String) = withContext(Dispatchers.IO) {
        foodDao.softDeleteFood(
            id = id,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_DELETE
        )
    }

    override suspend fun loadSampleCatalog() = withContext(Dispatchers.IO) {
        val samples = SampleCatalogData.sampleFoods(System.currentTimeMillis())
        samples.forEach { sample ->
            foodDao.upsertFood(sample)
        }
    }

    override suspend fun removeSampleCatalog() = withContext(Dispatchers.IO) {
        foodDao.softDeleteBySource(
            source = FoodDataSource.SAMPLE,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_DELETE
        )
    }
}

class RoomDiaryRepository(
    private val mealEntryDao: MealEntryDao,
    private val foodDao: FoodDao
) : DiaryRepository {

    override fun observeEntriesForDate(date: LocalDate): Flow<List<MealEntry>> =
        mealEntryDao.observeEntriesForDate(date.toString())
            .map { entities -> entities.map { it.toDomain() } }

    override fun observeRecordedDaysCount(): Flow<Int> =
        mealEntryDao.observeRecordedDaysCount()

    override fun observeAllEntries(): Flow<List<MealEntry>> =
        mealEntryDao.observeAllEntries().map { entries -> entries.map { it.toDomain() } }

    override fun observeFrequentFoods(limit: Int): Flow<List<FrequentFood>> =
        combine(
            mealEntryDao.observeFrequentFoods(limit),
            foodDao.observeAllFoods()
        ) { frequentTuples, allFoods ->
            val foodMap = allFoods.associateBy { it.id }
            frequentTuples.mapNotNull { tuple ->
                val entity = foodMap[tuple.foodId] ?: return@mapNotNull null
                FrequentFood(
                    food = entity.toDomain(),
                    usageCount = tuple.usageCount,
                    lastQuantity = tuple.lastQuantity,
                    lastUnit = tuple.lastUnit,
                    lastUsedAt = tuple.lastUsedAt
                )
            }
        }

    override suspend fun saveEntry(entry: MealEntry) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = entry.copy(
            id = entry.id.ifBlank { UUID.randomUUID().toString() },
            createdAt = if (entry.createdAt > 0L) entry.createdAt else now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        )
        mealEntryDao.upsertEntry(updated.toEntity())
    }

    override suspend fun saveEntries(entries: List<MealEntry>) = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        val entities = entries.mapIndexed { index, entry ->
            entry.copy(
                id = entry.id.ifBlank { UUID.randomUUID().toString() },
                createdAt = if (entry.createdAt > 0L) entry.createdAt else now + index,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            ).toEntity()
        }
        mealEntryDao.upsertEntries(entities)
    }

    override suspend fun deleteEntry(id: String) = withContext(Dispatchers.IO) {
        mealEntryDao.softDeleteEntry(
            id = id,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_DELETE
        )
    }

    override suspend fun addFoodToMeal(
        food: Food,
        mealType: MealType,
        date: LocalDate,
        quantity: Double,
        unit: MeasurementUnit
    ): MealEntry = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entry = MealEntry(
            id = UUID.randomUUID().toString(),
            foodId = food.id,
            recipeId = null,
            displayName = food.name,
            mealType = mealType,
            quantity = quantity,
            measurementUnit = unit,
            date = date,
            caloriesPer100 = food.caloriesPer100,
            proteinPer100 = food.proteinPer100,
            carbohydratesPer100 = food.carbohydratesPer100,
            fatPer100 = food.fatPer100,
            baseUnit = food.measurementUnit,
            isFromSample = food.isSample,
            gramsPerPiece = food.gramsPerPiece,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        )
        mealEntryDao.upsertEntry(entry.toEntity())
        entry
    }

    override suspend fun addRecipeToMeal(
        recipe: Recipe,
        mealType: MealType,
        date: LocalDate,
        portionGrams: Double
    ): MealEntry = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val totalWeight = recipe.totalWeightGrams ?: 100.0
        val total = recipe.totalNutrition
        val per100Calories = (total.calories / totalWeight) * 100.0
        val per100Protein = (total.proteinGrams / totalWeight) * 100.0
        val per100Carbs = (total.carbsGrams / totalWeight) * 100.0
        val per100Fat = (total.fatGrams / totalWeight) * 100.0

        val entry = MealEntry(
            id = UUID.randomUUID().toString(),
            foodId = null,
            recipeId = recipe.id,
            displayName = recipe.name,
            mealType = mealType,
            quantity = portionGrams,
            measurementUnit = MeasurementUnit.G,
            date = date,
            caloriesPer100 = per100Calories,
            proteinPer100 = per100Protein,
            carbohydratesPer100 = per100Carbs,
            fatPer100 = per100Fat,
            baseUnit = MeasurementUnit.G,
            isFromSample = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        )
        mealEntryDao.upsertEntry(entry.toEntity())
        entry
    }
}

class RoomRecipeRepository(
    private val recipeDao: RecipeDao,
    private val foodDao: FoodDao
) : RecipeRepository {

    override fun observeRecipes(): Flow<List<Recipe>> =
        recipeDao.observeRecipesWithIngredients()
            .map { relations -> relations.map { it.toDomain() } }

    override fun observeRecipeCount(): Flow<Int> = recipeDao.observeRecipeCount()

    override suspend fun saveRecipe(
        existingId: String?,
        name: String,
        description: String?,
        ingredients: List<IngredientInput>
    ): Recipe = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val recipeId = existingId ?: UUID.randomUUID().toString()
        val recipeEntity = RecipeEntity(
            id = recipeId,
            name = name.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY,
            isDeleted = false
        )
        val ingredientEntities = ingredients.map { input ->
            RecipeIngredientEntity(
                id = UUID.randomUUID().toString(),
                recipeId = recipeId,
                foodId = input.foodId,
                quantity = input.quantity,
                measurementUnit = input.unit
            )
        }
        recipeDao.saveRecipeWithIngredients(recipeEntity, ingredientEntities)
        val foodsById = foodDao.getFoodsByIds(ingredients.map { it.foodId }).associateBy { it.id }
        Recipe(
            id = recipeId,
            name = recipeEntity.name,
            description = recipeEntity.description,
            ingredients = ingredientEntities.mapNotNull { ing ->
                val food = foodsById[ing.foodId] ?: return@mapNotNull null
                it.morsi.app.domain.model.RecipeIngredient(
                    id = ing.id,
                    recipeId = ing.recipeId,
                    foodId = ing.foodId,
                    foodName = food.name,
                    quantity = ing.quantity,
                    measurementUnit = ing.measurementUnit,
                    caloriesPer100 = food.caloriesPer100,
                    proteinPer100 = food.proteinPer100,
                    carbohydratesPer100 = food.carbohydratesPer100,
                    fatPer100 = food.fatPer100,
                    foodBaseUnit = food.measurementUnit
                )
            },
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        )
    }

    override suspend fun deleteRecipe(id: String) = withContext(Dispatchers.IO) {
        recipeDao.softDeleteRecipe(
            id = id,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_DELETE
        )
    }
}

class RoomMealTemplateRepository(
    private val templateDao: MealTemplateDao,
    private val mealEntryDao: MealEntryDao,
    private val foodDao: FoodDao
) : MealTemplateRepository {

    override fun observeTemplates(): Flow<List<MealTemplate>> =
        templateDao.observeTemplatesWithIngredients()
            .map { relations -> relations.map { it.toDomain() } }

    override suspend fun saveTemplate(
        existingId: String?,
        name: String,
        ingredients: List<IngredientInput>
    ): MealTemplate = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val templateId = existingId ?: UUID.randomUUID().toString()
        val templateEntity = MealTemplateEntity(
            id = templateId,
            name = name.trim(),
            createdAt = now,
            updatedAt = now,
            lastUsedAt = null,
            syncStatus = SyncStatus.LOCAL_ONLY,
            isDeleted = false
        )
        val ingredientEntities = ingredients.map { input ->
            MealTemplateIngredientEntity(
                id = UUID.randomUUID().toString(),
                templateId = templateId,
                foodId = input.foodId,
                quantity = input.quantity,
                measurementUnit = input.unit
            )
        }
        templateDao.saveTemplateWithIngredients(templateEntity, ingredientEntities)
        val foodsById = foodDao.getFoodsByIds(ingredients.map { it.foodId }).associateBy { it.id }
        MealTemplate(
            id = templateId,
            name = templateEntity.name,
            ingredients = ingredientEntities.mapNotNull { ing ->
                val food = foodsById[ing.foodId] ?: return@mapNotNull null
                it.morsi.app.domain.model.MealTemplateIngredient(
                    id = ing.id,
                    templateId = ing.templateId,
                    foodId = ing.foodId,
                    foodName = food.name,
                    quantity = ing.quantity,
                    measurementUnit = ing.measurementUnit,
                    caloriesPer100 = food.caloriesPer100,
                    proteinPer100 = food.proteinPer100,
                    carbohydratesPer100 = food.carbohydratesPer100,
                    fatPer100 = food.fatPer100,
                    foodBaseUnit = food.measurementUnit
                )
            },
            createdAt = now,
            updatedAt = now,
            lastUsedAt = null,
            syncStatus = SyncStatus.LOCAL_ONLY
        )
    }

    override suspend fun saveFoodShortcut(
        food: Food,
        quantity: Double,
        unit: MeasurementUnit
    ): MealTemplate = saveTemplate(
        existingId = null,
        name = food.name,
        ingredients = listOf(IngredientInput(foodId = food.id, quantity = quantity, unit = unit))
    )

    override suspend fun saveRecipeShortcut(recipe: Recipe): MealTemplate = saveTemplate(
        existingId = null,
        name = recipe.name,
        ingredients = recipe.ingredients.map {
            IngredientInput(
                foodId = it.foodId,
                quantity = it.quantity,
                unit = it.measurementUnit
            )
        }
    )

    override suspend fun applyTemplateToMeal(
        template: MealTemplate,
        mealType: MealType,
        date: LocalDate
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entries = template.ingredients.mapIndexed { index, ing ->
            MealEntry(
                id = UUID.randomUUID().toString(),
                foodId = ing.foodId,
                recipeId = null,
                displayName = ing.foodName,
                mealType = mealType,
                quantity = ing.quantity,
                measurementUnit = ing.measurementUnit,
                date = date,
                caloriesPer100 = ing.caloriesPer100,
                proteinPer100 = ing.proteinPer100,
                carbohydratesPer100 = ing.carbohydratesPer100,
                fatPer100 = ing.fatPer100,
                baseUnit = ing.foodBaseUnit,
                isFromSample = false,
                createdAt = now + index,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            ).toEntity()
        }
        if (entries.isNotEmpty()) {
            mealEntryDao.upsertEntries(entries)
            templateDao.markTemplateUsed(
                id = template.id,
                usedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        }
    }

    override suspend fun deleteTemplate(id: String) = withContext(Dispatchers.IO) {
        templateDao.softDeleteTemplate(
            id = id,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_DELETE
        )
    }
}

class SharedPrefsSettingsRepository(context: Context) : SettingsRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    override val settings: Flow<AppSettings> = _settings.asStateFlow()

    override suspend fun setDefaultSolidUnit(unit: MeasurementUnit) {
        prefs.edit().putString(KEY_SOLID_UNIT, unit.name).apply()
        _settings.value = readSettings()
    }

    override suspend fun setDefaultLiquidUnit(unit: MeasurementUnit) {
        prefs.edit().putString(KEY_LIQUID_UNIT, unit.name).apply()
        _settings.value = readSettings()
    }

    override suspend fun setMeasurementSystem(system: MeasurementSystem) {
        val solid = if (system == MeasurementSystem.METRIC) MeasurementUnit.G else MeasurementUnit.OZ
        val liquid = if (system == MeasurementSystem.METRIC) MeasurementUnit.ML else MeasurementUnit.CUP
        prefs.edit()
            .putString(KEY_MEASUREMENT_SYSTEM, system.name)
            .putString(KEY_SOLID_UNIT, solid.name)
            .putString(KEY_LIQUID_UNIT, liquid.name)
            .apply()
        _settings.value = readSettings()
    }

    override suspend fun setAccentPalette(palette: AccentPalette) {
        prefs.edit().putString(KEY_ACCENT_PALETTE, palette.name).apply()
        _settings.value = readSettings()
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = readSettings()
    }

    private fun readSettings(): AppSettings {
        val system = prefs.getString(KEY_MEASUREMENT_SYSTEM, MeasurementSystem.METRIC.name)
            ?.let { runCatching { MeasurementSystem.valueOf(it) }.getOrNull() }
            ?: MeasurementSystem.METRIC
        val solidFallback = if (system == MeasurementSystem.METRIC) MeasurementUnit.G else MeasurementUnit.OZ
        val liquidFallback = if (system == MeasurementSystem.METRIC) MeasurementUnit.ML else MeasurementUnit.CUP
        val solid = prefs.getString(KEY_SOLID_UNIT, solidFallback.name)
            ?.let { runCatching { MeasurementUnit.valueOf(it) }.getOrNull() }
            ?.takeIf { it.baseDimension == UnitDimension.MASS && it.system == system }
            ?: solidFallback
        val liquid = prefs.getString(KEY_LIQUID_UNIT, liquidFallback.name)
            ?.let { runCatching { MeasurementUnit.valueOf(it) }.getOrNull() }
            ?.takeIf { it.baseDimension == UnitDimension.VOLUME && it.system == system }
            ?: liquidFallback
        val palette = prefs.getString(KEY_ACCENT_PALETTE, AccentPalette.SAGE.name)
            ?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() }
            ?: AccentPalette.SAGE
        val themeMode = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        return AppSettings(
            defaultSolidUnit = solid,
            defaultLiquidUnit = liquid,
            measurementSystem = system,
            accentPalette = palette,
            themeMode = themeMode
        )
    }

    companion object {
        private const val PREFS_NAME = "morsi_settings"
        private const val KEY_SOLID_UNIT = "default_solid_unit"
        private const val KEY_LIQUID_UNIT = "default_liquid_unit"
        private const val KEY_MEASUREMENT_SYSTEM = "measurement_system"
        private const val KEY_ACCENT_PALETTE = "accent_palette"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
