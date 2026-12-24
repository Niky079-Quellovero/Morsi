package it.morsi.app.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/**
 * Required Italian meal ordering across Morsi.
 */
enum class MealType(val sortOrder: Int) {
    COLAZIONE(0),
    PRANZO(1),
    CENA(2),
    SPUNTINO_MATTUTINO(3),
    SPUNTINO_POMERIDIANO(4),
    SPUNTINO_DOPOCENA(5);

    companion object {
        val ordered: List<MealType> = entries.sortedBy { it.sortOrder }
    }
}

enum class MeasurementSystem {
    METRIC,
    US_CUSTOMARY
}

enum class AccentPalette {
    SAGE,
    OCEAN,
    AMBER,
    ROSE,
    VIOLET
}

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

/**
 * Display units can be metric or US customary. Nutrition values remain stored
 * per 100 g or 100 ml; factorToBase converts the selected display unit to that base.
 */
enum class MeasurementUnit(
    val symbol: String,
    val baseDimension: UnitDimension,
    val factorToBase: Double,
    val system: MeasurementSystem
) {
    G("g", UnitDimension.MASS, 1.0, MeasurementSystem.METRIC),
    KG("kg", UnitDimension.MASS, 1000.0, MeasurementSystem.METRIC),
    ML("ml", UnitDimension.VOLUME, 1.0, MeasurementSystem.METRIC),
    L("L", UnitDimension.VOLUME, 1000.0, MeasurementSystem.METRIC),
    OZ("oz", UnitDimension.MASS, 28.349523125, MeasurementSystem.US_CUSTOMARY),
    LB("lb", UnitDimension.MASS, 453.59237, MeasurementSystem.US_CUSTOMARY),
    FL_OZ("fl oz", UnitDimension.VOLUME, 29.5735295625, MeasurementSystem.US_CUSTOMARY),
    CUP("cup", UnitDimension.VOLUME, 236.5882365, MeasurementSystem.US_CUSTOMARY),
    TBSP("tbsp", UnitDimension.VOLUME, 14.78676478125, MeasurementSystem.US_CUSTOMARY),
    TSP("tsp", UnitDimension.VOLUME, 4.92892159375, MeasurementSystem.US_CUSTOMARY),
    PIECE("pz", UnitDimension.COUNT, 1.0, MeasurementSystem.METRIC);

    val baseUnit: MeasurementUnit
        get() = when (baseDimension) {
            UnitDimension.MASS -> G
            UnitDimension.VOLUME -> ML
            UnitDimension.COUNT -> G
        }

    fun isCompatibleWith(other: MeasurementUnit): Boolean =
        baseDimension == other.baseDimension
}

enum class UnitDimension {
    MASS,
    VOLUME,
    COUNT
}

/**
 * Catalog provenance prepared for future external integrations
 * (Open Food Facts, Italian CREA, USDA, and self-hosted server catalog).
 */
enum class FoodDataSource {
    USER,
    SAMPLE,
    OPEN_FOOD_FACTS,
    CREA,
    USDA,
    SERVER
}

/**
 * Synchronization metadata prepared for Morsi 0.3 offline-first sync.
 */
enum class SyncStatus {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED,
    PENDING_DELETE
}

@Immutable
data class NutritionValues(
    val calories: Double = 0.0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0
) {
    operator fun plus(other: NutritionValues): NutritionValues = NutritionValues(
        calories = calories + other.calories,
        proteinGrams = proteinGrams + other.proteinGrams,
        carbsGrams = carbsGrams + other.carbsGrams,
        fatGrams = fatGrams + other.fatGrams
    )

    companion object {
        val ZERO = NutritionValues()
    }
}

@Immutable
data class MacroEnergyShare(
    val proteinFraction: Float,
    val carbsFraction: Float,
    val fatFraction: Float
)

@Immutable
data class FoodPortion(
    val id: String,
    val foodId: String,
    val name: String,
    val grams: Double,
    val createdAt: Long = 0L
)

@Immutable
data class Food(
    val id: String,
    val name: String,
    val brand: String? = null,
    val category: String,
    val barcode: String? = null,
    val externalId: String? = null,
    val caloriesPer100: Double,
    val proteinPer100: Double,
    val carbohydratesPer100: Double,
    val fatPer100: Double,
    val measurementUnit: MeasurementUnit,
    val dataSource: FoodDataSource = FoodDataSource.USER,
    val isUserCreated: Boolean = true,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val gramsPerPiece: Double? = null
) {
    val nutritionPer100: NutritionValues
        get() = NutritionValues(
            calories = caloriesPer100,
            proteinGrams = proteinPer100,
            carbsGrams = carbohydratesPer100,
            fatGrams = fatPer100
        )

    val isSample: Boolean
        get() = dataSource == FoodDataSource.SAMPLE
}

@Immutable
data class MealEntry(
    val id: String,
    val foodId: String?,
    val recipeId: String? = null,
    val displayName: String,
    val mealType: MealType,
    val quantity: Double,
    val measurementUnit: MeasurementUnit,
    val date: LocalDate,
    val caloriesPer100: Double,
    val proteinPer100: Double,
    val carbohydratesPer100: Double,
    val fatPer100: Double,
    val baseUnit: MeasurementUnit,
    val isFromSample: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val gramsPerPiece: Double? = null
) {
    val nutrition: NutritionValues
        get() = NutritionValues(
            calories = scaledValue(caloriesPer100),
            proteinGrams = scaledValue(proteinPer100),
            carbsGrams = scaledValue(carbohydratesPer100),
            fatGrams = scaledValue(fatPer100)
        )

    private fun scaledValue(per100: Double): Double {
        val normalizedQty = if (measurementUnit == MeasurementUnit.PIECE) {
            quantity * (gramsPerPiece ?: 0.0)
        } else {
            quantity * measurementUnit.factorToBase
        }
        return (per100 * normalizedQty) / 100.0
    }
}

@Immutable
data class RecipeIngredient(
    val id: String,
    val recipeId: String,
    val foodId: String,
    val foodName: String,
    val quantity: Double,
    val measurementUnit: MeasurementUnit,
    val caloriesPer100: Double,
    val proteinPer100: Double,
    val carbohydratesPer100: Double,
    val fatPer100: Double,
    val foodBaseUnit: MeasurementUnit
) {
    val nutrition: NutritionValues
        get() {
            val normalizedQty = quantity * measurementUnit.factorToBase
            return NutritionValues(
                calories = (caloriesPer100 * normalizedQty) / 100.0,
                proteinGrams = (proteinPer100 * normalizedQty) / 100.0,
                carbsGrams = (carbohydratesPer100 * normalizedQty) / 100.0,
                fatGrams = (fatPer100 * normalizedQty) / 100.0
            )
        }

    val quantityInBaseUnit: Double
        get() = quantity * measurementUnit.factorToBase
}

@Immutable
data class Recipe(
    val id: String,
    val name: String,
    val description: String? = null,
    val ingredients: List<RecipeIngredient>,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
) {
    val totalNutrition: NutritionValues
        get() = ingredients.fold(NutritionValues.ZERO) { acc, item -> acc + item.nutrition }

    val totalWeightGrams: Double?
        get() {
            if (ingredients.isEmpty()) return null
            val total = ingredients.sumOf { it.quantityInBaseUnit }
            return if (total > 0.0) total else null
        }

    val nutritionPer100g: NutritionValues?
        get() {
            val weight = totalWeightGrams ?: return null
            val total = totalNutrition
            return NutritionValues(
                calories = (total.calories / weight) * 100.0,
                proteinGrams = (total.proteinGrams / weight) * 100.0,
                carbsGrams = (total.carbsGrams / weight) * 100.0,
                fatGrams = (total.fatGrams / weight) * 100.0
            )
        }
}

@Immutable
data class MealTemplateIngredient(
    val id: String,
    val templateId: String,
    val foodId: String,
    val foodName: String,
    val quantity: Double,
    val measurementUnit: MeasurementUnit,
    val caloriesPer100: Double,
    val proteinPer100: Double,
    val carbohydratesPer100: Double,
    val fatPer100: Double,
    val foodBaseUnit: MeasurementUnit
) {
    val nutrition: NutritionValues
        get() {
            val normalizedQty = quantity * measurementUnit.factorToBase
            return NutritionValues(
                calories = (caloriesPer100 * normalizedQty) / 100.0,
                proteinGrams = (proteinPer100 * normalizedQty) / 100.0,
                carbsGrams = (carbohydratesPer100 * normalizedQty) / 100.0,
                fatGrams = (fatPer100 * normalizedQty) / 100.0
            )
        }
}

@Immutable
data class MealTemplate(
    val id: String,
    val name: String,
    val ingredients: List<MealTemplateIngredient>,
    val createdAt: Long,
    val updatedAt: Long,
    val lastUsedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
) {
    val totalNutrition: NutritionValues
        get() = ingredients.fold(NutritionValues.ZERO) { acc, item -> acc + item.nutrition }
}

@Immutable
data class FrequentFood(
    val food: Food,
    val usageCount: Int,
    val lastQuantity: Double,
    val lastUnit: MeasurementUnit,
    val lastUsedAt: Long
)

@Immutable
data class AppSettings(
    val defaultSolidUnit: MeasurementUnit = MeasurementUnit.G,
    val defaultLiquidUnit: MeasurementUnit = MeasurementUnit.ML,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
    val accentPalette: AccentPalette = AccentPalette.SAGE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

@Immutable
data class DraftIngredient(
    val localId: String,
    val food: Food,
    val quantityText: String,
    val unit: MeasurementUnit
)
