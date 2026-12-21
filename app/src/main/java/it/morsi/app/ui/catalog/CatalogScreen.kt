package it.morsi.app.ui.catalog

import androidx.compose.animation.animateContentSize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.morsi.app.R
import it.morsi.app.data.repository.IngredientInput
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.NutritionCalculator
import it.morsi.app.domain.model.Recipe
import it.morsi.app.ui.components.MorsiIcons
import it.morsi.app.ui.components.MorsiTextField
import it.morsi.app.ui.components.SampleTag
import it.morsi.app.ui.components.SegmentedToggleRow
import it.morsi.app.ui.theme.MorsiFavorite
import it.morsi.app.ui.theme.MorsiOnSage
import it.morsi.app.ui.theme.MorsiSage
import it.morsi.app.ui.theme.MorsiSageContainer
import it.morsi.app.ui.theme.MorsiTextPrimary
import it.morsi.app.ui.theme.MorsiTextSecondary
import it.morsi.app.ui.theme.MorsiTextTertiary

data class CatalogUiState(
    val searchQuery: String = "",
    val onlyFavorites: Boolean = false,
    val foods: List<Food> = emptyList(),
    val allFoodsForRecipes: List<Food> = emptyList(),
    val recentFoods: List<Food> = emptyList(),
    val favoriteFoods: List<Food> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val sampleFoodCount: Int = 0,
    val defaultSolidUnit: MeasurementUnit = MeasurementUnit.G,
    val defaultLiquidUnit: MeasurementUnit = MeasurementUnit.ML,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC
)

@Composable
fun AlimentiScreen(
    state: CatalogUiState,
    onSearchChange: (String) -> Unit,
    onToggleFavoritesFilter: (Boolean) -> Unit,
    onSaveFood: (Food) -> Unit,
    onToggleFavorite: (Food) -> Unit,
    onDeleteFood: (Food) -> Unit,
    onAddFoodToDiary: (Food, MealType, Double, MeasurementUnit) -> Unit,
    onSaveFoodShortcut: (Food, Double, MeasurementUnit) -> Unit,
    onLoadSampleCatalog: () -> Unit,
    onRemoveSampleCatalog: () -> Unit,
    onSaveRecipe: (existingId: String?, name: String, description: String?, ingredients: List<IngredientInput>) -> Unit,
    onDeleteRecipe: (Recipe) -> Unit,
    onAddRecipeToDiary: (Recipe, MealType, Double) -> Unit,
    onSaveRecipeShortcut: (Recipe) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var detailFood by remember { mutableStateOf<Food?>(null) }
    var editingFood by remember { mutableStateOf<Food?>(null) }
    var showFoodEditor by remember { mutableStateOf(false) }

    var detailRecipe by remember { mutableStateOf<Recipe?>(null) }
    var editingRecipe by remember { mutableStateOf<Recipe?>(null) }
    var showRecipeEditor by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 18.dp,
                    bottom = 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "catalog_header") {
                    Text(
                        text = stringResource(R.string.foods_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MorsiTextPrimary
                    )
                }

                item(key = "catalog_tabs") {
                    SegmentedToggleRow(
                        options = listOf(
                            stringResource(R.string.foods_tab_catalog),
                            stringResource(R.string.foods_tab_recipes)
                        ),
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it }
                    )
                }

                if (selectedTab == 0) {
                    item(key = "search_and_filter") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MorsiTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchChange,
                                label = stringResource(R.string.foods_search_hint)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterPill(
                                        label = stringResource(R.string.foods_filter_all),
                                        selected = !state.onlyFavorites,
                                        onClick = { onToggleFavoritesFilter(false) }
                                    )
                                    FilterPill(
                                        label = stringResource(R.string.foods_filter_favorites),
                                        selected = state.onlyFavorites,
                                        onClick = { onToggleFavoritesFilter(true) }
                                    )
                                }

                                if (state.sampleFoodCount > 0) {
                                    Text(
                                        text = stringResource(R.string.foods_remove_sample),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MorsiTextSecondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = onRemoveSampleCatalog)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (state.searchQuery.isBlank() && state.recentFoods.isNotEmpty()) {
                        item(key = "recent_foods_title") {
                            Text("Inseriti di recente", style = MaterialTheme.typography.titleMedium, color = MorsiTextPrimary)
                        }
                        items(state.recentFoods, key = { "recent-${it.id}" }) { food ->
                            FoodListCard(food = food, onClick = { detailFood = food }, onToggleFavorite = { onToggleFavorite(food) })
                        }
                    }

                    if (state.searchQuery.isBlank() && state.favoriteFoods.isNotEmpty()) {
                        item(key = "favorite_foods_title") {
                            Text("Preferiti", style = MaterialTheme.typography.titleMedium, color = MorsiTextPrimary)
                        }
                        items(state.favoriteFoods, key = { "favorite-${it.id}" }) { food ->
                            FoodListCard(food = food, onClick = { detailFood = food }, onToggleFavorite = { onToggleFavorite(food) })
                        }
                    }

                    if (state.foods.isEmpty() && state.recentFoods.isEmpty() && state.favoriteFoods.isEmpty()) {
                        item(key = "foods_empty") {
                            EmptyCatalogCard(
                                title = stringResource(
                                    if (state.searchQuery.isNotBlank() || state.onlyFavorites) {
                                        R.string.foods_no_results
                                    } else {
                                        R.string.foods_empty_title
                                    }
                                ),
                                body = if (state.searchQuery.isBlank() && !state.onlyFavorites) {
                                    stringResource(R.string.foods_empty_body)
                                } else null,
                                primaryActionLabel = if (state.searchQuery.isBlank() && !state.onlyFavorites) {
                                    stringResource(R.string.foods_new_food)
                                } else null,
                                onPrimaryAction = {
                                    editingFood = null
                                    showFoodEditor = true
                                },
                                secondaryActionLabel = if (
                                    state.searchQuery.isBlank() && !state.onlyFavorites && state.sampleFoodCount == 0
                                ) {
                                    stringResource(R.string.foods_load_sample)
                                } else null,
                                onSecondaryAction = onLoadSampleCatalog
                            )
                        }
                    } else {
                        items(state.foods.filterNot { state.searchQuery.isBlank() && (it.id in state.recentFoods.map(Food::id) || it.id in state.favoriteFoods.map(Food::id)) }, key = { it.id }) { food ->
                            FoodListCard(
                                food = food,
                                onClick = { detailFood = food },
                                onToggleFavorite = { onToggleFavorite(food) }
                            )
                        }
                    }

                    item(key = "external_notice") {
                        Text(
                            text = stringResource(R.string.foods_external_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MorsiTextTertiary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                } else {
                    if (state.recipes.isEmpty()) {
                        item(key = "recipes_empty") {
                            EmptyCatalogCard(
                                title = stringResource(R.string.recipes_empty_title),
                                body = stringResource(R.string.recipes_empty_body),
                                primaryActionLabel = stringResource(R.string.recipes_new),
                                onPrimaryAction = {
                                    editingRecipe = null
                                    showRecipeEditor = true
                                },
                                secondaryActionLabel = null,
                                onSecondaryAction = {}
                            )
                        }
                    } else {
                        items(state.recipes, key = { it.id }) { recipe ->
                            RecipeListCard(
                                recipe = recipe,
                                onClick = { detailRecipe = recipe }
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                if (selectedTab == 0) {
                    editingFood = null
                    showFoodEditor = true
                } else {
                    editingRecipe = null
                    showRecipeEditor = true
                }
            },
            icon = {
                Icon(
                    imageVector = MorsiIcons.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            text = {
                Text(
                    text = stringResource(
                        if (selectedTab == 0) R.string.foods_new_food else R.string.recipes_new
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 4.dp,
                pressedElevation = 2.dp
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
        )
    }

    detailFood?.let { current ->
        val fresh = state.allFoodsForRecipes.find { it.id == current.id } ?: current
        FoodDetailSheet(
            food = fresh,
            defaultSolidUnit = state.defaultSolidUnit,
            defaultLiquidUnit = state.defaultLiquidUnit,
            measurementSystem = state.measurementSystem,
            onDismiss = { detailFood = null },
            onToggleFavorite = onToggleFavorite,
            onEdit = {
                detailFood = null
                editingFood = fresh
                showFoodEditor = true
            },
            onDelete = {
                detailFood = null
                onDeleteFood(fresh)
            },
            onAddToDiary = { f, meal, qty, unit ->
                onAddFoodToDiary(f, meal, qty, unit)
                detailFood = null
            },
            onSaveShortcut = { f, qty, unit ->
                onSaveFoodShortcut(f, qty, unit)
                detailFood = null
            }
        )
    }

    if (showFoodEditor) {
        FoodEditorSheet(
            existingFood = editingFood,
            defaultSolidUnit = state.defaultSolidUnit,
            onDismiss = {
                showFoodEditor = false
                editingFood = null
            },
            onSave = { food ->
                onSaveFood(food)
                showFoodEditor = false
                editingFood = null
            }
        )
    }

    detailRecipe?.let { current ->
        val fresh = state.recipes.find { it.id == current.id } ?: current
        RecipeDetailSheet(
            recipe = fresh,
            onDismiss = { detailRecipe = null },
            onEdit = {
                detailRecipe = null
                editingRecipe = fresh
                showRecipeEditor = true
            },
            onDelete = {
                detailRecipe = null
                onDeleteRecipe(fresh)
            },
            onAddToDiary = { recipe, meal, portionGrams ->
                onAddRecipeToDiary(recipe, meal, portionGrams)
                detailRecipe = null
            },
            onSaveShortcut = { recipe ->
                onSaveRecipeShortcut(recipe)
                detailRecipe = null
            }
        )
    }

    if (showRecipeEditor) {
        RecipeEditorSheet(
            existingRecipe = editingRecipe,
            availableFoods = state.allFoodsForRecipes,
            defaultSolidUnit = state.defaultSolidUnit,
            defaultLiquidUnit = state.defaultLiquidUnit,
            measurementSystem = state.measurementSystem,
            onDismiss = {
                showRecipeEditor = false
                editingRecipe = null
            },
            onSave = { id, name, desc, ingredients ->
                onSaveRecipe(id, name, desc, ingredients)
                showRecipeEditor = false
                editingRecipe = null
            }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MorsiSageContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MorsiSage else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.clickable(interactionSource = null, indication = null, role = Role.RadioButton, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MorsiTextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun FoodListCard(
    food: Food,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val pShort = stringResource(R.string.macro_protein_short)
    val cShort = stringResource(R.string.macro_carbs_short)
    val gShort = stringResource(R.string.macro_fat_short)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MorsiTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (food.isSample) SampleTag()
                }
                val subtitleMeta = buildString {
                    if (!food.brand.isNullOrBlank()) {
                        append(food.brand)
                        append(" · ")
                    }
                    append(
                        "$pShort ${NutritionCalculator.formatGrams(food.proteinPer100)}g · " +
                            "$cShort ${NutritionCalculator.formatGrams(food.carbohydratesPer100)}g · " +
                            "$gShort ${NutritionCalculator.formatGrams(food.fatPer100)}g"
                    )
                }
                Text(
                    text = subtitleMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MorsiTextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${NutritionCalculator.formatCalories(food.caloriesPer100)} kcal",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MorsiTextPrimary
                )
                Text(
                    text = stringResource(R.string.label_per_100, food.measurementUnit.symbol),
                    style = MaterialTheme.typography.bodySmall,
                    color = MorsiTextTertiary
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (food.isFavorite) MorsiIcons.StarFilled else MorsiIcons.StarOutline,
                    contentDescription = stringResource(
                        if (food.isFavorite) R.string.foods_favorite_remove else R.string.foods_favorite_add
                    ),
                    tint = if (food.isFavorite) MorsiFavorite else MorsiTextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RecipeListCard(
    recipe: Recipe,
    onClick: () -> Unit
) {
    val total = recipe.totalNutrition
    val per100 = recipe.nutritionPer100g
    val countLabel = if (recipe.ingredients.size == 1) {
        stringResource(R.string.quick_add_item_count_one)
    } else {
        stringResource(R.string.quick_add_item_count_many, recipe.ingredients.size)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MorsiSageContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MorsiIcons.Recipe,
                    contentDescription = null,
                    tint = MorsiSage,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MorsiTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(countLabel)
                        recipe.totalWeightGrams?.let { weight ->
                            append(" · ${NutritionCalculator.formatGrams(weight)} g")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MorsiTextTertiary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${NutritionCalculator.formatCalories(total.calories)} kcal",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MorsiTextPrimary
                )
                if (per100 != null) {
                    Text(
                        text = "${NutritionCalculator.formatCalories(per100.calories)} / 100 g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogCard(
    title: String,
    body: String?,
    primaryActionLabel: String?,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String?,
    onSecondaryAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MorsiTextPrimary
            )
            if (body != null) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MorsiTextSecondary
                )
            }
            if (primaryActionLabel != null || secondaryActionLabel != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (primaryActionLabel != null) {
                        Button(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MorsiSage,
                                contentColor = MorsiOnSage
                            )
                        ) {
                            Text(text = primaryActionLabel, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (secondaryActionLabel != null) {
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = secondaryActionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MorsiTextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
