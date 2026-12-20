package it.morsi.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.morsi.app.R
import it.morsi.app.domain.model.AppSettings
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.ui.components.UnitChipSelector
import it.morsi.app.ui.theme.MorsiDanger
import it.morsi.app.ui.theme.MorsiDangerContainer
import it.morsi.app.ui.theme.MorsiSage
import it.morsi.app.ui.theme.MorsiTextPrimary
import it.morsi.app.ui.theme.MorsiTextSecondary
import it.morsi.app.ui.theme.MorsiTextTertiary

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val sampleFoodCount: Int = 0
)

@Composable
fun ImpostazioniScreen(
    state: SettingsUiState,
    onSelectSolidUnit: (MeasurementUnit) -> Unit,
    onSelectLiquidUnit: (MeasurementUnit) -> Unit,
    onLoadSampleCatalog: () -> Unit,
    onRemoveSampleCatalog: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MorsiTextPrimary
                )
            }

            item(key = "settings_units") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_units)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_solid_unit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MorsiTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        UnitChipSelector(
                            units = listOf(MeasurementUnit.G, MeasurementUnit.KG),
                            selectedUnit = state.settings.defaultSolidUnit,
                            onSelect = onSelectSolidUnit
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_liquid_unit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MorsiTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        UnitChipSelector(
                            units = listOf(MeasurementUnit.ML, MeasurementUnit.L),
                            selectedUnit = state.settings.defaultLiquidUnit,
                            onSelect = onSelectLiquidUnit
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_units_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextTertiary
                    )
                }
            }

            item(key = "settings_appearance") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_appearance)) {
                    Text(
                        text = stringResource(R.string.settings_dark_theme_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MorsiTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_dark_theme_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextSecondary
                    )
                }
            }

            item(key = "settings_data") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_data)) {
                    Text(
                        text = stringResource(R.string.settings_local_storage_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MorsiTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_local_storage_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextSecondary
                    )

                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = stringResource(R.string.settings_sample_data_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MorsiTextPrimary
                    )
                    Text(
                        text = if (state.sampleFoodCount > 0) {
                            stringResource(R.string.settings_sample_data_count, state.sampleFoodCount)
                        } else {
                            stringResource(R.string.settings_sample_data_none)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextTertiary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onLoadSampleCatalog,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MorsiSage.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = stringResource(R.string.foods_load_sample),
                                style = MaterialTheme.typography.labelMedium,
                                color = MorsiSage
                            )
                        }
                        if (state.sampleFoodCount > 0) {
                            OutlinedButton(
                                onClick = onRemoveSampleCatalog,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MorsiDanger.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MorsiDangerContainer,
                                    contentColor = MorsiDanger
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.foods_remove_sample),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            item(key = "settings_info") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_info)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_app_info_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MorsiTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_version_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MorsiSage
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_app_info_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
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
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MorsiTextTertiary
            )
            content()
        }
    }
}
