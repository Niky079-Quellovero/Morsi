package it.morsi.app.data.remote

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class FoodVisionSuggestion(
    val name: String,
    val confidence: Float,
    val description: String,
    val ingredients: List<String> = emptyList()
)

data class FoodVisionResult(
    val dishName: String?,
    val foods: List<FoodVisionSuggestion>,
    val message: String
)

class FoodVisionRepository {
    suspend fun analyze(
        baseUrl: String,
        accessToken: String?,
        bitmap: Bitmap
    ): FoodVisionResult = withContext(Dispatchers.IO) {
        if (!baseUrl.startsWith("https://")) {
            throw IllegalStateException("Configura prima l'indirizzo HTTPS del server Morsi.")
        }
        if (accessToken.isNullOrBlank()) {
            throw IllegalStateException("Accedi al tuo account Morsi per usare il riconoscimento fotografico.")
        }

        val imageBytes = ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output)
            output.toByteArray()
        }
        if (imageBytes.isEmpty() || imageBytes.size > 6 * 1024 * 1024) {
            throw IllegalStateException("Immagine non valida o troppo grande (massimo 6 MB).")
        }

        val payload = JSONObject()
            .put("image_base64", Base64.encodeToString(imageBytes, Base64.NO_WRAP))
            .put("mime_type", "image/jpeg")
        var connection: HttpsURLConnection? = null
        try {
            connection = (URL("${baseUrl.trimEnd('/')}/api/v1/vision/analyze")
                .openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 90_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(body).optString("detail") }.getOrDefault("")
                val message = when (code) {
                    401 -> "Sessione scaduta: accedi nuovamente al tuo account Morsi."
                    413, 415, 422 -> detail.ifBlank { "Immagine non valida." }
                    503 -> detail.ifBlank { "Riconoscimento AI non configurato o temporaneamente non disponibile." }
                    504 -> detail.ifBlank { "Analisi troppo lenta. Riprova." }
                    else -> detail.ifBlank { "Analisi non riuscita (HTTP $code)." }
                }
                throw IllegalStateException(message)
            }

            val response = JSONObject(body)
            val array = response.optJSONArray("foods")
            val suggestions = buildList {
                if (array != null) {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val name = item.optString("name").trim()
                        if (name.isBlank()) continue
                        add(
                            FoodVisionSuggestion(
                                name = name,
                                confidence = item.optDouble("confidence", 0.5).toFloat().coerceIn(0f, 1f),
                                description = item.optString("description"),
                                ingredients = buildList {
                                    val ingredientArray = item.optJSONArray("ingredients")
                                    if (ingredientArray != null) {
                                        for (ingredientIndex in 0 until ingredientArray.length()) {
                                            val ingredient = ingredientArray.optJSONObject(ingredientIndex) ?: continue
                                            val ingredientName = ingredient.optString("name").trim()
                                            if (ingredientName.isNotBlank()) add(ingredientName)
                                        }
                                    }
                                }
                            )
                        )
                    }
                }
            }
            FoodVisionResult(
                dishName = response.optString("dish_name").takeIf { it.isNotBlank() && it != "null" },
                foods = suggestions,
                message = response.optString("message")
            )
        } finally {
            connection?.disconnect()
        }
    }
}
