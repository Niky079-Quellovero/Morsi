package it.morsi.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import it.morsi.app.ui.navigation.MorsiApp
import it.morsi.app.ui.theme.MorsiTheme
import it.morsi.app.domain.model.AppSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val container = (application as MorsiApplication).container
        setContent {
            val settings by container.settingsRepository.settings.collectAsState(initial = AppSettings())
            MorsiTheme(accentPalette = settings.accentPalette, themeMode = settings.themeMode) {
                MorsiApp(container = container)
            }
        }
    }
}
