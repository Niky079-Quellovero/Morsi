package it.morsi.app.ui.dashboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.content.Context
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.morsi.app.R
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.SyncStatus
import it.morsi.app.data.repository.IngredientInput
import it.morsi.app.ui.catalog.RecipeEditorSheet
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.UnitDimension
import it.morsi.app.domain.model.NutritionCalculator
import it.morsi.app.domain.model.NutritionValues
import it.morsi.app.ui.components.MealTypeSelectorRow
import it.morsi.app.ui.components.MorsiIcons
import it.morsi.app.ui.components.MorsiTextField
import it.morsi.app.ui.components.NutritionSummaryPreviewCard
import it.morsi.app.ui.components.SampleTag
import it.morsi.app.ui.components.SegmentedToggleRow
import it.morsi.app.ui.components.UnitChipSelector
import it.morsi.app.data.remote.FoodVisionResult
import it.morsi.app.data.remote.FoodVisionSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private data class AiFoodDraft(
    val food: Food,
    val quantityText: String,
    val unit: MeasurementUnit,
    val gramsPerPieceText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditorSheet(
    initialMealType: MealType,
    existingEntry: MealEntry?,
    catalogFoods: List<Food>,
    recentFoods: List<Food> = emptyList(),
    defaultSolidUnit: MeasurementUnit,
    defaultLiquidUnit: MeasurementUnit,
    measurementSystem: MeasurementSystem,
    onDismiss: () -> Unit,
    onSaveCatalogEntry: (Food, MealType, Double, MeasurementUnit, Boolean) -> Unit,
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
        saveAsFavorite: Boolean
    ) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onAnalyzePhoto: suspend (Bitmap, List<Food>) -> FoodVisionResult,
    onSearchCatalog: (String) -> Unit,
    onSaveAiRecipe: (String, List<IngredientInput>, MealType) -> Unit
) {
    var aiRecipeSuggestion by remember { mutableStateOf<FoodVisionSuggestion?>(null) }
    val isEditing = existingEntry != null

    var modeIndex by remember(existingEntry) {
        mutableIntStateOf(if (isEditing) 1 else 0)
    }
    var mealType by remember(existingEntry, initialMealType) {
        mutableStateOf(existingEntry?.mealType ?: initialMealType)
    }

    // Catalog picker state
    var catalogSearch by remember { mutableStateOf("") }
    var selectedFood by remember { mutableStateOf<Food?>(null) }
    var selectedCatalogFoods by remember { mutableStateOf<Map<String, AiFoodDraft>>(emptyMap()) }
    var catalogWizardStep by remember(existingEntry) { mutableIntStateOf(if (existingEntry == null) -1 else 0) }

    // Manual / edit fields
    var name by remember(existingEntry) { mutableStateOf(existingEntry?.displayName ?: "") }
    var quantityText by remember(existingEntry, measurementSystem) {
        mutableStateOf(
            existingEntry?.let { NutritionCalculator.formatEditableNumber(it.quantity) } ?: if (measurementSystem == MeasurementSystem.METRIC) "100" else "1"
        )
    }
    var selectedUnit by remember(existingEntry, defaultSolidUnit, defaultLiquidUnit, measurementSystem) {
        mutableStateOf(existingEntry?.measurementUnit ?: defaultSolidUnit)
    }
    var baseUnit by remember(existingEntry, defaultSolidUnit) {
        mutableStateOf(existingEntry?.baseUnit ?: defaultSolidUnit.baseUnit)
    }
    var caloriesText by remember(existingEntry) {
        mutableStateOf(existingEntry?.let { NutritionCalculator.formatEditableNumber(it.caloriesPer100) } ?: "")
    }
    var proteinText by remember(existingEntry) {
        mutableStateOf(existingEntry?.let { NutritionCalculator.formatEditableNumber(it.proteinPer100) } ?: "0")
    }
    var carbsText by remember(existingEntry) {
        mutableStateOf(existingEntry?.let { NutritionCalculator.formatEditableNumber(it.carbohydratesPer100) } ?: "0")
    }
    var fatText by remember(existingEntry) {
        mutableStateOf(existingEntry?.let { NutritionCalculator.formatEditableNumber(it.fatPer100) } ?: "0")
    }
    var saveAsFavorite by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var photoStatus by remember { mutableStateOf("") }
    var photoDishName by remember { mutableStateOf<String?>(null) }
    var photoBusy by remember { mutableStateOf(false) }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var photoSuggestions by remember { mutableStateOf<List<FoodVisionSuggestion>>(emptyList()) }
    var selectedAiFoods by remember { mutableStateOf<Map<Int, AiFoodDraft>>(emptyMap()) }
    var showSaveSelectedRecipe by remember { mutableStateOf(false) }
    var saveCatalogSelectionAsRecipe by remember { mutableStateOf(false) }
    var selectedRecipeName by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    fun analyzeBitmap(bitmap: Bitmap?) {
        if (bitmap == null) {
            photoStatus = "Foto non acquisita."
            photoSuggestions = emptyList()
            selectedAiFoods = emptyMap()
            photoDishName = null
            return
        }
        coroutineScope.launch {
            photoBusy = true
            photoStatus = "Analisi AI in corso…"
            photoSuggestions = emptyList()
            selectedAiFoods = emptyMap()
            photoDishName = null
            try {
                val result = onAnalyzePhoto(bitmap, catalogFoods)
                photoSuggestions = result.foods
                photoDishName = result.dishName
                photoStatus = when {
                    result.foods.isNotEmpty() -> "Controlla i suggerimenti e verifica gli eventuali risultati del catalogo."
                    result.message.isNotBlank() -> result.message
                    else -> "Non ho riconosciuto alimenti con sufficiente chiarezza. Puoi cercarli manualmente."
                }
            } catch (error: Exception) {
                photoStatus = error.message ?: "Analisi non disponibile. Puoi continuare manualmente."
            } finally {
                photoBusy = false
            }
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        analyzeBitmap(bitmap)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) {
            photoStatus = "Nessuna immagine selezionata."
        } else {
            coroutineScope.launch {
                photoBusy = true
                photoStatus = "Caricamento immagine…"
                try {
                    val bitmap = withContext(Dispatchers.IO) { decodeGalleryImage(context, uri) }
                    if (bitmap == null) {
                        photoStatus = "Non è stato possibile aprire questa immagine."
                        photoBusy = false
                    } else {
                        photoBusy = false
                        analyzeBitmap(bitmap)
                    }
                } catch (error: Exception) {
                    photoBusy = false
                    photoStatus = error.message ?: "Impossibile leggere l'immagine selezionata."
                }
            }
        }
    }

    if (showSaveSelectedRecipe) {
        AlertDialog(
            onDismissRequest = { showSaveSelectedRecipe = false },
            title = { Text("Salva come ricetta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Le quantità selezionate verranno salvate come ingredienti della ricetta.")
                    MorsiTextField(
                        value = selectedRecipeName,
                        onValueChange = { selectedRecipeName = it },
                        label = "Nome ricetta"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = selectedRecipeName.trim()
                    val selectedDrafts = selectedCatalogFoods.values + selectedAiFoods.values
                    val ingredients = selectedDrafts.mapNotNull { draft ->
                        val quantity = NutritionCalculator.parsePositiveQuantity(draft.quantityText) ?: return@mapNotNull null
                        val unit = if (draft.unit == MeasurementUnit.PIECE) MeasurementUnit.G else draft.unit
                        val normalizedQuantity = if (draft.unit == MeasurementUnit.PIECE) {
                            val grams = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText) ?: return@mapNotNull null
                            quantity * grams
                        } else quantity
                        IngredientInput(draft.food.id, normalizedQuantity, unit)
                    }
                    if (name.isNotBlank() && ingredients.size == selectedDrafts.size && ingredients.isNotEmpty()) {
                        onSaveAiRecipe(name, ingredients, mealType)
                        showSaveSelectedRecipe = false
                        onDismiss()
                    }
                }) { Text("Salva ricetta") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveSelectedRecipe = false }) { Text("Annulla") }
            }
        )
    }

    val errName = stringResource(R.string.error_name_required)
    val errQty = stringResource(R.string.error_quantity_invalid)
    val errNum = stringResource(R.string.error_number_invalid)
    val errFood = stringResource(R.string.error_no_food_selected)

    val filteredFoods = remember(catalogFoods, catalogSearch) {
        val q = catalogSearch.trim().lowercase()
        if (q.isEmpty()) catalogFoods
        else catalogFoods.filter {
            it.name.lowercase().contains(q) || (it.brand?.lowercase()?.contains(q) == true)
        }
    }

    val previewValues: NutritionValues = remember(
        modeIndex, selectedFood, existingEntry, quantityText, selectedUnit, caloriesText, proteinText, carbsText, fatText
    ) {
        val qty = NutritionCalculator.parsePositiveQuantity(quantityText) ?: 0.0
        if (modeIndex == 0 && selectedFood != null) {
            NutritionCalculator.calculateForFood(selectedFood!!, qty, selectedUnit)
        } else {
            NutritionCalculator.calculateForQuantity(
                caloriesPer100 = NutritionCalculator.parseNonNegativeDecimal(caloriesText) ?: 0.0,
                proteinPer100 = NutritionCalculator.parseNonNegativeDecimal(proteinText) ?: 0.0,
                carbsPer100 = NutritionCalculator.parseNonNegativeDecimal(carbsText) ?: 0.0,
                fatPer100 = NutritionCalculator.parseNonNegativeDecimal(fatText) ?: 0.0,
                quantity = if (selectedUnit == MeasurementUnit.PIECE) qty * (existingEntry?.gramsPerPiece ?: 0.0) else qty,
                unit = if (selectedUnit == MeasurementUnit.PIECE) MeasurementUnit.G else selectedUnit
            )
        }
    }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Aggiungi una foto") },
            text = { Text("Vuoi scattare una nuova foto oppure scegliere un'immagine già presente sul dispositivo?") },
            confirmButton = {
                TextButton(onClick = {
                    showPhotoSourceDialog = false
                    photoLauncher.launch(null)
                }) { Text("Scatta una foto") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showPhotoSourceDialog = false
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Galleria") }
                    TextButton(onClick = { showPhotoSourceDialog = false }) { Text("Annulla") }
                }
            }
        )
    }

    BackHandler(
        enabled = !isEditing && catalogWizardStep >= 0,
        onBack = {
            catalogWizardStep = when (catalogWizardStep) {
                2 -> 1
                1 -> 0
                0 -> -1
                else -> catalogWizardStep
            }
        }
    )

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (isEditing) R.string.entry_edit_title else R.string.entry_add_title
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (!isEditing && (modeIndex != 0 || catalogWizardStep == -1)) {
                OutlinedButton(
                    onClick = { showPhotoSourceDialog = true },
                    enabled = !photoBusy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Icon(imageVector = MorsiIcons.NavFoods, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(if (photoBusy) "Analisi in corso…" else "Foto o galleria", modifier = Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    "La foto viene inviata al server Morsi e a Google Gemini per l'analisi. Con il piano gratuito Google può usare i contenuti per migliorare i propri prodotti. Morsi non conserva la foto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
                if (photoDishName != null) {
                    Text("Pietanza possibile: $photoDishName", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                if (photoStatus.isNotBlank()) {
                    Text(photoStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (photoSuggestions.isNotEmpty()) {
                    Text(
                        "Seleziona gli alimenti riconosciuti",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Puoi selezionarne più di uno. Le quantità restano indipendenti.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    photoSuggestions.forEachIndexed { index, suggestion ->
                        val match = (suggestion.localMatches.firstOrNull() ?: suggestion.catalogMatches.firstOrNull())
                        val existing = match?.let { candidate -> catalogFoods.firstOrNull { it.id == candidate.id } }
                        val candidateFood = remember(suggestion, match, existing) {
                            if (existing != null) {
                                existing.copy(
                                    gramsPerPiece = existing.gramsPerPiece
                                        ?: match?.gramsPerPiece
                                        ?: suggestion.gramsPerPiece
                                )
                            } else if (match != null) {
                                val unit = if (match.measurementUnit == "ML") MeasurementUnit.ML else MeasurementUnit.G
                                val source = runCatching { FoodDataSource.valueOf(match.dataSource) }
                                    .getOrDefault(if (match.isUserCreated) FoodDataSource.USER else FoodDataSource.SERVER)
                                val now = System.currentTimeMillis()
                                Food(
                                    id = match.id,
                                    name = match.name,
                                    brand = match.brand,
                                    category = match.category.ifBlank { "Catalogo" },
                                    barcode = match.barcode,
                                    externalId = match.sourceId,
                                    caloriesPer100 = match.caloriesPer100,
                                    proteinPer100 = match.proteinPer100,
                                    carbohydratesPer100 = match.carbsPer100,
                                    fatPer100 = match.fatPer100,
                                    measurementUnit = unit,
                                    dataSource = source,
                                    isUserCreated = match.isUserCreated,
                                    createdAt = now,
                                    updatedAt = now,
                                    syncStatus = if (match.isUserCreated) SyncStatus.LOCAL_ONLY else SyncStatus.SYNCED,
                                    gramsPerPiece = match.gramsPerPiece ?: suggestion.gramsPerPiece
                                )
                            } else {
                                val now = System.currentTimeMillis()
                                Food(
                                    id = "ai-${suggestion.name.lowercase().hashCode()}-$index",
                                    name = suggestion.name,
                                    brand = suggestion.brand,
                                    category = "Riconoscimento AI",
                                    caloriesPer100 = suggestion.caloriesPer100 ?: 0.0,
                                    proteinPer100 = suggestion.proteinPer100 ?: 0.0,
                                    carbohydratesPer100 = suggestion.carbsPer100 ?: 0.0,
                                    fatPer100 = suggestion.fatPer100 ?: 0.0,
                                    measurementUnit = MeasurementUnit.G,
                                    dataSource = FoodDataSource.SERVER,
                                    isUserCreated = false,
                                    createdAt = now,
                                    updatedAt = now,
                                    syncStatus = SyncStatus.LOCAL_ONLY,
                                    gramsPerPiece = suggestion.gramsPerPiece
                                )
                            }
                        }
                        val draft = selectedAiFoods[index]
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (draft != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (draft != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = draft != null,
                                        enabled = match != null || listOf(suggestion.caloriesPer100, suggestion.proteinPer100, suggestion.carbsPer100, suggestion.fatPer100).all { it != null },
                                        onCheckedChange = { checked ->
                                            selectedAiFoods = if (checked) {
                                                selectedAiFoods + (index to AiFoodDraft(candidateFood, "100", candidateFood.measurementUnit, candidateFood.gramsPerPiece?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()))
                                            } else {
                                                selectedAiFoods - index
                                            }
                                        }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(candidateFood.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            when {
                                                suggestion.nutritionSource == "local_catalog" || match != null -> "Valori da catalogo"
                                                suggestion.nutritionSource == "web_verified" -> "Valori verificati da fonte web"
                                                else -> "Stima AI: verifica i valori"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("${suggestion.confidence.times(100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    "${candidateFood.caloriesPer100.toInt()} kcal · P ${candidateFood.proteinPer100.toInt()} g · C ${candidateFood.carbohydratesPer100.toInt()} g · G ${candidateFood.fatPer100.toInt()} g / 100 ${candidateFood.measurementUnit.symbol}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (suggestion.nutritionNote.isNotBlank()) {
                                    Text(suggestion.nutritionNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (draft != null) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MorsiTextField(
                                            value = draft.quantityText,
                                            onValueChange = { value ->
                                                selectedAiFoods = selectedAiFoods + (index to draft.copy(quantityText = value))
                                            },
                                            label = "Quantità",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        UnitChipSelector(
                                            units = NutritionCalculator.compatibleUnits(candidateFood.measurementUnit.baseUnit, measurementSystem) +
                                                if ((NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText) ?: 0.0) > 0.0) listOf(MeasurementUnit.PIECE) else emptyList(),
                                            selectedUnit = draft.unit,
                                            onSelect = { unit ->
                                                selectedAiFoods = selectedAiFoods + (index to draft.copy(unit = unit))
                                            }
                                        )
                                    }
                                    if (candidateFood.measurementUnit.baseDimension == UnitDimension.MASS) {
                                        Text(
                                            if (draft.gramsPerPieceText.isBlank()) "Peso unitario non disponibile: puoi inserirlo se lo conosci o usare una stima." else "Peso di un pezzo modificabile (g).",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        MorsiTextField(
                                            value = draft.gramsPerPieceText,
                                            onValueChange = { value ->
                                                selectedAiFoods = selectedAiFoods + (index to draft.copy(
                                                    gramsPerPieceText = value,
                                                    unit = if (value.isBlank()) draft.unit.takeUnless { it == MeasurementUnit.PIECE } ?: MeasurementUnit.G else draft.unit
                                                ))
                                            },
                                            label = "Peso di 1 pezzo (g)",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    val qty = NutritionCalculator.parsePositiveQuantity(draft.quantityText)
                                    if (qty != null) {
                                        val gramsPerPiece = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)
                                        val draftFood = candidateFood.copy(gramsPerPiece = gramsPerPiece)
                                        val values = NutritionCalculator.calculateForFood(draftFood, qty, draft.unit)
                                        Text(
                                            "Per questa quantità: ${values.calories.roundToInt()} kcal",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        if (suggestion.webLookup == "verified_product") {
                            suggestion.webSources.forEach { source ->
                                TextButton(onClick = { runCatching { uriHandler.openUri(source.url) } }) {
                                    Text("Fonte: ${source.title}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (suggestion.ingredients.isNotEmpty()) {
                            Text(
                                "Ingredienti riconosciuti: ${suggestion.ingredients.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (suggestion.caloriesPer100 == null || suggestion.proteinPer100 == null || suggestion.carbsPer100 == null || suggestion.fatPer100 == null) {
                            TextButton(onClick = {
                                name = suggestion.name
                                modeIndex = 1
                                selectedFood = null
                                quantityText = "100"
                                selectedUnit = MeasurementUnit.G
                                baseUnit = MeasurementUnit.G
                                caloriesText = suggestion.caloriesPer100?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()
                                proteinText = suggestion.proteinPer100?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()
                                carbsText = suggestion.carbsPer100?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()
                                fatText = suggestion.fatPer100?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()
                                photoStatus = "Inserimento manuale: completa i valori nutrizionali prima di salvare."
                            }) { Text("Completa manualmente") }
                        }
                        TextButton(onClick = { aiRecipeSuggestion = suggestion }) {
                            Text("Crea ricetta con quantità per ingrediente")
                        }
                    }
                    if (selectedAiFoods.isNotEmpty()) {
                        val selectedNutrition = selectedAiFoods.values.fold(NutritionValues.ZERO) { total, draft ->
                            val qty = NutritionCalculator.parsePositiveQuantity(draft.quantityText) ?: 0.0
                            val grams = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)
                            val food = if (grams != null) draft.food.copy(gramsPerPiece = grams) else draft.food
                            total + NutritionCalculator.calculateForFood(food, qty, draft.unit)
                        }
                        NutritionSummaryPreviewCard(
                            title = "Riepilogo selezione · ${selectedAiFoods.size} alimenti",
                            values = selectedNutrition
                        )
                        Button(
                            onClick = {
                                val valid = selectedAiFoods.values.all { draft ->
                                    NutritionCalculator.parsePositiveQuantity(draft.quantityText) != null &&
                                        (draft.unit != MeasurementUnit.PIECE ||
                                            (NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText) ?: 0.0) > 0.0)
                                }
                                if (!valid) {
                                    errorMessage = "Controlla tutte le quantità e il peso per pezzo."
                                } else {
                                    selectedAiFoods.values.forEach { draft ->
                                        val qty = NutritionCalculator.parsePositiveQuantity(draft.quantityText)!!
                                        val gramsPerPiece = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)
                                        onSaveCatalogEntry(draft.food.copy(gramsPerPiece = gramsPerPiece), mealType, qty, draft.unit, false)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Aggiungi ${selectedAiFoods.size} alimenti selezionati")
                        }
                        OutlinedButton(
                            onClick = {
                                selectedRecipeName = photoDishName?.takeIf { it.isNotBlank() } ?: "Nuova ricetta"
                                showSaveSelectedRecipe = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Salva selezione come ricetta")
                        }
                    }
                }

            if (!isEditing && (modeIndex != 0 || catalogWizardStep == -1)) {
                SegmentedToggleRow(
                    options = listOf(
                        stringResource(R.string.entry_select_from_catalog),
                        stringResource(R.string.entry_mode_manual)
                    ),
                    selectedIndex = modeIndex,
                    onSelect = {
                        modeIndex = it
                        errorMessage = null
                    }
                )
            }

            if (modeIndex != 0 || isEditing || catalogWizardStep == -1) {
            Text(
                text = stringResource(R.string.entry_meal_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MealTypeSelectorRow(
                selectedMeal = mealType,
                onSelect = { mealType = it }
            )
            }

            if (!isEditing && (modeIndex == 0 || catalogWizardStep >= 0)) {
                if (catalogWizardStep == -1) {
                    Text("1 di 4", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Puoi partire dagli alimenti che usi più spesso oppure cercare nel catalogo.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (recentFoods.isNotEmpty()) {
                        Text("Alimenti recenti", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        recentFoods.take(8).forEach { recent ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedCatalogFoods = if (recent.id in selectedCatalogFoods) selectedCatalogFoods - recent.id else selectedCatalogFoods + (recent.id to AiFoodDraft(
                                        recent, "100",
                                        if (recent.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit,
                                        recent.gramsPerPiece?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()
                                    ))
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = recent.id in selectedCatalogFoods,
                                    onCheckedChange = { checked ->
                                        selectedCatalogFoods = if (checked) selectedCatalogFoods + (recent.id to AiFoodDraft(
                                            recent, "100",
                                            if (recent.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit,
                                            recent.gramsPerPiece?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()
                                        )) else selectedCatalogFoods - recent.id
                                    }
                                )
                                Text(recent.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        Text("Non hai ancora alimenti recenti: puoi iniziare direttamente dal catalogo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            modeIndex = 0
                            catalogWizardStep = if (selectedCatalogFoods.isEmpty()) 0 else 1
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(if (selectedCatalogFoods.isEmpty()) "Cerca nel catalogo" else "Continua con gli alimenti selezionati") }
                }
                if (catalogWizardStep == 0) {
                Text("2 di 4", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { catalogWizardStep = -1 }) { Text("← Indietro") }
                MorsiTextField(
                    value = catalogSearch,
                    onValueChange = { catalogSearch = it; onSearchCatalog(it) },
                    label = stringResource(R.string.foods_search_hint)
                )

                if (filteredFoods.isEmpty()) {
                    Text(
                        text = stringResource(R.string.foods_no_results),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredFoods, key = { it.id }) { food ->
                            val isSelected = selectedFood?.id == food.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedFood = food
                                        selectedUnit = if (food.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit
                                        baseUnit = food.measurementUnit.baseUnit
                                        errorMessage = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = food.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (food.isSample) SampleTag()
                                        }
                                        Text(
                                            text = "${NutritionCalculator.formatCalories(food.caloriesPer100)} kcal / 100 ${food.measurementUnit.symbol}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                        )
                                    }
                                    Checkbox(
                                        checked = food.id in selectedCatalogFoods,
                                        onCheckedChange = { checked ->
                                            selectedCatalogFoods = if (checked) selectedCatalogFoods + (food.id to AiFoodDraft(
                                                food,
                                                "100",
                                                if (food.measurementUnit.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit,
                                                food.gramsPerPiece?.let { NutritionCalculator.formatEditableNumber(it) }.orEmpty()
                                            )) else selectedCatalogFoods - food.id
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                }

                if (selectedCatalogFoods.isNotEmpty() && catalogWizardStep == 0) {
                    Text("Selezionati: ${selectedCatalogFoods.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Button(
                        onClick = {
                            modeIndex = 0
                            catalogWizardStep = 1
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Continua alle quantità") }
                }

                if (catalogWizardStep == 1) {
                    Text("3 di 4", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { catalogWizardStep = 0 }) { Text("← Torna alla selezione") }
                    if (selectedCatalogFoods.isEmpty()) {
                        Text("Non hai ancora selezionato alimenti. Torna indietro per aggiungerne.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                    Text("Quantità per alimento · ${selectedCatalogFoods.size} selezionati", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    selectedCatalogFoods.values.toList().forEach { draft ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(draft.food.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                MorsiTextField(
                                    value = draft.quantityText,
                                    onValueChange = { value -> selectedCatalogFoods = selectedCatalogFoods + (draft.food.id to draft.copy(quantityText = value)) },
                                    label = stringResource(R.string.entry_quantity_label),
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.weight(1f)
                                )
                                UnitChipSelector(
                                    units = NutritionCalculator.compatibleUnits(draft.food.measurementUnit, measurementSystem) +
                                        if ((NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText) ?: 0.0) > 0.0) listOf(MeasurementUnit.PIECE) else emptyList(),
                                    selectedUnit = draft.unit,
                                    onSelect = { unit -> selectedCatalogFoods = selectedCatalogFoods + (draft.food.id to draft.copy(unit = unit)) }
                                )
                                TextButton(onClick = { selectedCatalogFoods = selectedCatalogFoods - draft.food.id }) { Text("Rimuovi") }
                            }
                            val itemQuantity = NutritionCalculator.parsePositiveQuantity(draft.quantityText) ?: 0.0
                            val itemGrams = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)
                            val itemNutrition = NutritionCalculator.calculateForFood(draft.food.copy(gramsPerPiece = itemGrams), itemQuantity, draft.unit)
                            NutritionSummaryPreviewCard(
                                title = "${draft.food.name} · ${NutritionCalculator.formatQuantity(itemQuantity, draft.unit)}",
                                values = itemNutrition
                            )
                            if (draft.gramsPerPieceText.isNotBlank() || draft.unit == MeasurementUnit.PIECE) {
                                MorsiTextField(
                                    value = draft.gramsPerPieceText,
                                    onValueChange = { value ->
                                        selectedCatalogFoods = selectedCatalogFoods + (draft.food.id to draft.copy(gramsPerPieceText = value))
                                    },
                                    label = "Peso di un pezzo (g)",
                                    keyboardType = KeyboardType.Decimal
                                )
                            }
                        }
                    }
                    val quantityTotal = selectedCatalogFoods.values.fold(NutritionValues.ZERO) { total, draft ->
                        val qty = NutritionCalculator.parsePositiveQuantity(draft.quantityText) ?: 0.0
                        val grams = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)
                        total + NutritionCalculator.calculateForFood(draft.food.copy(gramsPerPiece = grams), qty, draft.unit)
                    }
                    NutritionSummaryPreviewCard(
                        title = "Totale da aggiungere",
                        values = quantityTotal
                    )
                    Button(
                        onClick = { catalogWizardStep = 2 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Continua al riepilogo") }
                    }
                }

                if (catalogWizardStep == 2) {
                    Text("4 di 4", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { catalogWizardStep = 1 }) { Text("← Modifica quantità") }
                    val multiNutrition = selectedCatalogFoods.values.fold(NutritionValues.ZERO) { total, draft ->
                        val qty = NutritionCalculator.parsePositiveQuantity(draft.quantityText) ?: 0.0
                        val grams = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)
                        total + NutritionCalculator.calculateForFood(draft.food.copy(gramsPerPiece = grams), qty, draft.unit)
                    }
                    Text("Riepilogo finale", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    NutritionSummaryPreviewCard(
                        title = "Totale · ${selectedCatalogFoods.size} alimenti",
                        values = multiNutrition
                    )
                    selectedCatalogFoods.values.forEach { draft ->
                        val qty = NutritionCalculator.parsePositiveQuantity(draft.quantityText) ?: 0.0
                        Text(
                            "${draft.food.name} · ${NutritionCalculator.formatQuantity(qty, draft.unit)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = saveCatalogSelectionAsRecipe,
                            onCheckedChange = {
                                saveCatalogSelectionAsRecipe = it
                                if (it && selectedRecipeName.isBlank()) selectedRecipeName = "Nuova ricetta"
                            }
                        )
                        Text("Salva anche come ricetta personalizzata")
                    }
                    if (saveCatalogSelectionAsRecipe) {
                        MorsiTextField(
                            value = selectedRecipeName,
                            onValueChange = { selectedRecipeName = it },
                            label = "Nome ricetta"
                        )
                    }
                    Button(
                        onClick = {
                            val valid = selectedCatalogFoods.values.all { draft ->
                                (NutritionCalculator.parsePositiveQuantity(draft.quantityText) ?: 0.0) > 0.0 &&
                                    (draft.unit != MeasurementUnit.PIECE || (NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText) ?: 0.0) > 0.0)
                            }
                            if (!valid) {
                                errorMessage = "Controlla quantità e peso per pezzo."
                            } else if (saveCatalogSelectionAsRecipe && selectedRecipeName.isBlank()) {
                                errorMessage = "Inserisci il nome della ricetta."
                            } else {
                                val drafts = selectedCatalogFoods.values.toList()
                                drafts.forEach { draft ->
                                    onSaveCatalogEntry(
                                        draft.food.copy(gramsPerPiece = NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)),
                                        mealType,
                                        NutritionCalculator.parsePositiveQuantity(draft.quantityText)!!,
                                        draft.unit,
                                        false
                                    )
                                }
                                if (saveCatalogSelectionAsRecipe) {
                                    val ingredients = drafts.map { draft ->
                                        val qty = NutritionCalculator.parsePositiveQuantity(draft.quantityText)!!
                                        val normalizedUnit = if (draft.unit == MeasurementUnit.PIECE) MeasurementUnit.G else draft.unit
                                        val normalizedQty = if (draft.unit == MeasurementUnit.PIECE) {
                                            qty * NutritionCalculator.parsePositiveQuantity(draft.gramsPerPieceText)!!
                                        } else qty
                                        IngredientInput(draft.food.id, normalizedQty, normalizedUnit)
                                    }
                                    onSaveAiRecipe(selectedRecipeName.trim(), ingredients, mealType)
                                }
                                selectedCatalogFoods = emptyMap()
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Fine · Aggiungi al diario") }
                    }
                }
            } else {
                MorsiTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = stringResource(R.string.entry_name_label)
                )

                Text(
                    text = stringResource(R.string.entry_values_per_100_hint, baseUnit.symbol),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UnitChipSelector(
                    units = NutritionCalculator.baseUnits(),
                    selectedUnit = baseUnit,
                    onSelect = { newBase ->
                        baseUnit = newBase
                        selectedUnit = if (newBase.baseDimension == UnitDimension.MASS) defaultSolidUnit else defaultLiquidUnit
                    }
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
            }

            if ((modeIndex != 0 && catalogWizardStep < 0) || isEditing) {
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
                    units = NutritionCalculator.compatibleUnits(baseUnit, measurementSystem) +
                        if ((selectedFood?.gramsPerPiece ?: existingEntry?.gramsPerPiece ?: 0.0) > 0.0) listOf(MeasurementUnit.PIECE) else emptyList(),
                    selectedUnit = selectedUnit,
                    onSelect = {
                        selectedUnit = it
                        if (it == MeasurementUnit.PIECE && NutritionCalculator.parsePositiveQuantity(quantityText) == null) {
                            quantityText = "1"
                        }
                    }
                )
            }

            if (selectedUnit == MeasurementUnit.PIECE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val current = NutritionCalculator.parsePositiveQuantity(quantityText) ?: 1.0
                            quantityText = NutritionCalculator.formatEditableNumber((current - 0.25).coerceAtLeast(0.25))
                        },
                        enabled = (NutritionCalculator.parsePositiveQuantity(quantityText) ?: 1.0) > 0.25,
                        modifier = Modifier.weight(0.8f)
                    ) { Text("−") }
                    MorsiTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it; errorMessage = null },
                        label = "Pezzi",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedButton(
                        onClick = {
                            val current = NutritionCalculator.parsePositiveQuantity(quantityText) ?: 1.0
                            quantityText = NutritionCalculator.formatEditableNumber(current + 0.25)
                        },
                        modifier = Modifier.weight(0.8f)
                    ) { Text("+") }
                }
            }

            val qtyDisplay = NutritionCalculator.parsePositiveQuantity(quantityText)?.let {
                NutritionCalculator.formatQuantity(it, selectedUnit)
            } ?: "0 ${selectedUnit.symbol}"

            NutritionSummaryPreviewCard(
                title = stringResource(R.string.entry_calculated_preview, qtyDisplay),
                values = previewValues
            )

            if (!isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveAsFavorite = !saveAsFavorite }
                    ) {
                        Checkbox(
                            checked = saveAsFavorite,
                            onCheckedChange = { saveAsFavorite = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                            )
                        )
                        Text(
                            text = "Aggiungi ai preferiti",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingEntry != null) {
                    OutlinedButton(
                        onClick = { onDeleteEntry(existingEntry.id); onDismiss() },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = MorsiIcons.Trash,
                            contentDescription = stringResource(R.string.action_delete),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val qty = NutritionCalculator.parsePositiveQuantity(quantityText)
                        if (qty == null) {
                            errorMessage = errQty
                            return@Button
                        }
                        if (modeIndex == 0 && !isEditing) {
                            val food = selectedFood
                            if (food == null) {
                                errorMessage = errFood
                                return@Button
                            }
                            onSaveCatalogEntry(food, mealType, qty, selectedUnit, saveAsFavorite)
                        } else {
                            val trimmedName = name.trim()
                            if (trimmedName.isEmpty()) {
                                errorMessage = errName
                                return@Button
                            }
                            val kcal = NutritionCalculator.parseNonNegativeDecimal(caloriesText)
                            val protein = NutritionCalculator.parseNonNegativeDecimal(proteinText)
                            val carbs = NutritionCalculator.parseNonNegativeDecimal(carbsText)
                            val fat = NutritionCalculator.parseNonNegativeDecimal(fatText)
                            if (kcal == null || protein == null || carbs == null || fat == null) {
                                errorMessage = errNum
                                return@Button
                            }
                            onSaveManualEntry(
                                existingEntry,
                                trimmedName,
                                mealType,
                                qty,
                                selectedUnit,
                                kcal,
                                protein,
                                carbs,
                                fat,
                                baseUnit,
                                saveAsFavorite
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    aiRecipeSuggestion?.let { suggestion ->
        RecipeEditorSheet(
            existingRecipe = null,
            availableFoods = catalogFoods,
            defaultSolidUnit = defaultSolidUnit,
            defaultLiquidUnit = defaultLiquidUnit,
            measurementSystem = measurementSystem,
            initialName = suggestion.name,
            initialIngredientNames = suggestion.ingredients,
            onDismiss = { aiRecipeSuggestion = null },
            onSave = { _, recipeName, description, ingredients ->
                onSaveAiRecipe(recipeName, ingredients, mealType)
                aiRecipeSuggestion = null
                onDismiss()
            }
        )
    }
}
}

private fun decodeGalleryImage(context: Context, uri: Uri): Bitmap? {
    if (Build.VERSION.SDK_INT >= 28) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val maxDimension = 2048
            val scale = minOf(1f, maxDimension.toFloat() / maxOf(width, height))
            if (scale < 1f) {
                decoder.setTargetSize((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
            }
            decoder.isMutableRequired = true
        }
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 2048 || bounds.outHeight / sampleSize > 2048) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}
