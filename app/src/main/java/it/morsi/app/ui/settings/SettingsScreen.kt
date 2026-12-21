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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import it.morsi.app.R
import it.morsi.app.domain.model.AppSettings
import it.morsi.app.domain.model.AccentPalette
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.ui.components.UnitChipSelector
import it.morsi.app.ui.theme.MorsiDanger
import it.morsi.app.ui.theme.MorsiDangerContainer
import it.morsi.app.ui.theme.MaterialTheme.colorScheme.primary
import it.morsi.app.ui.theme.MorsiTextPrimary
import it.morsi.app.ui.theme.MorsiTextSecondary
import it.morsi.app.ui.theme.MorsiTextTertiary

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val sampleFoodCount: Int = 0,
    val serverUrl: String = "",
    val serverStatus: String = "Server non configurato",
    val serverChecking: Boolean = false,
    val serverConnected: Boolean = false,
    val accountEmail: String = "",
    val accountPassword: String = "",
    val accountStatus: String = "Accedi o crea un account Morsi.",
    val accountBusy: Boolean = false,
    val accountLoggedIn: Boolean = false
)

@Composable
fun ImpostazioniScreen(
    state: SettingsUiState,
    onSelectSolidUnit: (MeasurementUnit) -> Unit,
    onSelectLiquidUnit: (MeasurementUnit) -> Unit,
    onSelectMeasurementSystem: (MeasurementSystem) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit,
    onLoadSampleCatalog: () -> Unit,
    onRemoveSampleCatalog: () -> Unit,
    onServerUrlChange: (String) -> Unit,
    onTestServerConnection: () -> Unit,
    onAccountEmailChange: (String) -> Unit,
    onAccountPasswordChange: (String) -> Unit,
    onRegisterAccount: () -> Unit,
    onLoginAccount: () -> Unit,
    onLogoutAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineLarge, color = MorsiTextPrimary)
            }
            item(key = "settings_units") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_units)) {
                    Text(stringResource(R.string.settings_measurement_system), style = MaterialTheme.typography.bodyMedium, color = MorsiTextPrimary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSelectMeasurementSystem(MeasurementSystem.METRIC) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.settings.measurementSystem == MeasurementSystem.METRIC) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (state.settings.measurementSystem == MeasurementSystem.METRIC) MaterialTheme.colorScheme.onPrimary else MorsiTextSecondary
                            )
                        ) { Text(stringResource(R.string.settings_metric)) }
                        Button(
                            onClick = { onSelectMeasurementSystem(MeasurementSystem.US_CUSTOMARY) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.settings.measurementSystem == MeasurementSystem.US_CUSTOMARY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (state.settings.measurementSystem == MeasurementSystem.US_CUSTOMARY) MaterialTheme.colorScheme.onPrimary else MorsiTextSecondary
                            )
                        ) { Text(stringResource(R.string.settings_us_customary)) }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_solid_unit), style = MaterialTheme.typography.bodyMedium, color = MorsiTextPrimary)
                        UnitChipSelector(
                            units = if (state.settings.measurementSystem == MeasurementSystem.METRIC) listOf(MeasurementUnit.G, MeasurementUnit.KG) else listOf(MeasurementUnit.OZ, MeasurementUnit.LB),
                            selectedUnit = state.settings.defaultSolidUnit,
                            onSelect = onSelectSolidUnit
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_liquid_unit), style = MaterialTheme.typography.bodyMedium, color = MorsiTextPrimary)
                        UnitChipSelector(
                            units = if (state.settings.measurementSystem == MeasurementSystem.METRIC) listOf(MeasurementUnit.ML, MeasurementUnit.L) else listOf(MeasurementUnit.CUP, MeasurementUnit.FL_OZ, MeasurementUnit.TBSP, MeasurementUnit.TSP),
                            selectedUnit = state.settings.defaultLiquidUnit,
                            onSelect = onSelectLiquidUnit
                        )
                    }
                }
            }
            item(key = "settings_appearance") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_appearance)) {
                    Text("Colore principale", style = MaterialTheme.typography.titleSmall, color = MorsiTextPrimary)
                    Text(
                        "Scegli il colore che identifica pulsanti, selezioni e dettagli dell'interfaccia. La scelta viene salvata sul dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val accent = accentPreview(palette)
                            val selected = state.settings.accentPalette == palette
                            Button(
                                onClick = { onSelectAccentPalette(palette) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) Color(0xFF101714) else MorsiTextSecondary
                                ),
                                border = if (selected) BorderStroke(2.dp, accent.copy(alpha = 0.9f)) else null
                            ) {
                                Text(
                                    text = when (palette) {
                                        AccentPalette.SAGE -> "Salvia"
                                        AccentPalette.OCEAN -> "Oceano"
                                        AccentPalette.AMBER -> "Ambra"
                                        AccentPalette.ROSE -> "Rosa"
                                        AccentPalette.VIOLET -> "Viola"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Tema scuro", style = MaterialTheme.typography.titleSmall, color = MorsiTextPrimary)
                    Text(
                        "Morsi mantiene il suo sfondo scuro; puoi personalizzare il colore d'accento senza cambiare la leggibilità dei contenuti.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextSecondary
                    )
                }
            }
            item(key = "settings_server") {
                SettingsSectionCard(title = stringResource(R.string.settings_server_section)) {
                    Text(stringResource(R.string.settings_server_description), style = MaterialTheme.typography.bodySmall, color = MorsiTextSecondary)
                    OutlinedTextField(
                        value = state.serverUrl,
                        onValueChange = onServerUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.settings_server_url)) },
                        placeholder = { Text("https://morsi.example.it") }
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onTestServerConnection,
                            enabled = !state.serverChecking && state.serverUrl.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            if (state.serverChecking) CircularProgressIndicator()
                            else Text(stringResource(R.string.settings_server_test))
                        }
                        Text(
                            state.serverStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.serverConnected) MaterialTheme.colorScheme.primary else MorsiTextTertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(stringResource(R.string.settings_server_local_note), style = MaterialTheme.typography.labelSmall, color = MorsiTextTertiary)
                }
            }
            item(key = "settings_account") {
                SettingsSectionCard(title = stringResource(R.string.settings_account_section)) {
                    Text(
                        stringResource(R.string.settings_account_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextSecondary
                    )
                    if (state.accountLoggedIn) {
                        Text(state.accountEmail, style = MaterialTheme.typography.titleMedium, color = MorsiTextPrimary)
                        Text(state.accountStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        OutlinedButton(onClick = onLogoutAccount, enabled = !state.accountBusy) {
                            Text(stringResource(R.string.settings_account_logout))
                        }
                    } else {
                        OutlinedTextField(
                            value = state.accountEmail,
                            onValueChange = onAccountEmailChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(stringResource(R.string.settings_account_email)) }
                        )
                        OutlinedTextField(
                            value = state.accountPassword,
                            onValueChange = onAccountPasswordChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            label = { Text(stringResource(R.string.settings_account_password)) }
                        )
                        Text(state.accountStatus, style = MaterialTheme.typography.bodySmall, color = MorsiTextTertiary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onLoginAccount,
                                enabled = !state.accountBusy && state.accountEmail.isNotBlank() && state.accountPassword.length >= 10,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) { Text(stringResource(R.string.settings_account_login)) }
                            OutlinedButton(
                                onClick = onRegisterAccount,
                                enabled = !state.accountBusy && state.accountEmail.isNotBlank() && state.accountPassword.length >= 10
                            ) { Text(stringResource(R.string.settings_account_register)) }
                        }
                    }
                }
            }
            item(key = "settings_data") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_data)) {
                    Text(stringResource(R.string.settings_local_storage_title), style = MaterialTheme.typography.titleSmall, color = MorsiTextPrimary)
                    Text(stringResource(R.string.settings_local_storage_body), style = MaterialTheme.typography.bodySmall, color = MorsiTextSecondary)
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(stringResource(R.string.settings_sample_data_title), style = MaterialTheme.typography.titleSmall, color = MorsiTextPrimary)
                    Text(
                        if (state.sampleFoodCount > 0) stringResource(R.string.settings_sample_data_count, state.sampleFoodCount)
                        else stringResource(R.string.settings_sample_data_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MorsiTextTertiary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onLoadSampleCatalog, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))) {
                            Text(stringResource(R.string.foods_load_sample), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        if (state.sampleFoodCount > 0) {
                            OutlinedButton(
                                onClick = onRemoveSampleCatalog,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MorsiDanger.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MorsiDangerContainer, contentColor = MorsiDanger)
                            ) {
                                Text(stringResource(R.string.foods_remove_sample), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            item(key = "settings_info") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_info)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.settings_app_info_title), style = MaterialTheme.typography.titleSmall, color = MorsiTextPrimary)
                        Text(stringResource(R.string.app_version_label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(stringResource(R.string.settings_app_info_body), style = MaterialTheme.typography.bodySmall, color = MorsiTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = MorsiTextTertiary)
            content()
        }
    }
}


private fun accentPreview(palette: AccentPalette): Color = when (palette) {
    AccentPalette.SAGE -> Color(0xFF6FB08B)
    AccentPalette.OCEAN -> Color(0xFF72B8D8)
    AccentPalette.AMBER -> Color(0xFFE0B66C)
    AccentPalette.ROSE -> Color(0xFFE49AAE)
    AccentPalette.VIOLET -> Color(0xFFB3A0E8)
}
