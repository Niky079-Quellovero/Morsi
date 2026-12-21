package it.morsi.app.data.repository

import it.morsi.app.domain.model.AppSettings
import it.morsi.app.domain.model.AccentPalette
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.FoodPortion
import it.morsi.app.domain.model.FrequentFood
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealTemplate
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.ThemeMode
import it.morsi.app.domain.model.Recipe
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Repository interfaces decouple UI/ViewModels from Room so future Morsi 0.3
 * remote data sources (FastAPI / PostgreSQL, Open Food Facts, CREA, USDA)
 * can plug in behind the same contracts.
 */
interface FoodRepository {
    fun observeFoods(query: String = "", onlyFavorites: Boolean = false): Flow<List<Food>>
    fun observeFoodCount(): Flow<Int>
    fun observeSampleFoodCount(): Flow<Int>
    suspend fun getFoodById(id: String): Food?
    suspend fun saveFood(food: Food): Food
    fun observeFoodPortions(): Flow<List<FoodPortion>>
    suspend fun saveFoodPortion(portion: FoodPortion)
    suspend fun deleteFoodPortion(id: String)
    suspend fun setFavorite(id: String, isFavorite: Boolean)
    suspend fun deleteFood(id: String)
    suspend fun loadSampleCatalog()
    suspend fun removeSampleCatalog()
}

interface DiaryRepository {
    fun observeEntriesForDate(date: LocalDate): Flow<List<MealEntry>>
    fun observeAllEntries(): Flow<List<MealEntry>>
    fun observeRecordedDaysCount(): Flow<Int>
    fun observeFrequentFoods(limit: Int = 6): Flow<List<FrequentFood>>
    suspend fun saveEntry(entry: MealEntry)
    suspend fun saveEntries(entries: List<MealEntry>)
    suspend fun deleteEntry(id: String)
    suspend fun addFoodToMeal(
        food: Food,
        mealType: MealType,
        date: LocalDate,
        quantity: Double,
        unit: MeasurementUnit
    ): MealEntry
    suspend fun addRecipeToMeal(
        recipe: Recipe,
        mealType: MealType,
        date: LocalDate,
        portionGrams: Double
    ): MealEntry
}

interface RecipeRepository {
    fun observeRecipes(): Flow<List<Recipe>>
    fun observeRecipeCount(): Flow<Int>
    suspend fun saveRecipe(
        existingId: String?,
        name: String,
        description: String?,
        ingredients: List<IngredientInput>
    ): Recipe
    suspend fun deleteRecipe(id: String)
}

interface MealTemplateRepository {
    fun observeTemplates(): Flow<List<MealTemplate>>
    suspend fun saveTemplate(
        existingId: String?,
        name: String,
        ingredients: List<IngredientInput>
    ): MealTemplate
    suspend fun saveFoodShortcut(food: Food, quantity: Double, unit: MeasurementUnit): MealTemplate
    suspend fun saveRecipeShortcut(recipe: Recipe): MealTemplate
    suspend fun applyTemplateToMeal(
        template: MealTemplate,
        mealType: MealType,
        date: LocalDate
    )
    suspend fun deleteTemplate(id: String)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setDefaultSolidUnit(unit: MeasurementUnit)
    suspend fun setDefaultLiquidUnit(unit: MeasurementUnit)
    suspend fun setMeasurementSystem(system: MeasurementSystem)
    suspend fun setAccentPalette(palette: AccentPalette)
    suspend fun setThemeMode(mode: ThemeMode)
}

data class IngredientInput(
    val foodId: String,
    val quantity: Double,
    val unit: MeasurementUnit
)
