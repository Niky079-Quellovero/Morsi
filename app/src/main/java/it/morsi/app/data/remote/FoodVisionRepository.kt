package it.morsi.app.data.remote

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import it.morsi.app.domain.model.Food
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class FoodVisionCatalogMatch(
    val id: String,
    val name: String,
    val brand: String?,
    val barcode: String?,
    val sourceId: String?,
    val caloriesPer100: Double,
    val proteinPer100: Double,
    val carbsPer100: Double,
    val fatPer100: Double,
    val measurementUnit: String,
    val category: String = "",
    val dataSource: String = "OPEN_FOOD_FACTS",
    val isUserCreated: Boolean = false,
    val matchConfidence: Float = 0f,
    val gramsPerPiece: Double? = null
)

data class FoodVisionWebSource(val title: String, val url: String)

data class FoodVisionSuggestion(
    val name: String,
    val confidence: Float,
    val description: String,
    val ingredients: List<String> = emptyList(),
    val identityType: String = "dish",
    val brand: String? = null,
    val searchQuery: String = name,
    val caloriesPer100: Double? = null,
    val proteinPer100: Double? = null,
    val carbsPer100: Double? = null,
    val fatPer100: Double? = null,
    val nutritionConfidence: Float = 0f,
    val nutritionNote: String = "",
    val nutritionSource: String = "ai_estimate",
    val gramsPerPiece: Double? = null,
    val webLookup: String? = null,
    val webSearchEntryPointHtml: String? = null,
    val webSources: List<FoodVisionWebSource> = emptyList(),
    val localMatches: List<FoodVisionCatalogMatch> = emptyList(),
    val catalogMatches: List<FoodVisionCatalogMatch> = emptyList()
)

data class FoodVisionResult(
    val dishName: String?,
    val foods: List<FoodVisionSuggestion>,
    val message: String
)

class FoodVisionRepository {
    suspend fun analyze(
        baseUrl: String,
        bitmap: Bitmap,
        localFoods: List<Food> = emptyList()
    ): FoodVisionResult = withContext(Dispatchers.IO) {
        if (!baseUrl.startsWith("https://")) {
            throw IllegalStateException("Configura prima l'indirizzo HTTPS del server Morsi.")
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
            .put("local_catalog", JSONArray().apply {
                localFoods.sortedWith(compareByDescending<Food> { it.isUserCreated }.thenByDescending { it.updatedAt }).take(250).forEach { food ->
                    put(JSONObject()
                        .put("id", food.id)
                        .put("name", food.name)
                        .put("brand", food.brand)
                        .put("category", food.category)
                        .put("calories_per_100", food.caloriesPer100)
                        .put("protein_per_100", food.proteinPer100)
                        .put("carbohydrates_per_100", food.carbohydratesPer100)
                        .put("fat_per_100", food.fatPer100)
                        .put("measurement_unit", food.measurementUnit.name)
                        .put("data_source", food.dataSource.name)
                        .put("is_user_created", food.isUserCreated)
                        .put("grams_per_piece", food.gramsPerPiece))
                }
            })
        var connection: HttpsURLConnection? = null
        try {
            connection = (URL("${baseUrl.trimEnd('/')}/api/v1/vision/analyze")
                .openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 120_000
                doOutput = true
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
                    401 -> "Il server ha rifiutato la richiesta di analisi. Controlla la configurazione del server."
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
                                },
                                identityType = item.optString("identity_type", "dish"),
                                brand = item.optString("brand").takeIf { it.isNotBlank() && it != "null" },
                                searchQuery = item.optString("search_query", name).ifBlank { name },
                                caloriesPer100 = item.optJSONObject("nutrition_per_100g")?.optDouble("kcal")?.takeIf { it.isFinite() && it in 0.0..900.0 },
                                proteinPer100 = item.optJSONObject("nutrition_per_100g")?.optDouble("protein_g")?.takeIf { it.isFinite() && it in 0.0..100.0 },
                                carbsPer100 = item.optJSONObject("nutrition_per_100g")?.optDouble("carbs_g")?.takeIf { it.isFinite() && it in 0.0..100.0 },
                                fatPer100 = item.optJSONObject("nutrition_per_100g")?.optDouble("fat_g")?.takeIf { it.isFinite() && it in 0.0..100.0 },
                                nutritionConfidence = item.optDouble("nutrition_confidence", 0.0).toFloat().coerceIn(0f, 1f),
                                nutritionNote = item.optString("nutrition_note"),
                                nutritionSource = item.optString("nutrition_source", "ai_estimate"),
                                gramsPerPiece = item.optDouble("grams_per_piece", Double.NaN).takeIf { it.isFinite() && it in 0.1..500.0 },
                                webLookup = item.optString("web_lookup").takeIf { it.isNotBlank() && it != "null" },
                                webSearchEntryPointHtml = item.optString("web_search_entry_point").takeIf { it.isNotBlank() && it != "null" },
                                webSources = buildList {
                                    val sources = item.optJSONArray("web_sources")
                                    if (sources != null) {
                                        for (sourceIndex in 0 until sources.length()) {
                                            val source = sources.optJSONObject(sourceIndex) ?: continue
                                            val title = source.optString("title").trim()
                                            val url = source.optString("url").trim()
                                            if (title.isNotBlank() && url.startsWith("https://")) {
                                                add(FoodVisionWebSource(title, url))
                                            }
                                        }
                                    }
                                },
                                localMatches = buildList {
                                    val matches = item.optJSONArray("local_matches")
                                    if (matches != null) {
                                        for (matchIndex in 0 until matches.length()) {
                                            val match = matches.optJSONObject(matchIndex) ?: continue
                                            val kcal = match.optDouble("calories_per_100", Double.NaN)
                                            val protein = match.optDouble("protein_per_100", Double.NaN)
                                            val carbs = match.optDouble("carbohydrates_per_100", Double.NaN)
                                            val fat = match.optDouble("fat_per_100", Double.NaN)
                                            if (listOf(kcal, protein, carbs, fat).all { it.isFinite() && it >= 0.0 }) {
                                                add(FoodVisionCatalogMatch(
                                                    id = match.optString("id"),
                                                    name = match.optString("name"),
                                                    brand = match.optString("brand").takeIf { it.isNotBlank() && it != "null" },
                                                    barcode = null,
                                                    sourceId = null,
                                                    caloriesPer100 = kcal,
                                                    proteinPer100 = protein,
                                                    carbsPer100 = carbs,
                                                    fatPer100 = fat,
                                                    measurementUnit = match.optString("measurement_unit", "G"),
                                                    category = match.optString("category"),
                                                    dataSource = match.optString("data_source", "USER"),
                                                    isUserCreated = match.optBoolean("is_user_created", false),
                                                    matchConfidence = match.optDouble("match_confidence", 0.0).toFloat().coerceIn(0f, 1f),
                                                    gramsPerPiece = match.optDouble("grams_per_piece", Double.NaN).takeIf { it.isFinite() && it in 0.1..500.0 }
                                                ))
                                            }
                                        }
                                    }
                                },
                                catalogMatches = buildList {
                                    val matches = item.optJSONArray("catalog_matches")
                                    if (matches != null) {
                                        for (matchIndex in 0 until matches.length()) {
                                            val match = matches.optJSONObject(matchIndex)
                                            if (match != null) {
                                                val kcal = match.optDouble("calories_per_100", Double.NaN)
                                                val protein = match.optDouble("protein_per_100", Double.NaN)
                                                val carbs = match.optDouble("carbohydrates_per_100", Double.NaN)
                                                val fat = match.optDouble("fat_per_100", Double.NaN)
                                                if (listOf(kcal, protein, carbs, fat).all { it.isFinite() && it >= 0.0 }) {
                                                    add(FoodVisionCatalogMatch(
                                                        id = match.optString("id"),
                                                        name = match.optString("name"),
                                                        brand = match.optString("brand").takeIf { it.isNotBlank() && it != "null" },
                                                        barcode = match.optString("barcode").takeIf { it.isNotBlank() && it != "null" },
                                                        sourceId = match.optString("source_id").takeIf { it.isNotBlank() && it != "null" },
                                                        caloriesPer100 = kcal,
                                                        proteinPer100 = protein,
                                                        carbsPer100 = carbs,
                                                        fatPer100 = fat,
                                                        measurementUnit = match.optString("measurement_unit", "G"),
                                                        gramsPerPiece = match.optDouble("grams_per_piece", Double.NaN).takeIf { it.isFinite() && it in 0.1..500.0 }
                                                    ))
                                                }
                                            }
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
