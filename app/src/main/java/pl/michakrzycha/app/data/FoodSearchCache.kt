package pl.michakrzycha.app.data

import java.util.LinkedHashMap
import java.util.Locale
import java.text.Normalizer
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Small process-wide cache for explicit Open Food Facts searches.
 *
 * Positive results live longer than empty results because the catalogue is updated
 * continuously. Access-order eviction keeps recently used queries when the limit is reached.
 */
object FoodSearchCache {
    internal data class Entry(
        val products: List<FoodProduct>,
        val expiresAtMillis: Long,
        val staleUntilMillis: Long
    )

    private const val MAX_ENTRIES = 40
    private const val RESULT_TTL_MILLIS = 10 * 60 * 1000L
    private const val EMPTY_TTL_MILLIS = 90 * 1000L
    private const val STALE_RETENTION_MILLIS = 24 * 60 * 60 * 1000L

    private val entries = LinkedHashMap<String, Entry>(MAX_ENTRIES, 0.75f, true)
    private var preferences: android.content.SharedPreferences? = null
    private const val PREFS_NAME = "food_search_cache_v1"
    private const val PREFS_KEY = "entries"
    private const val MAX_PERSISTED_CHARS = 1_000_000

    /** Attaches app-scoped storage and restores valid, unexpired cache records after process restart. */
    @Synchronized
    fun attach(context: Context) {
        if (preferences != null) return
        preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        restorePersistedEntries()
    }

    private fun restorePersistedEntries() {
        val raw = preferences?.getString(PREFS_KEY, null) ?: return
        val now = System.currentTimeMillis()
        runCatching {
            val array = JSONArray(raw)
            for (index in 0 until minOf(array.length(), MAX_ENTRIES)) {
                runCatching {
                    val item = array.optJSONObject(index) ?: return@runCatching
                    val decoded = decodePersistedEntry(item, now) ?: return@runCatching
                    entries[decoded.first] = decoded.second
                }
            }
        }
        while (entries.size > MAX_ENTRIES) entries.remove(entries.entries.iterator().next().key)
    }

    /** Decodes positive and negative cache records; empty results are valid short-lived entries. */
    internal fun decodePersistedEntry(item: JSONObject, nowMillis: Long): Pair<String, Entry>? =
        runCatching {
            val key = normalizeQuery(item.optString("key")) ?: return@runCatching null
            val expires = item.optLong("expires", 0L)
            val staleUntil = item.optLong("staleUntil", 0L)
            if (expires <= 0L || staleUntil < expires || staleUntil <= nowMillis) return@runCatching null
            val productsArray = item.optJSONArray("products") ?: return@runCatching null
            if (productsArray.length() > 100) return@runCatching null
            val products = buildList {
                for (index in 0 until minOf(productsArray.length(), 100)) {
                    val product = decodeProduct(productsArray.optJSONObject(index) ?: continue) ?: continue
                    add(product)
                }
            }
            if (products.isEmpty() && staleUntil != expires) return@runCatching null
            if (key.startsWith("ean:") && products.any { FoodBarcodeValidator.normalize(it.barcode.orEmpty()) != key.removePrefix("ean:") }) {
                return@runCatching null
            }
            if (key.startsWith("ean:") && products.size > 1) return@runCatching null
            key to Entry(products, expires, staleUntil)
        }.getOrNull()

    internal fun decodeProduct(json: JSONObject): FoodProduct? = runCatching {
        val nutrients = json.optJSONObject("nutrients") ?: JSONObject()
        fun optional(key: String): Double? = if (nutrients.has(key) && !nutrients.isNull(key))
            nutrients.optDouble(key, Double.NaN).takeIf { it.isFinite() } else null
        val product = FoodProduct(
            id = json.getString("id"), name = json.getString("name"),
            caloriesPer100 = json.getDouble("calories"), proteinPer100 = json.getDouble("protein"),
            fatPer100 = json.getDouble("fat"), carbohydratesPer100 = json.getDouble("carbs"),
            unitWeightGrams = if (json.isNull("unitWeight")) null else json.optDouble("unitWeight"),
            barcode = json.optString("barcode").takeIf { it.isNotBlank() },
            nutritionBasis = runCatching { NutritionBasis.valueOf(json.optString("basis")) }.getOrDefault(NutritionBasis.GRAMS),
            densityGramsPerMl = if (json.isNull("density")) null else json.optDouble("density"),
            brand = json.optString("brand").takeIf { it.isNotBlank() },
            stores = json.optString("stores").takeIf { it.isNotBlank() },
            nutrientProfile = FoodNutrientProfile(
                fiberGrams = optional("fiber"), sugarsGrams = optional("sugars"),
                saturatedFatGrams = optional("satFat"), sodiumMg = optional("sodium"),
                potassiumMg = optional("potassium"), calciumMg = optional("calcium"),
                ironMg = optional("iron"), magnesiumMg = optional("magnesium"),
                vitaminCMg = optional("vitC"), vitaminDMicrograms = optional("vitD"),
                vitaminB12Micrograms = optional("vitB12")
            )
        )
        product.takeIf(::isValidCacheProduct)
    }.getOrNull()

    private fun isValidCacheProduct(product: FoodProduct): Boolean =
        FoodImportPolicy.isImportable(product) &&
            product.id.isNotBlank() &&
            product.nutrientProfile.isValid() &&
            (product.unitWeightGrams == null || product.unitWeightGrams.isFinite() && product.unitWeightGrams in 0.1..5000.0) &&
            (product.densityGramsPerMl == null || product.densityGramsPerMl.isFinite() && product.densityGramsPerMl in 0.01..20.0) &&
            listOfNotNull(product.brand, product.stores).all { value -> value.none(Char::isISOControl) }

    internal fun encodeProduct(product: FoodProduct): JSONObject {
        val profile = product.nutrientProfile
        val nutrients = JSONObject()
        listOf(
            "fiber" to profile.fiberGrams, "sugars" to profile.sugarsGrams,
            "satFat" to profile.saturatedFatGrams, "sodium" to profile.sodiumMg,
            "potassium" to profile.potassiumMg, "calcium" to profile.calciumMg,
            "iron" to profile.ironMg, "magnesium" to profile.magnesiumMg,
            "vitC" to profile.vitaminCMg, "vitD" to profile.vitaminDMicrograms,
            "vitB12" to profile.vitaminB12Micrograms
        ).forEach { (name, value) -> if (value != null) nutrients.put(name, value) }
        return JSONObject().apply {
            put("id", product.id); put("name", product.name)
            put("calories", product.caloriesPer100); put("protein", product.proteinPer100)
            put("fat", product.fatPer100); put("carbs", product.carbohydratesPer100)
            put("unitWeight", product.unitWeightGrams ?: JSONObject.NULL)
            put("barcode", product.barcode ?: ""); put("basis", product.nutritionBasis.name)
            put("density", product.densityGramsPerMl ?: JSONObject.NULL)
            put("brand", product.brand ?: ""); put("stores", product.stores ?: "")
            put("nutrients", nutrients)
        }
    }

    private fun persistEntries() {
        val target = preferences ?: return
        val array = JSONArray()
        entries.forEach { (key, entry) ->
            val products = JSONArray()
            entry.products.forEach { product -> products.put(encodeProduct(product)) }
            array.put(JSONObject().apply {
                put("key", key); put("expires", entry.expiresAtMillis)
                put("staleUntil", entry.staleUntilMillis); put("products", products)
            })
        }
        // SharedPreferences is not a database: cap the serialized snapshot to avoid oversized XML.
        while (array.length() > 0 && array.toString().length > MAX_PERSISTED_CHARS) {
            array.remove(0) // Oldest persisted queries are sacrificed first; even one oversized entry is dropped.
        }
        target.edit().putString(PREFS_KEY, array.toString()).apply()
    }

    /** Returns null on a miss or expired entry; an empty list is a valid cached response. */
    @Synchronized
    fun get(query: String, nowMillis: Long = System.currentTimeMillis()): List<FoodProduct>? {
        val key = normalizeQuery(query) ?: return null
        val entry = entries[key] ?: return null
        if (entry.expiresAtMillis <= nowMillis) {
            if (entry.staleUntilMillis <= nowMillis) entries.remove(key)
            return null
        }
        return entry.products.toList()
    }

    /** Returns an expired positive result for offline fallback, never a cached empty response. */
    @Synchronized
    fun getStale(query: String, nowMillis: Long = System.currentTimeMillis()): List<FoodProduct>? {
        val key = normalizeQuery(query) ?: return null
        val entry = entries[key] ?: return null
        if (entry.expiresAtMillis > nowMillis || entry.staleUntilMillis <= nowMillis ||
            entry.products.isEmpty()
        ) return null
        return entry.products.toList()
    }

    /** Stores only bounded, immutable snapshots; empty responses use a shorter TTL. */
    @Synchronized
    fun put(
        query: String,
        products: List<FoodProduct>,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val key = normalizeQuery(query) ?: return false
        if (products.size > 100) return false
        if (products.any { !isValidCacheProduct(it) }) return false
        if (key.startsWith("ean:") && (products.size > 1 || products.any {
                FoodBarcodeValidator.normalize(it.barcode.orEmpty()) != key.removePrefix("ean:")
            })) return false
        val identities = products.flatMap { product ->
            buildList {
                add("id:" + product.id)
                product.barcode?.takeIf(String::isNotBlank)?.let { add("ean:" + it) }
            }
        }
        if (identities.toSet().size != identities.size) return false
        val snapshot = products.toList()
        val ttl = if (snapshot.isEmpty()) EMPTY_TTL_MILLIS else RESULT_TTL_MILLIS
        val expiresAt = nowMillis + ttl
        val staleUntil = if (snapshot.isEmpty()) expiresAt else expiresAt + STALE_RETENTION_MILLIS
        entries[key] = Entry(snapshot, expiresAt, staleUntil)
        while (entries.size > MAX_ENTRIES) {
            val oldestKey = entries.entries.iterator().next().key
            entries.remove(oldestKey)
        }
        persistEntries()
        return true
    }

    @Synchronized
    fun clear() {
        entries.clear()
        preferences?.edit()?.remove(PREFS_KEY)?.apply()
    }

    /** Exposed for deterministic regression tests and diagnostics, not for UI display. */
    @Synchronized
    internal fun size(): Int = entries.size

    private fun normalizeQuery(query: String): String? {
        val trimmed = query.filterNot(Char::isISOControl).trim()
        if (trimmed.startsWith("ean:", ignoreCase = true)) {
            val barcode = FoodBarcodeValidator.normalize(trimmed.substringAfter(":")) ?: return null
            return "ean:$barcode"
        }
        val normalized = Normalizer.normalize(
            query.filterNot(Char::isISOControl)
                .trim()
                .replace(Regex("\\s+"), " ")
                .replace('ł', 'l').replace('Ł', 'L')
                .lowercase(Locale.ROOT),
            Normalizer.Form.NFD
        ).replace(Regex("\\p{Mn}+"), "")
        return normalized.takeIf { it.length in 2..120 }
    }
}
