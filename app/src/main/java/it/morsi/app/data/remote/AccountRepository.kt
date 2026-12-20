package it.morsi.app.data.remote

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class AccountState(
    val email: String = "",
    val password: String = "",
    val statusMessage: String = "Accedi o crea un account Morsi.",
    val isBusy: Boolean = false,
    val isLoggedIn: Boolean = false
)

class AccountRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            "morsi_account_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _state = MutableStateFlow(
        AccountState(
            email = runCatching { preferences.getString(KEY_EMAIL, "").orEmpty() }.getOrDefault(""),
            statusMessage = if (runCatching { preferences.getString(KEY_TOKEN, null) }.getOrNull() != null) {
                "Sessione salvata. Verifica il tuo account."
            } else "Accedi o crea un account Morsi.",
            isLoggedIn = runCatching { preferences.getString(KEY_TOKEN, null) != null }.getOrDefault(false)
        )
    )
    val state = _state.asStateFlow()

    fun updateEmail(value: String) {
        _state.value = _state.value.copy(email = value)
    }

    fun updatePassword(value: String) {
        _state.value = _state.value.copy(password = value)
    }

    suspend fun register(baseUrl: String) = authenticate(baseUrl, "register")
    suspend fun login(baseUrl: String) = authenticate(baseUrl, "login")

    private suspend fun authenticate(baseUrl: String, action: String) = withContext(Dispatchers.IO) {
        val current = _state.value
        val email = current.email.trim()
        if (baseUrl.isBlank() || !baseUrl.startsWith("https://")) {
            _state.value = current.copy(statusMessage = "Configura prima un indirizzo HTTPS del server.")
            return@withContext
        }
        if (email.isBlank() || current.password.length < 10) {
            _state.value = current.copy(statusMessage = "Inserisci una email valida e una password di almeno 10 caratteri.")
            return@withContext
        }

        _state.value = current.copy(isBusy = true, statusMessage = "Comunicazione con il server…")
        var connection: HttpsURLConnection? = null
        try {
            val payload = JSONObject().put("email", email).put("password", current.password)
            connection = (URL("${baseUrl.trimEnd('/')}/api/v1/auth/$action").openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(body).optString("detail") }.getOrDefault("")
                val message = if (
                    action == "register" && detail.contains("account not found", ignoreCase = true)
                ) {
                    "Il server ha risposto «Account not found» alla registrazione. Questa risposta non è prevista dall'endpoint /register di Morsi 0.4: verifica che il server stia eseguendo la versione aggiornata e che la richiesta raggiunga l'API corretta."
                } else {
                    detail.ifBlank { "Operazione non riuscita (HTTP $code)." }
                }
                _state.value = _state.value.copy(
                    statusMessage = message,
                    isBusy = false,
                    isLoggedIn = false
                )
                return@withContext
            }
            val response = JSONObject(body)
            val token = response.getString("access_token")
            val accountEmail = response.getJSONObject("user").getString("email")
            preferences.edit().putString(KEY_TOKEN, token).putString(KEY_EMAIL, accountEmail).apply()
            _state.value = _state.value.copy(
                email = accountEmail,
                password = "",
                statusMessage = if (action == "register") "Account creato. Accesso effettuato." else "Accesso effettuato.",
                isBusy = false,
                isLoggedIn = true
            )
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                statusMessage = "Impossibile contattare il server. Controlla la connessione.",
                isBusy = false
            )
        } finally {
            connection?.disconnect()
        }
    }

    fun logout() {
        runCatching { preferences.edit().remove(KEY_TOKEN).apply() }
        _state.value = _state.value.copy(
            password = "",
            statusMessage = "Hai terminato la sessione su questo dispositivo.",
            isLoggedIn = false
        )
    }

    fun accessToken(): String? = runCatching { preferences.getString(KEY_TOKEN, null) }.getOrNull()

    companion object {
        private const val KEY_TOKEN = "access_token"
        private const val KEY_EMAIL = "account_email"
    }
}
