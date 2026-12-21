package it.morsi.app

import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.NutritionCalculator
import it.morsi.app.domain.model.SyncStatus
import it.morsi.app.domain.model.NutritionValues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NutritionCalculatorTest {

    @Test
    fun calculatesProportionalGramsCorrectly() {
        val result = NutritionCalculator.calculateForQuantity(
            caloriesPer100 = 200.0,
            proteinPer100 = 10.0,
            carbsPer100 = 25.0,
            fatPer100 = 6.0,
            quantity = 150.0,
            unit = MeasurementUnit.G
        )
        assertEquals(300.0, result.calories, 0.001)
        assertEquals(15.0, result.proteinGrams, 0.001)
        assertEquals(37.5, result.carbsGrams, 0.001)
        assertEquals(9.0, result.fatGrams, 0.001)
    }

    @Test
    fun convertsKilogramsAndLitersToBaseUnits() {
        val solid = NutritionCalculator.calculateForQuantity(
            caloriesPer100 = 100.0,
            proteinPer100 = 5.0,
            carbsPer100 = 10.0,
            fatPer100 = 2.0,
            quantity = 0.25,
            unit = MeasurementUnit.KG
        )
        assertEquals(250.0, solid.calories, 0.001)
        assertEquals(12.5, solid.proteinGrams, 0.001)

        val liquid = NutritionCalculator.calculateForQuantity(
            caloriesPer100 = 40.0,
            proteinPer100 = 3.0,
            carbsPer100 = 5.0,
            fatPer100 = 1.0,
            quantity = 1.5,
            unit = MeasurementUnit.L
        )
        assertEquals(600.0, liquid.calories, 0.001)
        assertEquals(45.0, liquid.proteinGrams, 0.001)
    }

    @Test
    fun calculatesPiecePortionsUsingExplicitGramsPerPiece() {
        val food = Food(
            id = "test-biscuit",
            name = "Biscotto",
            category = "Confezionati",
            caloriesPer100 = 480.0,
            proteinPer100 = 6.0,
            carbohydratesPer100 = 68.0,
            fatPer100 = 21.0,
            measurementUnit = MeasurementUnit.G,
            dataSource = FoodDataSource.USER,
            isUserCreated = true,
            createdAt = 1L,
            updatedAt = 1L,
            syncStatus = SyncStatus.LOCAL_ONLY,
            gramsPerPiece = 12.5
        )

        val result = NutritionCalculator.calculateForFood(food, 3.0, MeasurementUnit.PIECE)

        assertEquals(180.0, result.calories, 0.001)
        assertEquals(2.25, result.proteinGrams, 0.001)
        assertEquals(25.5, result.carbsGrams, 0.001)
        assertEquals(7.875, result.fatGrams, 0.001)
    }

    @Test
    fun diaryEntryKeepsPieceBasedNutritionSnapshot() {
        val entry = MealEntry(
            id = "entry-1",
            foodId = "food-1",
            displayName = "Grissini",
            mealType = MealType.SPUNTINO_POMERIDIANO,
            quantity = 3.0,
            measurementUnit = MeasurementUnit.PIECE,
            date = java.time.LocalDate.of(2026, 12, 21),
            caloriesPer100 = 400.0,
            proteinPer100 = 10.0,
            carbohydratesPer100 = 70.0,
            fatPer100 = 8.0,
            baseUnit = MeasurementUnit.G,
            createdAt = 1L,
            updatedAt = 1L,
            gramsPerPiece = 8.0
        )

        assertEquals(96.0, entry.nutrition.calories, 0.001)
        assertEquals(2.4, entry.nutrition.proteinGrams, 0.001)
    }

    @Test
    fun parsesItalianDecimalCommaAndRejectsInvalidValues() {
        assertEquals(12.5, NutritionCalculator.parsePositiveQuantity("12,5")!!, 0.001)
        assertEquals(12.5, NutritionCalculator.parsePositiveQuantity("12.5")!!, 0.001)
        assertNull(NutritionCalculator.parsePositiveQuantity("0"))
        assertNull(NutritionCalculator.parsePositiveQuantity("-10"))
        assertNull(NutritionCalculator.parsePositiveQuantity("abc"))
        assertEquals(0.0, NutritionCalculator.parseNonNegativeDecimal("0")!!, 0.001)
        assertNull(NutritionCalculator.parseNonNegativeDecimal("-0,1"))
    }

    @Test
    fun calculatesMacroEnergyShareFromGrams() {
        val share = NutritionCalculator.macroEnergyShare(
            NutritionValues(
                calories = 400.0,
                proteinGrams = 25.0, // 100 kcal -> 25%
                carbsGrams = 50.0,   // 200 kcal -> 50%
                fatGrams = 11.1111   // ~100 kcal -> 25%
            )
        )
        assertEquals(0.25f, share.proteinFraction, 0.01f)
        assertEquals(0.50f, share.carbsFraction, 0.01f)
        assertEquals(0.25f, share.fatFraction, 0.01f)
    }
}
