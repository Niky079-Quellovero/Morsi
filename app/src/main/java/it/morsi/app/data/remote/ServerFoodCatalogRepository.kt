package it.morsi.app.data.remote

import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

class ServerFoodCatalogRepository {
    suspend fun search(baseUrl: String, query: String): List<Food> = withContext(Dispatchers.IO) {
        if (!baseUrl.startsWith("https://") || query.trim().length < 2) return@withContext emptyList()
        var connection: HttpsURLConnection? = null
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            connection = (URL("${baseUrl.trimEnd('/')}/api/v1/foods/search?q=$encoded&limit=30")
                .openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode != 200) return@withContext emptyList()
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(body)
            val now = System.currentTimeMillis()
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val name = item.optString("name").trim()
                    if (name.isBlank()) continue
                    add(
                        Food(
                            id = item.optString("id"),
                            name = name,
                            brand = item.optString("brand").takeIf { it.isNotBlank() && it != "null" },
                            category = item.optString("category", "Open Food Facts"),
                            barcode = item.optString("barcode").takeIf { it.isNotBlank() && it != "null" },
                            externalId = item.optString("source_id"),
                            caloriesPer100 = item.optDouble("calories_per_100", 0.0),
                            proteinPer100 = item.optDouble("protein_per_100", 0.0),
                            carbohydratesPer100 = item.optDouble("carbohydrates_per_100", 0.0),
                            fatPer100 = item.optDouble("fat_per_100", 0.0),
                            measurementUnit = if (item.optString("measurement_unit") == "ML") MeasurementUnit.ML else MeasurementUnit.G,
                            dataSource = FoodDataSource.OPEN_FOOD_FACTS,
                            isUserCreated = false,
                            isFavorite = false,
                            createdAt = now,
                            updatedAt = now,
                            syncStatus = SyncStatus.LOCAL_ONLY,
                            gramsPerPiece = item.optDouble("grams_per_piece", Double.NaN)
                                .takeIf { it.isFinite() && it in 0.1..500.0 }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection?.disconnect()
        }
    }
}
