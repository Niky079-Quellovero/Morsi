package it.morsi.app.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class ServerConnectionState(
    val baseUrl: String = "",
    val statusMessage: String = "Server non configurato",
    val isChecking: Boolean = false,
    val isConnected: Boolean = false
)

class ServerConnectionRepository(context: Context) {
    private val preferences = context.getSharedPreferences("morsi_server", Context.MODE_PRIVATE)
    private val savedUrl = preferences.getString(KEY_BASE_URL, "").orEmpty()
    private val _state = MutableStateFlow(
        ServerConnectionState(
            baseUrl = savedUrl,
            statusMessage = if (savedUrl.isBlank()) "Server non configurato" else "Connessione non ancora verificata"
        )
    )
    val state = _state.asStateFlow()

    fun saveBaseUrl(value: String) {
        val normalized = value.trim().trimEnd('/')
        preferences.edit().putString(KEY_BASE_URL, normalized).apply()
        _state.value = ServerConnectionState(
            baseUrl = normalized,
            statusMessage = if (normalized.isBlank()) "Server non configurato" else "Indirizzo salvato. Verifica la connessione."
        )
    }

    suspend fun checkConnection() = withContext(Dispatchers.IO) {
        val baseUrl = _state.value.baseUrl.trim().trimEnd('/')
        if (baseUrl.isBlank()) {
            _state.value = _state.value.copy(statusMessage = "Inserisci prima l'indirizzo HTTPS del server.")
            return@withContext
        }

        val uri = runCatching { URI(baseUrl) }.getOrNull()
        if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank() ||
            uri.userInfo != null || uri.query != null || uri.fragment != null
        ) {
            _state.value = _state.value.copy(
                statusMessage = "Indirizzo non valido: per sicurezza è richiesto un URL HTTPS.",
                isConnected = false
            )
            return@withContext
        }

        _state.value = _state.value.copy(statusMessage = "Verifica in corso…", isChecking = true, isConnected = false)
        var connection: HttpsURLConnection? = null
        try {
            connection = (URL("$baseUrl/api/v1/health").openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val healthy = code == 200 && body.contains("morsi-api") && body.contains("\"status\":\"ok\"")
            _state.value = _state.value.copy(
                statusMessage = if (healthy) "Server Morsi raggiungibile." else "Risposta inattesa dall'API (HTTP $code).",
                isChecking = false,
                isConnected = healthy
            )
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                statusMessage = "Server non raggiungibile. Controlla URL, accesso remoto e servizio Docker.",
                isChecking = false,
                isConnected = false
            )
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val KEY_BASE_URL = "base_url"
    }
}
