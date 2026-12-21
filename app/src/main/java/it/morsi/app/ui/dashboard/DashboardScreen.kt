package it.morsi.app.ui.dashboard

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import it.morsi.app.R
import it.morsi.app.domain.model.Food
import it.morsi.app.data.repository.IngredientInput
import it.morsi.app.domain.model.FrequentFood
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealTemplate
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.NutritionValues
import it.morsi.app.domain.model.Recipe
import it.morsi.app.data.remote.FoodVisionResult
import it.morsi.app.ui.catalog.RecipeIngredientsSheet
import it.morsi.app.ui.components.DailySummaryCard
import it.morsi.app.ui.components.DashboardHeader
import it.morsi.app.ui.components.MealSectionCard
import it.morsi.app.ui.components.MealsSectionHeader
import it.morsi.app.ui.components.QuickAddSection
import it.morsi.app.ui.components.MorsiIcons
import it.morsi.app.ui.theme.MorsiOnSage
import it.morsi.app.ui.theme.MorsiSage
import it.morsi.app.ui.theme.MorsiTextPrimary
import it.morsi.app.ui.theme.MorsiTextSecondary
import it.morsi.app.ui.theme.MorsiTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class DiaryUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val entries: List<MealEntry> = emptyList(),
    val catalogFoods: List<Food> = emptyList(),
    val frequentFoods: List<FrequentFood> = emptyList(),
    val frequentFoodsByMeal: Map<MealType, List<FrequentFood>> = emptyMap(),
    val recipes: List<Recipe> = emptyList(),
    val templates: List<MealTemplate> = emptyList(),
    val defaultSolidUnit: MeasurementUnit = MeasurementUnit.G,
    val defaultLiquidUnit: MeasurementUnit = MeasurementUnit.ML,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC
) {
    val entriesByMeal: Map<MealType, List<MealEntry>>
        get() = MealType.ordered.associateWith { type ->
            entries.filter { it.mealType == type }
        }

    val totals: NutritionValues
        get() = entries.fold(NutritionValues.ZERO) { acc, entry -> acc + entry.nutrition }

    val loggedMealCount: Int
        get() = entries.map { it.mealType }.toSet().size
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiarioScreen(
    state: DiaryUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onReturnToday: () -> Unit,
    onAddCatalogEntry: (Food, MealType, Double, MeasurementUnit, Boolean) -> Unit,
    onSaveManualEntry: (
        existingEntry: MealEntry?,
        name: String,
        mealType: MealType,
        quantity: Double,
        unit: MeasurementUnit,
        caloriesPer100: Double,
        proteinPer100: Double,
        carbsPer100: Double,
        fatPer100: Double,
        baseUnit: MeasurementUnit,
        saveToCatalog: Boolean,
        saveShortcut: Boolean
    ) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onQuickAddFrequent: (FrequentFood, MealType) -> Unit,
    onApplyTemplate: (MealTemplate, MealType) -> Unit,
    onRemoveTemplate: (MealTemplate) -> Unit,
    onAnalyzePhoto: suspend (Bitmap) -> FoodVisionResult = { throw IllegalStateException("Riconoscimento AI non configurato.") },
    onSearchCatalog: (String) -> Unit = {},
    onSaveAiRecipe: (String, List<IngredientInput>, MealType) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var editorMealType by remember { mutableStateOf<MealType?>(null) }
    var editingEntry by remember { mutableStateOf<MealEntry?>(null) }
    var quickFrequentTarget by remember { mutableStateOf<FrequentFood?>(null) }
    var quickTemplateTarget by remember { mutableStateOf<MealTemplate?>(null) }
    var detailRecipe by remember { mutableStateOf<Recipe?>(null) }

    val isToday = state.selectedDate == LocalDate.now()
    val entriesByMeal = remember(state.entries) { state.entriesByMeal }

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
                item(key = "header") {
                    DashboardHeader(
                        date = state.selectedDate,
                        isToday = isToday,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        onPickDate = { showDatePicker = true },
                        onReturnToday = onReturnToday
                    )
                }

                item(key = "summary_spacer") {
                    Spacer(modifier = Modifier.height(4.dp))
                }

                item(key = "summary_card") {
                    DailySummaryCard(
                        totals = state.totals,
                        entryCount = state.entries.size
                    )
                }

                item(key = "meals_header") {
                    MealsSectionHeader(
                        loggedCount = state.loggedMealCount,
                        totalCount = MealType.ordered.size,
                        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
                    )
                }

                items(
                    items = MealType.ordered,
                    key = { it.name }
                ) { mealType ->
                    MealSectionCard(
                        mealType = mealType,
                        entries = entriesByMeal[mealType].orEmpty(),
                        onAddClick = { selectedMeal ->
                            editingEntry = null
                            editorMealType = selectedMeal
                        },
                        onEntryClick = { entry ->
                            val linkedRecipe = entry.recipeId?.let { id -> state.recipes.firstOrNull { it.id == id } }
                            if (linkedRecipe != null) {
                                detailRecipe = linkedRecipe
                            } else {
                                editingEntry = entry
                                editorMealType = entry.mealType
                            }
                        }
                    )
                }

                item(key = "quick_add") {
                    QuickAddSection(
                        frequentFoods = state.frequentFoods,
                        frequentFoodsByMeal = state.frequentFoodsByMeal,
                        templates = state.templates,
                        onFrequentClick = { quickFrequentTarget = it },
                        onTemplateClick = { quickTemplateTarget = it },
                        onRemoveTemplate = onRemoveTemplate,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingEntry = null
                editorMealType = MealType.COLAZIONE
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
                    text = stringResource(R.string.action_add_food),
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

    if (showDatePicker) {
        val initialMillis = remember(state.selectedDate) {
            state.selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onSelectDate(picked)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(text = stringResource(R.string.action_confirm), color = MorsiSage)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = stringResource(R.string.action_cancel), color = MorsiTextSecondary)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MorsiTextPrimary,
                    headlineContentColor = MorsiTextPrimary,
                    selectedDayContainerColor = MorsiSage,
                    selectedDayContentColor = MorsiOnSage,
                    todayContentColor = MorsiSage,
                    todayDateBorderColor = MorsiSage
                )
            )
        }
    }

    editorMealType?.let { targetMeal ->
        EntryEditorSheet(
            initialMealType = targetMeal,
            existingEntry = editingEntry,
            catalogFoods = state.catalogFoods,
            defaultSolidUnit = state.defaultSolidUnit,
            defaultLiquidUnit = state.defaultLiquidUnit,
            measurementSystem = state.measurementSystem,
            onDismiss = {
                editorMealType = null
                editingEntry = null
            },
            onSaveCatalogEntry = { food, meal, qty, unit, saveShortcut ->
                onAddCatalogEntry(food, meal, qty, unit, saveShortcut)
                editorMealType = null
                editingEntry = null
            },
            onSaveManualEntry = { existing, name, meal, qty, unit, kcal, p, c, g, base, toCatalog, shortcut ->
                onSaveManualEntry(
                    existing, name, meal, qty, unit, kcal, p, c, g, base, toCatalog, shortcut
                )
                editorMealType = null
                editingEntry = null
            },
            onDeleteEntry = { id ->
                onDeleteEntry(id)
                editorMealType = null
                editingEntry = null
            },
            onAnalyzePhoto = onAnalyzePhoto,
            onSearchCatalog = onSearchCatalog,
            onSaveAiRecipe = onSaveAiRecipe
        )
    }

    quickFrequentTarget?.let { item ->
        MealPickerDialog(
            title = item.food.name,
            subtitle = stringResource(R.string.entry_meal_label),
            onSelectMeal = { meal ->
                onQuickAddFrequent(item, meal)
                quickFrequentTarget = null
            },
            onDismiss = { quickFrequentTarget = null }
        )
    }

    detailRecipe?.let { recipe ->
        RecipeIngredientsSheet(
            recipe = recipe,
            onDismiss = { detailRecipe = null }
        )
    }

    quickTemplateTarget?.let { template ->
        MealPickerDialog(
            title = template.name,
            subtitle = stringResource(R.string.entry_meal_label),
            onSelectMeal = { meal ->
                onApplyTemplate(template, meal)
                quickTemplateTarget = null
            },
            onDismiss = { quickTemplateTarget = null }
        )
    }
}

@Preview(
    name = "Diario (Vuoto)",
    showBackground = true,
    backgroundColor = 0xFF121413,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun DiarioEmptyPreview() {
    MorsiTheme {
        DiarioScreen(
            state = DiaryUiState(selectedDate = LocalDate.of(2026, 12, 20)),
            onPreviousDay = {},
            onNextDay = {},
            onSelectDate = {},
            onReturnToday = {},
            onAddCatalogEntry = { _, _, _, _, _ -> },
            onSaveManualEntry = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDeleteEntry = {},
            onQuickAddFrequent = { _, _ -> },
            onApplyTemplate = { _, _ -> },
            onRemoveTemplate = {}
        )
    }
}
