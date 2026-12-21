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
    val isConnected: Boolean = false,
    val apiVersion: String = "Non verificata"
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
            statusMessage = if (normalized.isBlank()) "Server non configurato" else "Indirizzo salvato. Verifica la connessione.",
            apiVersion = "Non verificata"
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

        _state.value = _state.value.copy(
            statusMessage = "Verifica API e database in corso…",
            isChecking = true,
            isConnected = false,
            apiVersion = "Non verificata"
        )

        try {
            val (healthCode, healthBody) = getJson("$baseUrl/api/v1/health")
            val apiHealthy = healthCode == 200 &&
                healthBody.contains("morsi-api") &&
                healthBody.contains("\"status\":\"ok\"")
            val apiVersion = runCatching {
                org.json.JSONObject(healthBody).optString("version", "sconosciuta")
            }.getOrDefault("sconosciuta")

            if (!apiHealthy) {
                _state.value = _state.value.copy(
                    statusMessage = "API non disponibile o risposta inattesa (HTTP $healthCode).",
                    isChecking = false,
                    isConnected = false
                )
                return@withContext
            }

            val (readyCode, readyBody) = getJson("$baseUrl/api/v1/health/ready")
            val databaseReady = readyCode == 200 &&
                readyBody.contains("\"status\":\"ready\"") &&
                readyBody.contains("\"database\":\"connected\"")

            _state.value = _state.value.copy(
                statusMessage = if (databaseReady) {
                    "Server Morsi API $apiVersion e database PostgreSQL raggiungibili."
                } else {
                    "API Morsi $apiVersion raggiungibile, ma database non pronto (HTTP $readyCode)."
                },
                isChecking = false,
                isConnected = databaseReady,
                apiVersion = apiVersion
            )
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                statusMessage = "Server non raggiungibile. Controlla URL, accesso remoto e servizio Docker.",
                isChecking = false,
                isConnected = false
            )
        }
    }

    private fun getJson(url: String): Pair<Int, String> {
        val connection = (URL(url).openConnection() as HttpsURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            code to body
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val KEY_BASE_URL = "base_url"
    }
}
