package it.morsi.app.ui.statistics

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import it.morsi.app.ui.theme.MacroCarbsColor
import it.morsi.app.ui.theme.MacroFatColor
import it.morsi.app.ui.theme.MacroProteinColor
import kotlin.math.roundToInt
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class StatisticsPeriod { DAY, MONTH, YEAR }

data class StatisticsBucket(
    val label: String,
    val calories: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val recordedDays: Int,
    val key: String = label,
    val children: List<StatisticsBucket> = emptyList(),
    val topFoods: List<FoodStatistic> = emptyList()
)

data class FoodStatistic(val name: String, val calories: Double)

data class StatisticsUiState(
    val recordedDaysCount: Int = 0,
    val savedFoodsCount: Int = 0,
    val savedRecipesCount: Int = 0,
    val selectedPeriod: StatisticsPeriod = StatisticsPeriod.DAY,
    val periodRangeLabel: String = "",
    val buckets: List<StatisticsBucket> = emptyList(),
    val topFoods: List<FoodStatistic> = emptyList()
) {
    val totalCalories: Double get() = buckets.sumOf { it.calories }
    val totalProtein: Double get() = buckets.sumOf { it.proteinGrams }
    val totalCarbs: Double get() = buckets.sumOf { it.carbsGrams }
    val totalFat: Double get() = buckets.sumOf { it.fatGrams }
}

@Composable
fun StatisticheScreen(
    state: StatisticsUiState,
    onSelectPeriod: (StatisticsPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedWidget by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedBucketPath by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var focusedBucket: StatisticsBucket? = null
    var childBuckets = state.buckets
    focusedBucketPath.forEach { key ->
        focusedBucket = childBuckets.firstOrNull { it.key == key }
        childBuckets = focusedBucket?.children.orEmpty()
    }
    val maxCalories = (state.buckets.maxOfOrNull { it.calories } ?: 0.0).coerceAtLeast(1.0)
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Statistiche", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
                Text("Una panoramica delle tue registrazioni", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatisticsPeriod.entries.forEach { period ->
                    Button(
                        onClick = { onSelectPeriod(period); expandedWidget = null; focusedBucketPath = emptyList() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.selectedPeriod == period) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (state.selectedPeriod == period) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(when (period) {
                            StatisticsPeriod.DAY -> "Settimana"
                            StatisticsPeriod.MONTH -> "6 mesi"
                            StatisticsPeriod.YEAR -> "5 anni"
                        })
                    }
                }
            }

            if (focusedBucketPath.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Energia registrata", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${state.totalCalories.roundToInt()} kcal",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            state.periodRangeLabel.ifBlank { "${state.buckets.sumOf { it.recordedDays }} giorni con dati nel periodo" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.totalCalories <= 0.0) {
                            Text("Quando registrerai i pasti, qui vedrai l'andamento delle calorie.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(166.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            state.buckets.forEach { bucket ->
                                Column(
                                    Modifier.width(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(interactionSource = null, indication = null) { focusedBucketPath = listOf(bucket.key) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    if (bucket.calories > 0) Text(bucket.calories.roundToInt().toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    Box(
                                        modifier = Modifier.fillMaxWidth()
                                            .height((if (bucket.calories > 0) (bucket.calories / maxCalories * 105.0).coerceAtLeast(4.0) else 2.0).dp)
                                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                            .background(if (bucket.calories > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                    Text(
                                        bucket.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        softWrap = true,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        Text("Scorri orizzontalmente se necessario; tocca una colonna per aprire il dettaglio.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                focusedBucket?.let { bucket ->
                    StatisticsDrilldownCard(
                        bucket = bucket,
                        onBack = { focusedBucketPath = focusedBucketPath.dropLast(1) },
                        onOpen = { child -> focusedBucketPath = focusedBucketPath + child.key }
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatisticsWidgetTile(
                    modifier = Modifier.weight(1f),
                    title = "Macronutrienti",
                    subtitle = "P ${state.totalProtein.roundToInt()} · C ${state.totalCarbs.roundToInt()} · G ${state.totalFat.roundToInt()} g",
                    selected = expandedWidget == "macros",
                    onClick = { expandedWidget = if (expandedWidget == "macros") null else "macros" }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MacroDonut(state.totalProtein, state.totalCarbs, state.totalFat, Modifier.size(62.dp), compact = true)
                        Column {
                            val macroEnergy = (state.totalProtein * 4 + state.totalCarbs * 4 + state.totalFat * 9).roundToInt()
                            Text("$macroEnergy kcal", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            Text("Energia dei macro", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                StatisticsWidgetTile(
                    modifier = Modifier.weight(1f),
                    title = "Alimenti top",
                    subtitle = "Classifica del periodo",
                    selected = expandedWidget == "foods",
                    onClick = { expandedWidget = if (expandedWidget == "foods") null else "foods" }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        state.topFoods.take(3).forEachIndexed { index, food ->
                            Text("${index + 1}. ${food.name}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (state.topFoods.isEmpty()) Text("Ancora nessun dato", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (expandedWidget == "macros") {
                StatisticsDetailCard(title = "Ripartizione dei macronutrienti") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        MacroDonut(state.totalProtein, state.totalCarbs, state.totalFat, Modifier.size(150.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MacroLegend("Proteine", state.totalProtein, MacroProteinColor)
                            MacroLegend("Carboidrati", state.totalCarbs, MacroCarbsColor)
                            MacroLegend("Grassi", state.totalFat, MacroFatColor)
                        }
                    }
                    Text("Le percentuali sono calcolate usando l'energia teorica dei macronutrienti.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (expandedWidget == "foods") {
                StatisticsDetailCard(title = "Alimenti più presenti") {
                    if (state.topFoods.isEmpty()) {
                        Text("Non ci sono ancora abbastanza registrazioni per creare una classifica.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val maxFood = (state.topFoods.maxOfOrNull { it.calories } ?: 0.0).coerceAtLeast(1.0)
                        state.topFoods.forEachIndexed { index, food ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${index + 1}. ${food.name}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                    Text("${food.calories.roundToInt()} kcal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                    Box(Modifier.fillMaxWidth((food.calories / maxFood).toFloat().coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("La tua raccolta", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    CountRow("Giorni con registrazioni", state.recordedDaysCount)
                    CountRow("Alimenti nel catalogo", state.savedFoodsCount)
                    CountRow("Ricette salvate", state.savedRecipesCount)
                }
            }
        }
    }
}

@Composable
private fun StatisticsWidgetTile(
    modifier: Modifier,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.clip(RoundedCornerShape(20.dp)).clickable(
            interactionSource = null,
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        ),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 166.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
            Text(if (selected) "Tocca per chiudere" else "Tocca per approfondire", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun StatisticsDetailCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            content()
        }
    }
}



@Composable
private fun StatisticsDrilldownCard(
    bucket: StatisticsBucket,
    onBack: () -> Unit,
    onOpen: (StatisticsBucket) -> Unit
) {
    val maxCalories = (bucket.children.maxOfOrNull { it.calories } ?: 0.0).coerceAtLeast(1.0)
    val detailTitle = runCatching {
        LocalDate.parse(bucket.key)
            .format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN))
            .replaceFirstChar { it.uppercase(Locale.ITALIAN) }
    }.getOrDefault(bucket.label)
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dettaglio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(detailTitle, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                TextButton(onClick = onBack) { Text("Indietro") }
            }
            Text(
                "${bucket.calories.roundToInt()} kcal",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroLegend("Proteine", bucket.proteinGrams, MacroProteinColor)
                MacroLegend("Carboidrati", bucket.carbsGrams, MacroCarbsColor)
                MacroLegend("Grassi", bucket.fatGrams, MacroFatColor)
            }
            if (bucket.children.isNotEmpty()) {
                Text(
                    if (bucket.children.firstOrNull()?.label?.toIntOrNull() != null) "Andamento giornaliero" else "Andamento mensile",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(154.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    bucket.children.forEach { child ->
                        Column(
                            Modifier.width(32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(interactionSource = null, indication = null) { onOpen(child) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (child.calories > 0.0) {
                                Text(child.calories.roundToInt().toString(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Box(
                                Modifier.fillMaxWidth()
                                    .height((if (child.calories > 0.0) (child.calories / maxCalories * 92.0).coerceAtLeast(3.0) else 2.0).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(if (child.calories > 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Text(child.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
                Text("Tocca una colonna per approfondire.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (bucket.topFoods.isNotEmpty()) {
                Text("Alimenti registrati", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                bucket.topFoods.forEach { food ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(food.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("${food.calories.roundToInt()} kcal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Text("Nessuna registrazione in questo intervallo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MacroDonut(protein: Double, carbs: Double, fat: Double, modifier: Modifier = Modifier, compact: Boolean = false) {
    val proteinEnergy = protein * 4.0
    val carbsEnergy = carbs * 4.0
    val fatEnergy = fat * 9.0
    val total = proteinEnergy + carbsEnergy + fatEnergy
    val values = listOf(proteinEnergy, carbsEnergy, fatEnergy)
    val colors = listOf(MacroProteinColor, MacroCarbsColor, MacroFatColor)
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = (if (compact) 12.dp else 22.dp).toPx()
            var start = -90f
            if (total <= 0.0) {
                drawArc(emptyColor, -90f, 360f, false, style = Stroke(stroke))
            } else {
                values.forEachIndexed { index, value ->
                    val sweep = (value / total * 360.0).toFloat()
                    if (sweep > 0f) {
                        drawArc(colors[index], start, sweep, false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Butt))
                        start += sweep
                    }
                }
            }
        }
        if (!compact) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${total.roundToInt()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
                Text(
                    "kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MacroLegend(label: String, grams: Double, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("${grams.roundToInt()} g", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CountRow(label: String, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(count.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}
