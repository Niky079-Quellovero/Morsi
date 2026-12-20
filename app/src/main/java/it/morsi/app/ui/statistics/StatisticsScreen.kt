package it.morsi.app.ui.statistics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.morsi.app.R
import it.morsi.app.ui.components.MorsiIcons
import it.morsi.app.ui.theme.MorsiSage
import it.morsi.app.ui.theme.MorsiSageContainer
import it.morsi.app.ui.theme.MorsiTextPrimary
import it.morsi.app.ui.theme.MorsiTextSecondary

data class StatisticsUiState(
    val recordedDaysCount: Int = 0,
    val savedFoodsCount: Int = 0,
    val savedRecipesCount: Int = 0
)

@Composable
fun StatisticheScreen(
    state: StatisticsUiState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "stats_header") {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MorsiTextPrimary
                )
            }

            item(key = "stats_placeholder") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MorsiSageContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MorsiIcons.NavStats,
                                contentDescription = null,
                                tint = MorsiSage,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.stats_placeholder_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MorsiTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.stats_placeholder_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MorsiTextSecondary
                        )
                    }
                }
            }

            item(key = "stats_overview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCountRow(
                        label = stringResource(R.string.stats_preview_recorded_days),
                        count = state.recordedDaysCount
                    )
                    StatCountRow(
                        label = stringResource(R.string.stats_preview_saved_foods),
                        count = state.savedFoodsCount
                    )
                    StatCountRow(
                        label = stringResource(R.string.stats_preview_saved_recipes),
                        count = state.savedRecipesCount
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCountRow(
    label: String,
    count: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MorsiTextSecondary
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MorsiSage
            )
        }
    }
}
