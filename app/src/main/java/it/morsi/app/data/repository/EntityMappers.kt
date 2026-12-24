package it.morsi.app.data.repository

import it.morsi.app.data.local.FoodEntity
import it.morsi.app.data.local.MealEntryEntity
import it.morsi.app.data.local.MealTemplateIngredientWithFood
import it.morsi.app.data.local.MealTemplateWithIngredientsRelation
import it.morsi.app.data.local.RecipeIngredientWithFood
import it.morsi.app.data.local.RecipeWithIngredientsRelation
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealTemplate
import it.morsi.app.domain.model.MealTemplateIngredient
import it.morsi.app.domain.model.Recipe
import it.morsi.app.domain.model.RecipeIngredient
import java.time.LocalDate

fun FoodEntity.toDomain(): Food = Food(
    id = id,
    name = name,
    brand = brand,
    category = category,
    barcode = barcode,
    externalId = externalId,
    caloriesPer100 = caloriesPer100,
    proteinPer100 = proteinPer100,
    carbohydratesPer100 = carbohydratesPer100,
    fatPer100 = fatPer100,
    measurementUnit = measurementUnit,
    dataSource = dataSource,
    isUserCreated = isUserCreated,
    isFavorite = isFavorite,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus,
    gramsPerPiece = gramsPerPiece
)

fun Food.toEntity(isDeleted: Boolean = false): FoodEntity = FoodEntity(
    id = id,
    name = name,
    brand = brand,
    category = category,
    barcode = barcode,
    externalId = externalId,
    caloriesPer100 = caloriesPer100,
    proteinPer100 = proteinPer100,
    carbohydratesPer100 = carbohydratesPer100,
    fatPer100 = fatPer100,
    measurementUnit = measurementUnit,
    dataSource = dataSource,
    isUserCreated = isUserCreated,
    isFavorite = isFavorite,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus,
    isDeleted = isDeleted,
    gramsPerPiece = gramsPerPiece
)

fun MealEntryEntity.toDomain(): MealEntry = MealEntry(
    id = id,
    foodId = foodId,
    recipeId = recipeId,
    displayName = displayName,
    mealType = mealType,
    quantity = quantity,
    measurementUnit = measurementUnit,
    date = LocalDate.parse(date),
    caloriesPer100 = caloriesPer100,
    proteinPer100 = proteinPer100,
    carbohydratesPer100 = carbohydratesPer100,
    fatPer100 = fatPer100,
    baseUnit = baseUnit,
    isFromSample = isFromSample,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus,
    gramsPerPiece = gramsPerPiece
)

fun MealEntry.toEntity(isDeleted: Boolean = false): MealEntryEntity = MealEntryEntity(
    id = id,
    foodId = foodId,
    recipeId = recipeId,
    displayName = displayName,
    mealType = mealType,
    quantity = quantity,
    measurementUnit = measurementUnit,
    date = date.toString(),
    caloriesPer100 = caloriesPer100,
    proteinPer100 = proteinPer100,
    carbohydratesPer100 = carbohydratesPer100,
    fatPer100 = fatPer100,
    baseUnit = baseUnit,
    isFromSample = isFromSample,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus,
    isDeleted = isDeleted,
    gramsPerPiece = gramsPerPiece
)

fun RecipeIngredientWithFood.toDomain(): RecipeIngredient = RecipeIngredient(
    id = ingredient.id,
    recipeId = ingredient.recipeId,
    foodId = ingredient.foodId,
    foodName = food.name,
    quantity = ingredient.quantity,
    measurementUnit = ingredient.measurementUnit,
    caloriesPer100 = food.caloriesPer100,
    proteinPer100 = food.proteinPer100,
    carbohydratesPer100 = food.carbohydratesPer100,
    fatPer100 = food.fatPer100,
    foodBaseUnit = food.measurementUnit
)

fun RecipeWithIngredientsRelation.toDomain(): Recipe = Recipe(
    id = recipe.id,
    name = recipe.name,
    description = recipe.description,
    ingredients = ingredients.map { it.toDomain() },
    createdAt = recipe.createdAt,
    updatedAt = recipe.updatedAt,
    syncStatus = recipe.syncStatus
)

fun MealTemplateIngredientWithFood.toDomain(): MealTemplateIngredient = MealTemplateIngredient(
    id = ingredient.id,
    templateId = ingredient.templateId,
    foodId = ingredient.foodId,
    foodName = food.name,
    quantity = ingredient.quantity,
    measurementUnit = ingredient.measurementUnit,
    caloriesPer100 = food.caloriesPer100,
    proteinPer100 = food.proteinPer100,
    carbohydratesPer100 = food.carbohydratesPer100,
    fatPer100 = food.fatPer100,
    foodBaseUnit = food.measurementUnit
)

fun MealTemplateWithIngredientsRelation.toDomain(): MealTemplate = MealTemplate(
    id = template.id,
    name = template.name,
    ingredients = ingredients.map { it.toDomain() },
    createdAt = template.createdAt,
    updatedAt = template.updatedAt,
    lastUsedAt = template.lastUsedAt,
    syncStatus = template.syncStatus
)
