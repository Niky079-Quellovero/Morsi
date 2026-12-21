package it.morsi.app.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.morsi.app.ui.theme.MaterialTheme.colorScheme.onSurface
import it.morsi.app.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import it.morsi.app.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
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

data class StatisticsUiState(
    val recordedDaysCount: Int = 0,
    val savedFoodsCount: Int = 0,
    val savedRecipesCount: Int = 0,
    val selectedPeriod: StatisticsPeriod = StatisticsPeriod.DAY,
    val buckets: List<StatisticsBucket> = emptyList()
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
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Statistiche", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatisticsPeriod.entries.forEach { period ->
                    Button(
                        onClick = { onSelectPeriod(period) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.selectedPeriod == period) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (state.selectedPeriod == period) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(
                            when (period) {
                                StatisticsPeriod.DAY -> "Giorno"
                                StatisticsPeriod.MONTH -> "Mese"
                                StatisticsPeriod.YEAR -> "Anno"
                            }
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Valori registrati", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${state.totalCalories.roundToInt()} kcal",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Somma del periodo selezionato, senza obiettivi o giudizi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${state.buckets.sumOf { it.recordedDays }} giorni con registrazioni nel periodo selezionato",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.totalCalories <= 0.0) {
                        Text(
                            "Nessuna registrazione in questo intervallo. Quando aggiungi pasti, qui compariranno i valori.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().height(154.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        state.buckets.forEach { bucket ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                if (bucket.calories > 0) {
                                    Text(
                                        bucket.calories.roundToInt().toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((if (bucket.calories > 0) (bucket.calories / maxCalories * 105.0).coerceAtLeast(4.0) else 2.0).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(if (bucket.calories > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer)
                                )
                                Text(bucket.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MacroSummary("Proteine", state.totalProtein)
                        MacroSummary("Carboidrati", state.totalCarbs)
                        MacroSummary("Grassi", state.totalFat)
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountRow("Giorni con registrazioni", state.recordedDaysCount)
                    CountRow("Alimenti nel catalogo", state.savedFoodsCount)
                    CountRow("Ricette salvate", state.savedRecipesCount)
                }
            }
        }
    }
}

@Composable
private fun MacroSummary(label: String, grams: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${grams.roundToInt()} g", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CountRow(label: String, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(count.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}
