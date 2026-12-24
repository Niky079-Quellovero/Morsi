package it.morsi.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FoodEntity::class,
        MealEntryEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        MealTemplateEntity::class,
        MealTemplateIngredientEntity::class,
        FoodPortionEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(MorsiTypeConverters::class)
abstract class MorsiDatabase : RoomDatabase() {

    abstract fun foodDao(): FoodDao
    abstract fun mealEntryDao(): MealEntryDao
    abstract fun recipeDao(): RecipeDao
    abstract fun mealTemplateDao(): MealTemplateDao
    abstract fun foodPortionDao(): FoodPortionDao

    companion object {
        private const val DB_NAME = "morsi.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE foods ADD COLUMN grams_per_piece REAL")
                database.execSQL("ALTER TABLE meal_entries ADD COLUMN grams_per_piece REAL")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS food_portions (id TEXT NOT NULL, food_id TEXT NOT NULL, name TEXT NOT NULL, grams REAL NOT NULL, created_at INTEGER NOT NULL, PRIMARY KEY(id), FOREIGN KEY(food_id) REFERENCES foods(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_food_portions_food_id ON food_portions(food_id)")
            }
        }

        fun create(context: Context): MorsiDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MorsiDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
