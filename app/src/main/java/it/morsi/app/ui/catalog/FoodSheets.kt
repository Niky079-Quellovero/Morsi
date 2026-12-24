package it.morsi.app.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.morsi.app.R
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.FoodPortion
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.UnitDimension
import it.morsi.app.domain.model.NutritionCalculator
import it.morsi.app.ui.components.MealTypeSelectorRow
import it.morsi.app.ui.components.MorsiIcons
import it.morsi.app.ui.components.MorsiTextField
import it.morsi.app.ui.components.NutritionSummaryPreviewCard
import it.morsi.app.ui.components.SampleTag
import it.morsi.app.ui.components.UnitChipSelector
import it.morsi.app.ui.components.labelRes
import it.morsi.app.ui.theme.MorsiFavorite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailSheet(
    food: Food,
    portions: List<FoodPortion>,
    defaultSolidUnit: MeasurementUnit,
    defaultLiquidUnit: MeasurementUnit,
    measurementSystem: MeasurementSystem,
    onDismiss: () -> Unit,
    onToggleFavorite: (Food) -> Unit,
    onSavePortion: (FoodPortion) -> Unit,
    onDeletePortion: (FoodPortion) -> Unit,
    onEdit: (Food) -> Unit,
    onDelete: (Food) -> Unit,
    onAddToDiary: (Food, MealType, Double, MeasurementUnit, Double?) -> Unit,
    onSaveShortcut: (Food, Double, MeasurementUnit) -> Unit
) {
    var selectedMeal by remember { mutableStateOf(MealType.PRANZO) }
    var quantityText by remember(food.id, measurementSystem) { mutableStateOf(if (measurementSystem == MeasurementSystem.METRIC) "100" else "1") }
    var selectedUnit by remember(food.id, defaultSolidUnit, defaultLiquidUnit) { mutableStateOf(if (food.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedPortion by remember(food.id) { mutableStateOf<FoodPortion?>(null) }
    var portionName by remember(food.id) { mutableStateOf("") }
    var portionGrams by remember(food.id) { mutableStateOf("") }
    val calculationFood = remember(food, selectedPortion) { food.copy(gramsPerPiece = selectedPortion?.grams ?: food.gramsPerPiece) }

    val errQty = stringResource(R.string.error_quantity_invalid)
    val parsedQty = NutritionCalculator.parsePositiveQuantity(quantityText)
    val scaledNutrition = remember(calculationFood, parsedQty, selectedUnit) {
        NutritionCalculator.calculateForFood(calculationFood, parsedQty ?: 0.0, selectedUnit)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(0.dp),
            color = MaterialTheme.colorScheme.surface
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = food.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (food.isSample) SampleTag()
                    }
                    val metaParts = listOfNotNull(
                        food.brand?.takeIf { it.isNotBlank() },
                        food.category.takeIf { it.isNotBlank() },
                        stringResource(food.dataSource.labelRes())
                    )
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!food.barcode.isNullOrBlank()) {
                        Text(
                            text = "EAN: ${food.barcode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    }
                }

                IconButton(onClick = { onToggleFavorite(food) }) {
                    Icon(
                        imageVector = if (food.isFavorite) MorsiIcons.StarFilled else MorsiIcons.StarOutline,
                        contentDescription = stringResource(
                            if (food.isFavorite) R.string.foods_favorite_remove else R.string.foods_favorite_add
                        ),
                        tint = if (food.isFavorite) MorsiFavorite else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                }
            }

            NutritionSummaryPreviewCard(
                title = stringResource(R.string.label_per_100, food.measurementUnit.symbol),
                values = food.nutritionPer100
            )

            Text(
                text = stringResource(R.string.action_add_to_diary),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            MealTypeSelectorRow(
                selectedMeal = selectedMeal,
                onSelect = { selectedMeal = it }
            )

            if (portions.isNotEmpty()) {
                Text("Porzioni personalizzate", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                portions.forEach { portion ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { selectedPortion = portion; selectedUnit = MeasurementUnit.PIECE },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, if (selectedPortion?.id == portion.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        ) { Text("${portion.name} · ${NutritionCalculator.formatGrams(portion.grams)} g", color = if (selectedPortion?.id == portion.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }
                        TextButton(onClick = {
                            if (selectedPortion?.id == portion.id) {
                                selectedPortion = null
                                selectedUnit = if (food.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit
                            }
                            onDeletePortion(portion)
                        }) { Text("Elimina", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            Text("Aggiungi una porzione", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                MorsiTextField(value = portionName, onValueChange = { portionName = it }, label = "Nome (es. fetta)", modifier = Modifier.weight(1f))
                MorsiTextField(value = portionGrams, onValueChange = { portionGrams = it }, label = "Grammi", suffix = "g", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(0.8f))
            }
            OutlinedButton(onClick = {
                val grams = NutritionCalculator.parsePositiveQuantity(portionGrams)
                if (portionName.isNotBlank() && grams != null && grams <= 100000.0) {
                    onSavePortion(FoodPortion(id = "", foodId = food.id, name = portionName.trim(), grams = grams))
                    portionName = ""; portionGrams = ""; errorMessage = null
                } else errorMessage = "Inserisci un nome e un peso valido (in grammi)."
            }, modifier = Modifier.fillMaxWidth()) { Text("Salva porzione") }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MorsiTextField(
                    value = quantityText,
                    onValueChange = {
                        quantityText = it
                        errorMessage = null
                    },
                    label = stringResource(R.string.entry_quantity_label),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                UnitChipSelector(
                    units = NutritionCalculator.compatibleUnits(food.measurementUnit, measurementSystem) +
                        if (food.gramsPerPiece != null || selectedPortion != null) listOf(MeasurementUnit.PIECE) else emptyList(),
                    selectedUnit = selectedUnit,
                    onSelect = { selectedUnit = it; if (it != MeasurementUnit.PIECE) selectedPortion = null }
                )
            }

            NutritionSummaryPreviewCard(
                title = stringResource(
                    R.string.entry_calculated_preview,
                    NutritionCalculator.formatQuantity(parsedQty ?: 0.0, selectedUnit)
                ),
                values = scaledNutrition
            )

            if (errorMessage != null) {
                Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val qty = NutritionCalculator.parsePositiveQuantity(quantityText)
                    if (qty == null) {
                        errorMessage = errQty
                        return@Button
                    }
                    onAddToDiary(food, selectedMeal, qty, selectedUnit, selectedPortion?.grams)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_add_to_diary),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            if (selectedPortion == null) OutlinedButton(
                onClick = {
                    val qty = NutritionCalculator.parsePositiveQuantity(quantityText)
                    if (qty == null) {
                        errorMessage = errQty
                        return@OutlinedButton
                    }
                    onSaveShortcut(food, qty, selectedUnit)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = MorsiIcons.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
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
                    onClick = { onEdit(food) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = MorsiIcons.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = stringResource(R.string.action_edit), color = MaterialTheme.colorScheme.onSurface)
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = MorsiIcons.Trash,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = stringResource(R.string.action_delete))
                }
            }
        }
    }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.foods_delete_confirm_title), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.foods_delete_confirm_body), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(food)
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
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
fun FoodEditorSheet(
    existingFood: Food?,
    defaultSolidUnit: MeasurementUnit,
    onDismiss: () -> Unit,
    onSave: (Food) -> Unit
) {
    val isEditing = existingFood != null

    var name by remember(existingFood) { mutableStateOf(existingFood?.name ?: "") }
    var brand by remember(existingFood) { mutableStateOf(existingFood?.brand ?: "") }
    var category by remember(existingFood) { mutableStateOf(existingFood?.category ?: "Altro") }
    var barcode by remember(existingFood) { mutableStateOf(existingFood?.barcode ?: "") }
    var baseUnit by remember(existingFood, defaultSolidUnit) {
        mutableStateOf(existingFood?.measurementUnit ?: defaultSolidUnit.baseUnit)
    }
    var caloriesText by remember(existingFood) {
        mutableStateOf(existingFood?.let { NutritionCalculator.formatEditableNumber(it.caloriesPer100) } ?: "")
    }
    var proteinText by remember(existingFood) {
        mutableStateOf(existingFood?.let { NutritionCalculator.formatEditableNumber(it.proteinPer100) } ?: "0")
    }
    var carbsText by remember(existingFood) {
        mutableStateOf(existingFood?.let { NutritionCalculator.formatEditableNumber(it.carbohydratesPer100) } ?: "0")
    }
    var fatText by remember(existingFood) {
        mutableStateOf(existingFood?.let { NutritionCalculator.formatEditableNumber(it.fatPer100) } ?: "0")
    }
    var gramsPerPieceText by remember(existingFood) {
        mutableStateOf(existingFood?.gramsPerPiece?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errName = stringResource(R.string.error_name_required)
    val errNum = stringResource(R.string.error_number_invalid)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(0.dp),
            color = MaterialTheme.colorScheme.surface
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
                        if (isEditing) R.string.foods_edit_food else R.string.foods_new_food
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
                label = stringResource(R.string.entry_name_label)
            )
            MorsiTextField(
                value = brand,
                onValueChange = { brand = it },
                label = stringResource(R.string.foods_brand_label)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorsiTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = stringResource(R.string.foods_category_label),
                    modifier = Modifier.weight(1f)
                )
                MorsiTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = stringResource(R.string.foods_barcode_label),
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = stringResource(R.string.entry_values_per_100_hint, baseUnit.symbol),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            UnitChipSelector(
                units = NutritionCalculator.baseUnits(),
                selectedUnit = baseUnit,
                onSelect = { baseUnit = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorsiTextField(
                    value = caloriesText,
                    onValueChange = {
                        caloriesText = it
                        errorMessage = null
                    },
                    label = stringResource(R.string.macro_calories),
                    suffix = stringResource(R.string.unit_kcal),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                MorsiTextField(
                    value = proteinText,
                    onValueChange = {
                        proteinText = it
                        errorMessage = null
                    },
                    label = stringResource(R.string.macro_protein),
                    suffix = "g",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorsiTextField(
                    value = carbsText,
                    onValueChange = {
                        carbsText = it
                        errorMessage = null
                    },
                    label = stringResource(R.string.macro_carbs),
                    suffix = "g",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                MorsiTextField(
                    value = fatText,
                    onValueChange = {
                        fatText = it
                        errorMessage = null
                    },
                    label = stringResource(R.string.macro_fat),
                    suffix = "g",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }

            MorsiTextField(
                value = gramsPerPieceText,
                onValueChange = {
                    gramsPerPieceText = it
                    errorMessage = null
                },
                label = "Peso per pezzo (opzionale)",
                suffix = "g",
                keyboardType = KeyboardType.Decimal
            )

            if (errorMessage != null) {
                Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        errorMessage = errName
                        return@Button
                    }
                    val kcal = NutritionCalculator.parseNonNegativeDecimal(caloriesText)
                    val p = NutritionCalculator.parseNonNegativeDecimal(proteinText)
                    val c = NutritionCalculator.parseNonNegativeDecimal(carbsText)
                    val f = NutritionCalculator.parseNonNegativeDecimal(fatText)
                    if (kcal == null || p == null || c == null || f == null) {
                        errorMessage = errNum
                        return@Button
                    }
                    val gramsPerPiece = if (gramsPerPieceText.isBlank()) null
                        else NutritionCalculator.parsePositiveQuantity(gramsPerPieceText)?.takeIf { it <= 100000.0 }
                    if (gramsPerPieceText.isNotBlank() && gramsPerPiece == null) {
                        errorMessage = "Inserisci un peso per pezzo valido in grammi."
                        return@Button
                    }
                    val now = System.currentTimeMillis()
                    onSave(
                        Food(
                            id = existingFood?.id ?: "",
                            name = trimmedName,
                            brand = brand.trim().takeIf { it.isNotEmpty() },
                            category = category.trim().ifEmpty { "Altro" },
                            barcode = barcode.trim().takeIf { it.isNotEmpty() },
                            externalId = existingFood?.externalId,
                            caloriesPer100 = kcal,
                            proteinPer100 = p,
                            carbohydratesPer100 = c,
                            fatPer100 = f,
                            measurementUnit = baseUnit,
                            dataSource = if (existingFood?.dataSource == FoodDataSource.SAMPLE) {
                                FoodDataSource.USER
                            } else {
                                existingFood?.dataSource ?: FoodDataSource.USER
                            },
                            isUserCreated = true,
                            isFavorite = existingFood?.isFavorite ?: false,
                            createdAt = existingFood?.createdAt ?: now,
                            updatedAt = now,
                            gramsPerPiece = gramsPerPiece
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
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
}
