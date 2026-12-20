package it.morsi.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        FoodEntity::class,
        MealEntryEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        MealTemplateEntity::class,
        MealTemplateIngredientEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(MorsiTypeConverters::class)
abstract class MorsiDatabase : RoomDatabase() {

    abstract fun foodDao(): FoodDao
    abstract fun mealEntryDao(): MealEntryDao
    abstract fun recipeDao(): RecipeDao
    abstract fun mealTemplateDao(): MealTemplateDao

    companion object {
        private const val DB_NAME = "morsi.db"

        fun create(context: Context): MorsiDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MorsiDatabase::class.java,
                DB_NAME
            )
                .build()
    }
}
