package it.morsi.app.domain.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Deterministic nutrition math and metric formatting utilities.
 * No AI estimation or external heuristics are used anywhere here.
 */
object NutritionCalculator {

    private const val KCAL_PER_GRAM_PROTEIN = 4.0
    private const val KCAL_PER_GRAM_CARBS = 4.0
    private const val KCAL_PER_GRAM_FAT = 9.0

    private val italianSymbols = DecimalFormatSymbols(Locale.ITALIAN)

    fun calculateForQuantity(
        caloriesPer100: Double,
        proteinPer100: Double,
        carbsPer100: Double,
        fatPer100: Double,
        quantity: Double,
        unit: MeasurementUnit
    ): NutritionValues {
        if (quantity <= 0.0) return NutritionValues.ZERO
        val normalizedQuantity = quantity * unit.factorToBase
        val factor = normalizedQuantity / 100.0
        return NutritionValues(
            calories = (caloriesPer100.coerceAtLeast(0.0)) * factor,
            proteinGrams = (proteinPer100.coerceAtLeast(0.0)) * factor,
            carbsGrams = (carbsPer100.coerceAtLeast(0.0)) * factor,
            fatGrams = (fatPer100.coerceAtLeast(0.0)) * factor
        )
    }

    fun calculateForFood(
        food: Food,
        quantity: Double,
        unit: MeasurementUnit = food.measurementUnit
    ): NutritionValues {
        if (unit == MeasurementUnit.PIECE) {
            val grams = food.gramsPerPiece ?: return NutritionValues.ZERO
            return calculateForQuantity(
                caloriesPer100 = food.caloriesPer100,
                proteinPer100 = food.proteinPer100,
                carbsPer100 = food.carbohydratesPer100,
                fatPer100 = food.fatPer100,
                quantity = quantity * grams,
                unit = MeasurementUnit.G
            )
        }
        return calculateForQuantity(
            caloriesPer100 = food.caloriesPer100,
            proteinPer100 = food.proteinPer100,
            carbsPer100 = food.carbohydratesPer100,
            fatPer100 = food.fatPer100,
            quantity = quantity,
            unit = unit
        )
    }

    /**
     * Factual energy share derived solely from recorded grams of macronutrients
     * (4 kcal/g protein, 4 kcal/g carbs, 9 kcal/g fat). Not a goal or target.
     */
    fun macroEnergyShare(values: NutritionValues): MacroEnergyShare {
        val proteinEnergy = values.proteinGrams.coerceAtLeast(0.0) * KCAL_PER_GRAM_PROTEIN
        val carbsEnergy = values.carbsGrams.coerceAtLeast(0.0) * KCAL_PER_GRAM_CARBS
        val fatEnergy = values.fatGrams.coerceAtLeast(0.0) * KCAL_PER_GRAM_FAT
        val total = proteinEnergy + carbsEnergy + fatEnergy
        if (total <= 0.0) {
            return MacroEnergyShare(0f, 0f, 0f)
        }
        return MacroEnergyShare(
            proteinFraction = (proteinEnergy / total).toFloat(),
            carbsFraction = (carbsEnergy / total).toFloat(),
            fatFraction = (fatEnergy / total).toFloat()
        )
    }

    /**
     * Parses decimal input accepting both Italian comma (12,5) and dot (12.5).
     * Returns null for blank, non-numeric, NaN, or infinite values.
     */
    fun parseDecimal(raw: String): Double? {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return if (parsed.isFinite()) parsed else null
    }

    fun parsePositiveQuantity(raw: String): Double? {
        val parsed = parseDecimal(raw) ?: return null
        return if (parsed > 0.0) parsed else null
    }

    fun parseNonNegativeDecimal(raw: String): Double? {
        val parsed = parseDecimal(raw) ?: return null
        return if (parsed >= 0.0) parsed else null
    }

    fun formatCalories(value: Double): String {
        val formatter = DecimalFormat("#,##0", italianSymbols)
        return formatter.format(value.roundToInt())
    }

    fun formatGrams(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            DecimalFormat("#,##0", italianSymbols).format(rounded.roundToInt())
        } else {
            DecimalFormat("#,##0.#", italianSymbols).format(rounded)
        }
    }

    fun formatQuantity(value: Double, unit: MeasurementUnit): String {
        val formatted = formatGrams(value)
        return "$formatted ${unit.symbol}"
    }

    fun formatEditableNumber(value: Double): String {
        val rounded = (value * 100.0).roundToInt() / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.roundToInt().toString()
        } else {
            DecimalFormat("0.##", italianSymbols).format(rounded)
        }
    }

    fun compatibleUnits(
        unit: MeasurementUnit,
        system: MeasurementSystem = MeasurementSystem.METRIC
    ): List<MeasurementUnit> = MeasurementUnit.entries.filter {
        it.baseDimension == unit.baseDimension && it.system == system && it != MeasurementUnit.PIECE
    }

    fun baseUnits(): List<MeasurementUnit> = listOf(MeasurementUnit.G, MeasurementUnit.ML)
}
