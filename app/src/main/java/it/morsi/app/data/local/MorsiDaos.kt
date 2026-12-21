package it.morsi.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

data class RecipeIngredientWithFood(
    @Embedded val ingredient: RecipeIngredientEntity,
    @Relation(
        parentColumn = "food_id",
        entityColumn = "id"
    )
    val food: FoodEntity
)

data class RecipeWithIngredientsRelation(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        entity = RecipeIngredientEntity::class,
        parentColumn = "id",
        entityColumn = "recipe_id"
    )
    val ingredients: List<RecipeIngredientWithFood>
)

data class MealTemplateIngredientWithFood(
    @Embedded val ingredient: MealTemplateIngredientEntity,
    @Relation(
        parentColumn = "food_id",
        entityColumn = "id"
    )
    val food: FoodEntity
)

data class MealTemplateWithIngredientsRelation(
    @Embedded val template: MealTemplateEntity,
    @Relation(
        entity = MealTemplateIngredientEntity::class,
        parentColumn = "id",
        entityColumn = "template_id"
    )
    val ingredients: List<MealTemplateIngredientWithFood>
)

data class FrequentFoodTuple(
    @ColumnInfo(name = "food_id") val foodId: String,
    @ColumnInfo(name = "usage_count") val usageCount: Int,
    @ColumnInfo(name = "last_used_at") val lastUsedAt: Long,
    @ColumnInfo(name = "last_quantity") val lastQuantity: Double,
    @ColumnInfo(name = "last_unit") val lastUnit: MeasurementUnit
)

@Dao
interface FoodDao {

    @Query("SELECT * FROM foods WHERE is_deleted = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeAllFoods(): Flow<List<FoodEntity>>

    @Query(
        """
        SELECT * FROM foods
        WHERE is_deleted = 0
          AND (:onlyFavorites = 0 OR is_favorite = 1)
          AND (
              data_source != 'USDA'
              OR (
                  lower(name) NOT LIKE '%baby%'
                  AND lower(name) NOT LIKE '%infant%'
                  AND lower(name) NOT LIKE '%toddler%'
                  AND lower(name) NOT LIKE '%pediatric%'
                  AND lower(name) NOT LIKE '%junior%'
                  AND lower(name) NOT LIKE '%stage 1%'
                  AND lower(name) NOT LIKE '%stage 2%'
              )
          )
          AND (:query = '' OR name LIKE '%' || :query || '%' OR COALESCE(brand, '') LIKE '%' || :query || '%')
        ORDER BY is_favorite DESC, name COLLATE NOCASE ASC
        """
    )
    fun observeFilteredFoods(query: String, onlyFavorites: Boolean): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE id = :id AND is_deleted = 0 LIMIT 1")
    suspend fun getFoodById(id: String): FoodEntity?

    @Query("SELECT COUNT(*) FROM foods WHERE is_deleted = 0")
    fun observeFoodCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM foods WHERE is_deleted = 0 AND data_source = :source")
    fun observeCountBySource(source: FoodDataSource): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFood(food: FoodEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFoodsIgnore(foods: List<FoodEntity>)

    @Update
    suspend fun updateFood(food: FoodEntity)

    @Query(
        """
        UPDATE foods
        SET is_favorite = :isFavorite,
            updated_at = :updatedAt,
            sync_status = :syncStatus
        WHERE id = :id
        """
    )
    suspend fun setFavorite(id: String, isFavorite: Boolean, updatedAt: Long, syncStatus: SyncStatus)

    @Query(
        """
        UPDATE foods
        SET is_deleted = 1,
            updated_at = :updatedAt,
            sync_status = :syncStatus
        WHERE id = :id
        """
    )
    suspend fun softDeleteFood(id: String, updatedAt: Long, syncStatus: SyncStatus)

    @Query(
        """
        UPDATE foods
        SET is_deleted = 1,
            updated_at = :updatedAt,
            sync_status = :syncStatus
        WHERE data_source = :source AND is_deleted = 0
        """
    )
    suspend fun softDeleteBySource(source: FoodDataSource, updatedAt: Long, syncStatus: SyncStatus)

    @Query("SELECT * FROM foods WHERE id IN (:ids)")
    suspend fun getFoodsByIds(ids: List<String>): List<FoodEntity>
}

@Dao
interface MealEntryDao {

    @Query(
        """
        SELECT * FROM meal_entries
        WHERE date = :isoDate AND is_deleted = 0
        ORDER BY created_at ASC
        """
    )
    fun observeEntriesForDate(isoDate: String): Flow<List<MealEntryEntity>>

    @Query("SELECT COUNT(DISTINCT date) FROM meal_entries WHERE is_deleted = 0")
    fun observeRecordedDaysCount(): Flow<Int>

    @Query("SELECT * FROM meal_entries WHERE is_deleted = 0 ORDER BY date DESC, created_at DESC")
    fun observeAllEntries(): Flow<List<MealEntryEntity>>

    @Query(
        """
        SELECT
            e.food_id AS food_id,
            COUNT(*) AS usage_count,
            MAX(e.created_at) AS last_used_at,
            (
                SELECT e2.quantity FROM meal_entries e2
                WHERE e2.food_id = e.food_id AND e2.is_deleted = 0
                ORDER BY e2.created_at DESC
                LIMIT 1
            ) AS last_quantity,
            (
                SELECT e3.measurement_unit FROM meal_entries e3
                WHERE e3.food_id = e.food_id AND e3.is_deleted = 0
                ORDER BY e3.created_at DESC
                LIMIT 1
            ) AS last_unit
        FROM meal_entries e
        INNER JOIN foods f ON f.id = e.food_id
        WHERE e.is_deleted = 0
          AND e.food_id IS NOT NULL
          AND f.is_deleted = 0
        GROUP BY e.food_id
        ORDER BY usage_count DESC, last_used_at DESC
        LIMIT :limit
        """
    )
    fun observeFrequentFoods(limit: Int = 6): Flow<List<FrequentFoodTuple>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: MealEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<MealEntryEntity>)

    @Query(
        """
        UPDATE meal_entries
        SET is_deleted = 1,
            updated_at = :updatedAt,
            sync_status = :syncStatus
        WHERE id = :id
        """
    )
    suspend fun softDeleteEntry(id: String, updatedAt: Long, syncStatus: SyncStatus)
}

@Dao
interface RecipeDao {

    @Transaction
    @Query("SELECT * FROM recipes WHERE is_deleted = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeRecipesWithIngredients(): Flow<List<RecipeWithIngredientsRelation>>

    @Query("SELECT COUNT(*) FROM recipes WHERE is_deleted = 0")
    fun observeRecipeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(recipe: RecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipe_id = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: String)

    @Transaction
    suspend fun saveRecipeWithIngredients(
        recipe: RecipeEntity,
        ingredients: List<RecipeIngredientEntity>
    ) {
        upsertRecipe(recipe)
        deleteIngredientsForRecipe(recipe.id)
        if (ingredients.isNotEmpty()) {
            insertIngredients(ingredients)
        }
    }

    @Query(
        """
        UPDATE recipes
        SET is_deleted = 1,
            updated_at = :updatedAt,
            sync_status = :syncStatus
        WHERE id = :id
        """
    )
    suspend fun softDeleteRecipe(id: String, updatedAt: Long, syncStatus: SyncStatus)
}

@Dao
interface MealTemplateDao {

    @Transaction
    @Query(
        """
        SELECT * FROM meal_templates
        WHERE is_deleted = 0
        ORDER BY COALESCE(last_used_at, created_at) DESC
        """
    )
    fun observeTemplatesWithIngredients(): Flow<List<MealTemplateWithIngredientsRelation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: MealTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<MealTemplateIngredientEntity>)

    @Query("DELETE FROM meal_template_ingredients WHERE template_id = :templateId")
    suspend fun deleteIngredientsForTemplate(templateId: String)

    @Transaction
    suspend fun saveTemplateWithIngredients(
        template: MealTemplateEntity,
        ingredients: List<MealTemplateIngredientEntity>
    ) {
        upsertTemplate(template)
        deleteIngredientsForTemplate(template.id)
        if (ingredients.isNotEmpty()) {
            insertIngredients(ingredients)
        }
    }

    @Query(
        """
        UPDATE meal_templates
        SET last_used_at = :usedAt,
            updated_at = :usedAt,
            sync_status = :syncStatus
        WHERE id = :id
        """
    )
    suspend fun markTemplateUsed(id: String, usedAt: Long, syncStatus: SyncStatus)

    @Query(
        """
        UPDATE meal_templates
        SET is_deleted = 1,
            updated_at = :updatedAt,
            sync_status = :syncStatus
        WHERE id = :id
        """
    )
    suspend fun softDeleteTemplate(id: String, updatedAt: Long, syncStatus: SyncStatus)
}
