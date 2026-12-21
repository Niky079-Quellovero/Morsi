package it.morsi.app.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.morsi.app.R
import it.morsi.app.data.repository.IngredientInput
import it.morsi.app.domain.model.DraftIngredient
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.NutritionCalculator
import it.morsi.app.domain.model.NutritionValues
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.UnitDimension
import it.morsi.app.domain.model.Recipe
import it.morsi.app.ui.components.MealTypeSelectorRow
import it.morsi.app.ui.components.MorsiIcons
import it.morsi.app.ui.components.MorsiTextField
import it.morsi.app.ui.components.NutritionSummaryPreviewCard
import it.morsi.app.ui.components.UnitChipSelector
import it.morsi.app.ui.theme.MorsiDanger
import it.morsi.app.ui.theme.MorsiDangerContainer
import it.morsi.app.ui.theme.MorsiOnSage
import it.morsi.app.ui.theme.MorsiSage
import it.morsi.app.ui.theme.MorsiSageContainer
import it.morsi.app.ui.theme.MaterialTheme.colorScheme.onSurface
import it.morsi.app.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import it.morsi.app.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailSheet(
    recipe: Recipe,
    onDismiss: () -> Unit,
    onEdit: (Recipe) -> Unit,
    onDelete: (Recipe) -> Unit,
    onAddToDiary: (Recipe, MealType, Double) -> Unit,
    onSaveShortcut: (Recipe) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMeal by remember { mutableStateOf(MealType.PRANZO) }
    val defaultPortion = remember(recipe.id) {
        recipe.totalWeightGrams?.let { NutritionCalculator.formatEditableNumber(it) } ?: "100"
    }
    var portionText by remember(recipe.id) { mutableStateOf(defaultPortion) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errQty = stringResource(R.string.error_quantity_invalid)
    val per100 = recipe.nutritionPer100g
    val totalWeight = recipe.totalWeightGrams

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!recipe.description.isNullOrBlank()) {
                    Text(
                        text = recipe.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            NutritionSummaryPreviewCard(
                title = stringResource(R.string.recipes_total_values),
                values = recipe.totalNutrition
            )

            if (per100 != null && totalWeight != null) {
                NutritionSummaryPreviewCard(
                    title = stringResource(
                        R.string.recipes_per_100g,
                        NutritionCalculator.formatGrams(totalWeight)
                    ),
                    values = per100
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.recipes_ingredients),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    recipe.ingredients.forEachIndexed { idx, ing ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ing.foodName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = NutritionCalculator.formatQuantity(ing.quantity, ing.measurementUnit),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                            }
                            Text(
                                text = "${NutritionCalculator.formatCalories(ing.nutrition.calories)} kcal",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < recipe.ingredients.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.recipes_add_to_diary_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            MealTypeSelectorRow(selectedMeal = selectedMeal, onSelect = { selectedMeal = it })
            MorsiTextField(
                value = portionText,
                onValueChange = {
                    portionText = it
                    errorMessage = null
                },
                label = stringResource(R.string.recipes_portion_hint),
                suffix = "g",
                keyboardType = KeyboardType.Decimal
            )

            if (errorMessage != null) {
                Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = MorsiDanger)
            }

            Button(
                onClick = {
                    val qty = NutritionCalculator.parsePositiveQuantity(portionText)
                    if (qty == null) {
                        errorMessage = errQty
                        return@Button
                    }
                    onAddToDiary(recipe, selectedMeal, qty)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MorsiSage, contentColor = MorsiOnSage),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_add_to_diary),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            OutlinedButton(
                onClick = { onSaveShortcut(recipe) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = MorsiIcons.Bolt,
                    contentDescription = null,
                    tint = MorsiSage,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = stringResource(R.string.action_save_shortcut), color = MaterialTheme.colorScheme.onSurface)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onEdit(recipe) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.action_edit), color = MaterialTheme.colorScheme.onSurface)
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MorsiDanger.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MorsiDangerContainer,
                        contentColor = MorsiDanger
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.recipes_delete_confirm_title), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.recipes_delete_confirm_body), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(recipe)
                }) {
                    Text(stringResource(R.string.action_delete), color = MorsiDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorSheet(
    existingRecipe: Recipe?,
    availableFoods: List<Food>,
    defaultSolidUnit: it.morsi.app.domain.model.MeasurementUnit,
    defaultLiquidUnit: it.morsi.app.domain.model.MeasurementUnit,
    measurementSystem: MeasurementSystem,
    initialName: String? = null,
    initialIngredientNames: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (existingId: String?, name: String, description: String?, ingredients: List<IngredientInput>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existingRecipe, initialName) { mutableStateOf(existingRecipe?.name ?: initialName.orEmpty()) }
    var description by remember(existingRecipe) { mutableStateOf(existingRecipe?.description ?: "") }
    val foodsById = remember(availableFoods) { availableFoods.associateBy { it.id } }

    val draftIngredients = remember(existingRecipe, foodsById, defaultSolidUnit, defaultLiquidUnit, measurementSystem) {
        mutableStateListOf<DraftIngredient>().apply {
            existingRecipe?.ingredients?.forEach { ing ->
                val food = foodsById[ing.foodId] ?: return@forEach
                add(
                    DraftIngredient(
                        localId = ing.id,
                        food = food,
                        quantityText = NutritionCalculator.formatEditableNumber(
                            ing.quantity * ing.measurementUnit.factorToBase /
                                (if (food.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit.factorToBase else defaultLiquidUnit.factorToBase)
                        ),
                        unit = if (food.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit
                    )
                )
            }
            if (existingRecipe == null) {
                initialIngredientNames.forEach { ingredientName ->
                    val normalized = ingredientName.trim()
                    val match = availableFoods.firstOrNull { it.name.equals(normalized, ignoreCase = true) }
                        ?: availableFoods.firstOrNull { it.name.startsWith(normalized, ignoreCase = true) }
                    if (match != null && none { it.food.id == match.id }) {
                        val unit = if (match.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit
                        add(DraftIngredient(UUID.randomUUID().toString(), match, "", unit))
                    }
                }
            }
        }
    }
    var showFoodPicker by remember { mutableStateOf(false) }
    var pickerSearch by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errName = stringResource(R.string.error_name_required)
    val errNoIngredients = stringResource(R.string.error_recipe_no_ingredients)
    val errQty = stringResource(R.string.error_quantity_invalid)

    val computedTotal = draftIngredients.fold(NutritionValues.ZERO) { acc, ing ->
        val qty = NutritionCalculator.parsePositiveQuantity(ing.quantityText) ?: 0.0
        acc + NutritionCalculator.calculateForFood(ing.food, qty, ing.unit)
    }
    val totalWeight = draftIngredients.sumOf { ing ->
        val qty = NutritionCalculator.parsePositiveQuantity(ing.quantityText) ?: 0.0
        qty * ing.unit.factorToBase
    }
    val per100 = if (totalWeight > 0.0) {
        NutritionValues(
            calories = (computedTotal.calories / totalWeight) * 100.0,
            proteinGrams = (computedTotal.proteinGrams / totalWeight) * 100.0,
            carbsGrams = (computedTotal.carbsGrams / totalWeight) * 100.0,
            fatGrams = (computedTotal.fatGrams / totalWeight) * 100.0
        )
    } else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (existingRecipe != null) R.string.recipes_edit else R.string.recipes_new
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            MorsiTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = stringResource(R.string.recipes_name_label)
            )
            MorsiTextField(
                value = description,
                onValueChange = { description = it },
                label = stringResource(R.string.recipes_description_label)
            )

            if (initialIngredientNames.isNotEmpty()) {
                Text(
                    text = "Ingredienti suggeriti dall'AI: ${initialIngredientNames.joinToString(", ")}. Verifica gli alimenti e inserisci la quantità di ciascuno.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recipes_ingredients),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = { showFoodPicker = !showFoodPicker }) {
                    Icon(
                        imageVector = MorsiIcons.Plus,
                        contentDescription = null,
                        tint = MorsiSage,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(text = stringResource(R.string.recipes_add_ingredient), color = MorsiSage)
                }
            }

            if (showFoodPicker) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MorsiTextField(
                            value = pickerSearch,
                            onValueChange = { pickerSearch = it },
                            label = stringResource(R.string.foods_search_hint)
                        )
                        val filtered = remember(availableFoods, pickerSearch) {
                            val q = pickerSearch.trim().lowercase()
                            if (q.isEmpty()) availableFoods
                            else availableFoods.filter { it.name.lowercase().contains(q) }
                        }
                        if (filtered.isEmpty()) {
                            Text(
                                text = stringResource(R.string.foods_no_results),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filtered, key = { it.id }) { food ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                draftIngredients.add(
                                                    DraftIngredient(
                                                        localId = UUID.randomUUID().toString(),
                                                        food = food,
                                                        quantityText = if (measurementSystem == MeasurementSystem.METRIC) "100" else "1",
                                                        unit = if (food.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit
                                                    )
                                                )
                                                showFoodPicker = false
                                                pickerSearch = ""
                                                errorMessage = null
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = food.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${NutritionCalculator.formatCalories(food.caloriesPer100)} kcal",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MorsiSage
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            draftIngredients.forEachIndexed { index, item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.food.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { draftIngredients.removeAt(index) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = MorsiIcons.Trash,
                                    contentDescription = stringResource(R.string.action_remove),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MorsiTextField(
                                value = item.quantityText,
                                onValueChange = { updated ->
                                    draftIngredients[index] = item.copy(quantityText = updated)
                                    errorMessage = null
                                },
                                label = stringResource(R.string.entry_quantity_label),
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                            UnitChipSelector(
                                units = NutritionCalculator.compatibleUnits(item.food.measurementUnit, measurementSystem),
                                selectedUnit = item.unit,
                                onSelect = { newUnit ->
                                    draftIngredients[index] = item.copy(unit = newUnit)
                                }
                            )
                        }
                    }
                }
            }

            if (draftIngredients.isNotEmpty()) {
                NutritionSummaryPreviewCard(
                    title = stringResource(R.string.recipes_total_values),
                    values = computedTotal
                )
                if (per100 != null) {
                    NutritionSummaryPreviewCard(
                        title = stringResource(
                            R.string.recipes_per_100g,
                            NutritionCalculator.formatGrams(totalWeight)
                        ),
                        values = per100
                    )
                }
            }

            if (errorMessage != null) {
                Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = MorsiDanger)
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        errorMessage = errName
                        return@Button
                    }
                    if (draftIngredients.isEmpty()) {
                        errorMessage = errNoIngredients
                        return@Button
                    }
                    val parsedIngredients = mutableListOf<IngredientInput>()
                    for (item in draftIngredients) {
                        val qty = NutritionCalculator.parsePositiveQuantity(item.quantityText)
                        if (qty == null) {
                            errorMessage = errQty
                            return@Button
                        }
                        parsedIngredients.add(
                            IngredientInput(
                                foodId = item.food.id,
                                quantity = qty,
                                unit = item.unit
                            )
                        )
                    }
                    onSave(existingRecipe?.id, trimmedName, description, parsedIngredients)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MorsiSage, contentColor = MorsiOnSage),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeIngredientsSheet(
    recipe: Recipe,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(recipe.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                TextButton(onClick = onDismiss) {
                    Text("Chiudi", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            NutritionSummaryPreviewCard(
                title = "Valori nutrizionali totali",
                values = recipe.totalNutrition
            )

            Text("Ingredienti e quantità", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            recipe.ingredients.forEach { ingredient ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ingredient.foodName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(
                            NutritionCalculator.formatQuantity(ingredient.quantity, ingredient.measurementUnit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

