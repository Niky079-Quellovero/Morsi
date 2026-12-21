package it.morsi.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateContentSize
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
import it.morsi.app.BuildConfig
import it.morsi.app.R
import it.morsi.app.domain.model.AppSettings
import it.morsi.app.domain.model.AccentPalette
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.ThemeMode
import it.morsi.app.ui.components.UnitChipSelector
import it.morsi.app.ui.theme.MorsiDanger
import it.morsi.app.ui.theme.MorsiDangerContainer

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val sampleFoodCount: Int = 0,
    val serverUrl: String = "",
    val serverStatus: String = "Server non configurato",
    val serverChecking: Boolean = false,
    val serverConnected: Boolean = false,
    val serverVersion: String = "Non verificata",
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
    onSelectThemeMode: (ThemeMode) -> Unit,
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
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            item(key = "settings_units") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_units)) {
                    Text(stringResource(R.string.settings_measurement_system), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSelectMeasurementSystem(MeasurementSystem.METRIC) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.settings.measurementSystem == MeasurementSystem.METRIC) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (state.settings.measurementSystem == MeasurementSystem.METRIC) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) { Text(stringResource(R.string.settings_metric)) }
                        Button(
                            onClick = { onSelectMeasurementSystem(MeasurementSystem.US_CUSTOMARY) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.settings.measurementSystem == MeasurementSystem.US_CUSTOMARY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (state.settings.measurementSystem == MeasurementSystem.US_CUSTOMARY) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) { Text(stringResource(R.string.settings_us_customary)) }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_solid_unit), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        UnitChipSelector(
                            units = if (state.settings.measurementSystem == MeasurementSystem.METRIC) listOf(MeasurementUnit.G, MeasurementUnit.KG) else listOf(MeasurementUnit.OZ, MeasurementUnit.LB),
                            selectedUnit = state.settings.defaultSolidUnit,
                            onSelect = onSelectSolidUnit
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_liquid_unit), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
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
                    Text("Colore principale", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Scegli il colore che identifica pulsanti, selezioni e dettagli dell'interfaccia. La scelta viene salvata sul dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    contentColor = if (selected) Color(0xFF101714) else MaterialTheme.colorScheme.onSurfaceVariant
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
                    Text("Aspetto", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Scegli come Morsi deve adattarsi alla luce ambientale.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to "Sistema",
                            ThemeMode.LIGHT to "Chiaro",
                            ThemeMode.DARK to "Scuro"
                        ).forEach { (mode, label) ->
                            val selected = state.settings.themeMode == mode
                            Button(
                                onClick = { onSelectThemeMode(mode) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) { Text(label, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
            item(key = "settings_server") {
                SettingsSectionCard(title = stringResource(R.string.settings_server_section)) {
                    Text(stringResource(R.string.settings_server_description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            color = if (state.serverConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        "Versione API server: ${state.serverVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.serverVersion != "Non verificata" && state.serverVersion != BuildConfig.VERSION_NAME) {
                        Text(
                            "Versioni non allineate: app ${BuildConfig.VERSION_NAME} · server ${state.serverVersion}. Il backend deve essere aggiornato.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(stringResource(R.string.settings_server_local_note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                }
            }
            item(key = "settings_account") {
                SettingsSectionCard(title = stringResource(R.string.settings_account_section)) {
                    Text(
                        stringResource(R.string.settings_account_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.accountLoggedIn) {
                        Text(state.accountEmail, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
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
                        Text(state.accountStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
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
            item(key = "settings_ai_privacy") {
                SettingsSectionCard(title = "Riconoscimento e dati") {
                    Text("Analisi alimentare", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Le foto vengono inviate al server Morsi configurato e al servizio Gemini per il riconoscimento. Morsi non conserva le immagini. Le informazioni nutrizionali generate dall'IA sono stime da controllare, soprattutto per prodotti confezionati.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Account Morsi", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "L'account è destinato alla futura sincronizzazione tra dispositivi. Il riconoscimento fotografico resta disponibile anche senza accesso.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item(key = "settings_info") {
                SettingsSectionCard(title = stringResource(R.string.settings_section_info)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.settings_app_info_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(stringResource(R.string.app_version_label, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(stringResource(R.string.settings_app_info_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
            content()
        }
    }
}


private fun accentPreview(palette: AccentPalette): Color = when (palette) {
    AccentPalette.SAGE -> Color(0xFF49B879)
    AccentPalette.OCEAN -> Color(0xFF31A9E0)
    AccentPalette.AMBER -> Color(0xFFF0AE32)
    AccentPalette.ROSE -> Color(0xFFED668B)
    AccentPalette.VIOLET -> Color(0xFF9B7CF2)
}
