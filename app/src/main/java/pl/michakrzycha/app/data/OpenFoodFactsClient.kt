package pl.michakrzycha.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

/**
 * Read-only Open Food Facts search adapter.
 * Search is explicit (button press), never per keystroke, to respect API rate limits.
 */
object OpenFoodFactsClient {
    private const val ENDPOINT = "https://world.openfoodfacts.org/cgi/search.pl"
    private const val USER_AGENT = "MichaKrzycha/0.1.0 (Android nutrition tracker)"

    suspend fun search(term: String, limit: Int = 20): List<FoodProduct> = withContext(Dispatchers.IO) {
        val query = term.trim()
        require(query.length >= 2) { "Wpisz co najmniej 2 znaki." }
        val encoded = URLEncoder.encode(query, "UTF-8")
        val fields = URLEncoder.encode("code,product_name,brands,nutriments", "UTF-8")
        val url = URL("$ENDPOINT?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=$limit&fields=$fields")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 12000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IllegalStateException(
                    if (status == 429) "Limit zapytań do bazy. Spróbuj ponownie później."
                    else "Baza produktów zwróciła błąd HTTP $status."
                )
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseProducts(JSONObject(body))
        } finally {
            connection.disconnect()
        }
    }

    private fun parseProducts(root: JSONObject): List<FoodProduct> {
        val products = root.optJSONArray("products") ?: return emptyList()
        return buildList {
            for (index in 0 until products.length()) {
                val item = products.optJSONObject(index) ?: continue
                val name = item.optString("product_name").trim()
                val code = item.optString("code").trim()
                val nutrients = item.optJSONObject("nutriments") ?: continue
                val calories = firstNumber(nutrients, "energy-kcal_100g", "energy-kcal_value", "energy-kcal") ?: continue
                val protein = firstNumber(nutrients, "proteins_100g") ?: continue
                val fat = firstNumber(nutrients, "fat_100g") ?: continue
                val carbs = firstNumber(nutrients, "carbohydrates_100g") ?: continue
                if (name.isBlank() || calories < 0 || protein < 0 || fat < 0 || carbs < 0) continue
                val brand = item.optString("brands").trim()
                val displayName = if (brand.isNotBlank()) "$name ($brand)" else name
                add(
                    FoodProduct(
                        id = if (code.isNotBlank()) "off:$code" else "off:$name",
                        name = displayName,
                        caloriesPer100 = calories,
                        proteinPer100 = protein,
                        fatPer100 = fat,
                        carbohydratesPer100 = carbs
                    )
                )
            }
        }.distinctBy { it.name.lowercase() }
    }

    private fun firstNumber(json: JSONObject, vararg keys: String): Double? {
        for (key in keys) {
            if (!json.has(key) || json.isNull(key)) continue
            val value = json.optDouble(key, Double.NaN)
            if (value.isFinite()) return value
        }
        return null
    }
}