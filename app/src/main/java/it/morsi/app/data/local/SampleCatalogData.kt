package it.morsi.app.data.local

import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.SyncStatus

/**
 * Optional, clearly labeled sample food catalog (`dataSource = SAMPLE`).
 * Never seeded silently into the diary and fully removable from Alimenti or Impostazioni.
 * Values are rounded illustrative placeholders for testing proportional math and UI layouts,
 * not authoritative CREA / Open Food Facts nutritional records.
 */
object SampleCatalogData {

    fun sampleFoods(now: Long = System.currentTimeMillis()): List<FoodEntity> = listOf(
        FoodEntity(
            id = "sample-food-01",
            name = "Alimento esempio — Cereali",
            brand = "Demo",
            category = "Cereali",
            caloriesPer100 = 360.0,
            proteinPer100 = 12.0,
            carbohydratesPer100 = 60.0,
            fatPer100 = 7.0,
            measurementUnit = MeasurementUnit.G,
            dataSource = FoodDataSource.SAMPLE,
            isUserCreated = false,
            isFavorite = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        ),
        FoodEntity(
            id = "sample-food-02",
            name = "Alimento esempio — Latticino",
            brand = "Demo",
            category = "Latticini",
            caloriesPer100 = 100.0,
            proteinPer100 = 10.0,
            carbohydratesPer100 = 4.0,
            fatPer100 = 5.0,
            measurementUnit = MeasurementUnit.G,
            dataSource = FoodDataSource.SAMPLE,
            isUserCreated = false,
            isFavorite = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        ),
        FoodEntity(
            id = "sample-food-03",
            name = "Alimento esempio — Frutta",
            brand = "Demo",
            category = "Frutta",
            caloriesPer100 = 50.0,
            proteinPer100 = 0.5,
            carbohydratesPer100 = 12.0,
            fatPer100 = 0.0,
            measurementUnit = MeasurementUnit.G,
            dataSource = FoodDataSource.SAMPLE,
            isUserCreated = false,
            isFavorite = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        ),
        FoodEntity(
            id = "sample-food-04",
            name = "Alimento esempio — Fonte proteica",
            brand = "Demo",
            category = "Secondi",
            caloriesPer100 = 160.0,
            proteinPer100 = 24.0,
            carbohydratesPer100 = 0.0,
            fatPer100 = 7.0,
            measurementUnit = MeasurementUnit.G,
            dataSource = FoodDataSource.SAMPLE,
            isUserCreated = false,
            isFavorite = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        ),
        FoodEntity(
            id = "sample-food-05",
            name = "Alimento esempio — Bevanda",
            brand = "Demo",
            category = "Bevande",
            caloriesPer100 = 40.0,
            proteinPer100 = 3.0,
            carbohydratesPer100 = 5.0,
            fatPer100 = 1.0,
            measurementUnit = MeasurementUnit.ML,
            dataSource = FoodDataSource.SAMPLE,
            isUserCreated = false,
            isFavorite = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        ),
        FoodEntity(
            id = "sample-food-06",
            name = "Alimento esempio — Condimento",
            brand = "Demo",
            category = "Condimenti",
            caloriesPer100 = 880.0,
            proteinPer100 = 0.0,
            carbohydratesPer100 = 0.0,
            fatPer100 = 98.0,
            measurementUnit = MeasurementUnit.ML,
            dataSource = FoodDataSource.SAMPLE,
            isUserCreated = false,
            isFavorite = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        )
    )
}
