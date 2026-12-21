package it.morsi.app.ui.statistics

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import it.morsi.app.ui.theme.MacroCarbsColor
import it.morsi.app.ui.theme.MacroFatColor
import it.morsi.app.ui.theme.MacroProteinColor
import kotlin.math.roundToInt

enum class StatisticsPeriod { DAY, MONTH, YEAR }

data class StatisticsBucket(
    val label: String,
    val calories: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val recordedDays: Int
)

data class FoodStatistic(val name: String, val calories: Double)

data class StatisticsUiState(
    val recordedDaysCount: Int = 0,
    val savedFoodsCount: Int = 0,
    val savedRecipesCount: Int = 0,
    val selectedPeriod: StatisticsPeriod = StatisticsPeriod.DAY,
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
                        onClick = { onSelectPeriod(period) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.selectedPeriod == period) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (state.selectedPeriod == period) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(when (period) {
                            StatisticsPeriod.DAY -> "7 giorni"
                            StatisticsPeriod.MONTH -> "12 mesi"
                            StatisticsPeriod.YEAR -> "5 anni"
                        })
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Energia registrata", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${state.totalCalories.roundToInt()} kcal",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "${state.buckets.sumOf { it.recordedDays }} giorni con dati nel periodo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.totalCalories <= 0.0) {
                        Text("Quando registrerai i pasti, qui vedrai l'andamento delle calorie.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(
                        Modifier.fillMaxWidth().height(154.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        state.buckets.forEach { bucket ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                                if (bucket.calories > 0) Text(bucket.calories.roundToInt().toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Box(
                                    modifier = Modifier.fillMaxWidth()
                                        .height((if (bucket.calories > 0) (bucket.calories / maxCalories * 105.0).coerceAtLeast(4.0) else 2.0).dp)
                                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                        .background(if (bucket.calories > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Text(bucket.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }

            ExpandableStatCard(
                title = "Ripartizione dei macronutrienti",
                subtitle = "P ${state.totalProtein.roundToInt()} g · C ${state.totalCarbs.roundToInt()} g · G ${state.totalFat.roundToInt()} g"
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    MacroDonut(
                        protein = state.totalProtein,
                        carbs = state.totalCarbs,
                        fat = state.totalFat,
                        modifier = Modifier.size(142.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MacroLegend("Proteine", state.totalProtein, MacroProteinColor)
                        MacroLegend("Carboidrati", state.totalCarbs, MacroCarbsColor)
                        MacroLegend("Grassi", state.totalFat, MacroFatColor)
                    }
                }
                Text("Le percentuali sono calcolate usando l'energia teorica dei macronutrienti, non sono un obiettivo alimentare.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            ExpandableStatCard(title = "Alimenti più presenti", subtitle = "Top 5 · tocca per aprire la classifica") {
                if (state.topFoods.isEmpty()) {
                    Text("Non ci sono ancora abbastanza registrazioni per creare una classifica.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val maxFood = (state.topFoods.maxOfOrNull { it.calories } ?: 0.0).coerceAtLeast(1.0)
                    state.topFoods.take(5).forEachIndexed { index, food ->
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${index + 1}. ${food.name}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                Text("${food.calories.roundToInt()} kcal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                Box(Modifier.fillMaxWidth(food.calories.toFloat().div(maxFood.toFloat()).coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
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
private fun ExpandableStatCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize().clickable { expanded = !expanded },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    content()
                    Text("Dati del periodo selezionato", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MacroDonut(protein: Double, carbs: Double, fat: Double, modifier: Modifier = Modifier) {
    val proteinEnergy = protein * 4.0
    val carbsEnergy = carbs * 4.0
    val fatEnergy = fat * 9.0
    val total = proteinEnergy + carbsEnergy + fatEnergy
    val values = listOf(proteinEnergy, carbsEnergy, fatEnergy)
    val colors = listOf(MacroProteinColor, MacroCarbsColor, MacroFatColor)
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 22.dp.toPx()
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${total.roundToInt()}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            Text("kcal macro", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
