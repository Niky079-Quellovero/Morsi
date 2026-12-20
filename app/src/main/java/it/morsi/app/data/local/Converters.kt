package it.morsi.app.data.local

import androidx.room.TypeConverter
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.SyncStatus

class MorsiTypeConverters {

    @TypeConverter
    fun fromMealType(value: MealType): String = value.name

    @TypeConverter
    fun toMealType(value: String): MealType = MealType.valueOf(value)

    @TypeConverter
    fun fromMeasurementUnit(value: MeasurementUnit): String = value.name

    @TypeConverter
    fun toMeasurementUnit(value: String): MeasurementUnit = MeasurementUnit.valueOf(value)

    @TypeConverter
    fun fromFoodDataSource(value: FoodDataSource): String = value.name

    @TypeConverter
    fun toFoodDataSource(value: String): FoodDataSource = FoodDataSource.valueOf(value)

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)
}
