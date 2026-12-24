package it.morsi.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.SyncStatus

@Entity(
    tableName = "foods",
    indices = [
        Index(value = ["name"]),
        Index(value = ["barcode"]),
        Index(value = ["external_id"]),
        Index(value = ["data_source"]),
        Index(value = ["is_favorite"]),
        Index(value = ["is_deleted"])
    ]
)
data class FoodEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val brand: String? = null,
    val category: String,
    val barcode: String? = null,
    @ColumnInfo(name = "external_id")
    val externalId: String? = null,
    @ColumnInfo(name = "calories_per_100")
    val caloriesPer100: Double,
    @ColumnInfo(name = "protein_per_100")
    val proteinPer100: Double,
    @ColumnInfo(name = "carbohydrates_per_100")
    val carbohydratesPer100: Double,
    @ColumnInfo(name = "fat_per_100")
    val fatPer100: Double,
    @ColumnInfo(name = "measurement_unit")
    val measurementUnit: MeasurementUnit,
    @ColumnInfo(name = "data_source")
    val dataSource: FoodDataSource,
    @ColumnInfo(name = "is_user_created")
    val isUserCreated: Boolean,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus,
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    @ColumnInfo(name = "grams_per_piece")
    val gramsPerPiece: Double? = null
)

/**
 * Snapshot columns preserve historical diary accuracy even if a catalog food
 * is later edited or removed, while keeping normalized FK linkage to foods/recipes.
 */
@Entity(
    tableName = "meal_entries",
    foreignKeys = [
        ForeignKey(
            entity = FoodEntity::class,
            parentColumns = ["id"],
            childColumns = ["food_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["date"]),
        Index(value = ["food_id"]),
        Index(value = ["recipe_id"]),
        Index(value = ["is_deleted"])
    ]
)
data class MealEntryEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "food_id")
    val foodId: String?,
    @ColumnInfo(name = "recipe_id")
    val recipeId: String? = null,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "meal_type")
    val mealType: MealType,
    val quantity: Double,
    @ColumnInfo(name = "measurement_unit")
    val measurementUnit: MeasurementUnit,
    /** Stored consistently as ISO-8601 local date (yyyy-MM-dd). */
    val date: String,
    @ColumnInfo(name = "calories_per_100")
    val caloriesPer100: Double,
    @ColumnInfo(name = "protein_per_100")
    val proteinPer100: Double,
    @ColumnInfo(name = "carbohydrates_per_100")
    val carbohydratesPer100: Double,
    @ColumnInfo(name = "fat_per_100")
    val fatPer100: Double,
    @ColumnInfo(name = "base_unit")
    val baseUnit: MeasurementUnit,
    @ColumnInfo(name = "is_from_sample")
    val isFromSample: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus,
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    @ColumnInfo(name = "grams_per_piece")
    val gramsPerPiece: Double? = null
)

@Entity(
    tableName = "recipes",
    indices = [Index(value = ["is_deleted"])]
)
data class RecipeEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus,
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "recipe_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FoodEntity::class,
            parentColumns = ["id"],
            childColumns = ["food_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["recipe_id"]),
        Index(value = ["food_id"])
    ]
)
data class RecipeIngredientEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "recipe_id")
    val recipeId: String,
    @ColumnInfo(name = "food_id")
    val foodId: String,
    val quantity: Double,
    @ColumnInfo(name = "measurement_unit")
    val measurementUnit: MeasurementUnit
)

@Entity(
    tableName = "meal_templates",
    indices = [Index(value = ["is_deleted"])]
)
data class MealTemplateEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "last_used_at")
    val lastUsedAt: Long? = null,
    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus,
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "meal_template_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = MealTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["template_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FoodEntity::class,
            parentColumns = ["id"],
            childColumns = ["food_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["template_id"]),
        Index(value = ["food_id"])
    ]
)
data class MealTemplateIngredientEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "template_id")
    val templateId: String,
    @ColumnInfo(name = "food_id")
    val foodId: String,
    val quantity: Double,
    @ColumnInfo(name = "measurement_unit")
    val measurementUnit: MeasurementUnit
)


@Entity(
    tableName = "food_portions",
    foreignKeys = [ForeignKey(entity = FoodEntity::class, parentColumns = ["id"], childColumns = ["food_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["food_id"])]
)
data class FoodPortionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "food_id") val foodId: String,
    val name: String,
    val grams: Double,
    @ColumnInfo(name = "created_at") val createdAt: Long
)
