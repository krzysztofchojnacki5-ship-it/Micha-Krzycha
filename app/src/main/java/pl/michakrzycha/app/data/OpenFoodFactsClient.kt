package pl.michakrzycha.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.net.URL
import java.net.URLEncoder

/**
 * Read-only Open Food Facts search adapter.
 * Search is explicit (button press), never per keystroke, to respect API rate limits.
 */
object OpenFoodFactsClient {
    // Full-text search_terms is supported by the legacy search API, not /api/v2/search.
    // OFF's current documentation explicitly states that v2 is filter-based only.
    private const val ENDPOINT = "https://world.openfoodfacts.org/cgi/search.pl"
    private const val USER_AGENT = "MichaKrzycha Android nutrition tracker"
    private const val MAX_RESPONSE_BYTES = 5 * 1024 * 1024
    private const val MAX_PRODUCTS_PER_RESPONSE = 100
    private const val BARCODE_ENDPOINT = "https://world.openfoodfacts.org/api/v2/product/"
    private const val PRODUCT_FIELDS = "code,product_name,product_name_pl,product_name_en,generic_name,generic_name_pl,generic_name_en,brands,brands_tags,stores,stores_tags,quantity,nutriments"

    suspend fun search(term: String, limit: Int = 40): List<FoodProduct> = withContext(Dispatchers.IO) {
        val query = FoodSearchQueryNormalizer.normalize(term)
        require(FoodSearchQueryNormalizer.isValid(query)) { "Wpisz od 2 do 120 znaków, zawierających co najmniej dwie litery lub cyfry." }
        val safeLimit = limit.coerceIn(1, 50)
        suspend fun request(searchTerm: String): List<FoodProduct> {
            val url = buildSearchUrl(searchTerm, safeLimit)
            return retryTransient {
                val connection = openJsonConnection(url)
                try {
                    requireSuccessfulResponse(connection, "Limit zapytań do bazy.")
                    FoodProductSearchRanking.rank(
                        parseSearchResponse(readResponseBody(connection)),
                        searchTerm,
                        safeLimit
                    )
                } finally {
                    connection.disconnect()
                }
            }
        }

        val primaryResults = request(query)
        // Keep a good exact response fast. If OFF returns only one or two rows for
        // a multi-word query, supplement it: the provider may have matched only one
        // indexed token even though more relevant products exist.
        val targetCandidateCount = minOf(3, safeLimit)
        if (primaryResults.size >= targetCandidateCount) return@withContext primaryResults

        // OFF can miss useful products when one phrase token is absent from its index.
        // Keep the original rows and merge a bounded set of less restrictive searches.
        val fallbackQueries = buildFallbackQueries(query)
        if (fallbackQueries.isEmpty()) return@withContext primaryResults

        val candidates = LinkedHashMap<String, FoodProduct>()
        fun addCandidates(products: List<FoodProduct>) {
            products.forEach { product ->
                val code = product.barcode?.filter(Char::isDigit)?.takeIf { it.isNotBlank() }
                val identity = code?.let { "ean:$it" } ?: "id:${product.id}"
                candidates.putIfAbsent(identity, product)
            }
        }
        addCandidates(primaryResults)
        for (fallbackQuery in fallbackQueries) {
            addCandidates(request(fallbackQuery))
            // A small result pool is enough; avoid spending extra requests unnecessarily.
            if (candidates.size >= maxOf(targetCandidateCount, safeLimit)) break
        }

        if (candidates.isEmpty()) return@withContext emptyList()
        val precise = FoodProductSearchRanking.rank(candidates.values.toList(), query, safeLimit)
        if (precise.isNotEmpty()) precise
        else FoodProductSearchRanking.rank(candidates.values.toList(), fallbackQueries.first(), safeLimit)
    }

    /**
     * Produces at most two fallback phrases from informative query words.
     * Common Polish function words are excluded so e.g. "tuńczyk w sosie własnym"
     * can still find useful rows when OFF indexes only part of the phrase.
     */
    internal fun buildFallbackQueries(rawQuery: String): List<String> {
        val query = FoodSearchQueryNormalizer.normalize(rawQuery)
        val ignored = setOf("i", "w", "we", "z", "ze", "na", "do", "od", "po", "o", "a", "oraz")
        val tokens = query.split(Regex("\\s+"))
            .map { it.trim(',', '.', ';', ':', '/', '\\', '-', '_') }
            .filter { it.length >= 3 && it.lowercase(Locale.ROOT) !in ignored }
            .distinctBy { FoodProductSearchRanking.normalize(it) }
        if (tokens.size < 2) return emptyList()

        // Preserve the user's word order for common phrases ("tuńczyk sos własny"),
        // then try the most informative words if the query contains filler terms.
        val ordered = tokens
        val longestFirst = tokens.sortedWith(
            compareByDescending<String> { it.length }.thenBy { it.lowercase(Locale.ROOT) }
        )
        val candidates = buildList {
            if (ordered.size >= 2) add(ordered.take(2).joinToString(" "))
            if (ordered.size >= 3) add(ordered.take(3).joinToString(" "))
            if (ordered.size >= 2) add(longestFirst.take(2).joinToString(" "))
            if (ordered.size >= 3) add(ordered.takeLast(2).joinToString(" "))
        }
        return candidates.map(FoodSearchQueryNormalizer::normalize)
            .filter { it.length >= 2 && !it.equals(query, ignoreCase = true) }
            .distinctBy { FoodProductSearchRanking.normalize(it) }
            .take(2)
    }

    /** Builds a real full-text OFF search request (the v2 endpoint does not support search_terms). */
    internal fun buildSearchUrl(term: String, limit: Int = 20): URL {
        val query = FoodSearchQueryNormalizer.normalize(term)
        require(FoodSearchQueryNormalizer.isValid(query)) { "Wpisz od 2 do 120 znaków, zawierających co najmniej dwie litery lub cyfry." }
        val safeLimit = limit.coerceIn(1, 50)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val fields = URLEncoder.encode(PRODUCT_FIELDS, "UTF-8")
        return URL("$ENDPOINT?search_terms=$encoded&search_simple=1&action=process&json=1&lc=pl&cc=pl&sort_by=unique_scans_n&page=1&page_size=$safeLimit&fields=$fields")
    }

    /** Looks up a single product by its barcode without downloading a search catalogue. */
    suspend fun lookupBarcode(rawBarcode: String): FoodProduct? = withContext(Dispatchers.IO) {
        val barcode = FoodBarcodeValidator.normalize(rawBarcode)
            ?: throw IllegalArgumentException("Kod musi mieć 8, 12, 13 lub 14 cyfr i poprawną sumę kontrolną.")
        val fields = URLEncoder.encode(PRODUCT_FIELDS, "UTF-8")
        val url = URL(BARCODE_ENDPOINT + barcode + "?fields=" + fields)
        retryTransient {
            val connection = openJsonConnection(url)
            try {
                // Open Food Facts uses HTTP 404 as the normal "product not found" response.
                // Treat it as an empty lookup, not as a transport/API failure.
                if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return@retryTransient null
                requireSuccessfulResponse(connection, "Limit zapytań Open Food Facts.")
                val root = JSONObject(readResponseBody(connection))
                val status = root.optInt("status", -1)
                if (status == 0) {
                    null
                } else if (status != 1) {
                    throw IllegalStateException("Open Food Facts zwrócił nieprawidłową odpowiedź dla kodu produktu.")
                } else {
                    val product = root.optJSONObject("product")
                        ?: throw IllegalStateException("Open Food Facts potwierdził kod, ale nie zwrócił danych produktu.")
                    val returnedCode = product.optString("code").filter(Char::isDigit)
                    if (returnedCode.isBlank()) {
                        product.put("code", barcode)
                    } else if (FoodBarcodeValidator.normalize(returnedCode) != barcode) {
                        throw IllegalStateException("Baza zwróciła produkt z innym kodem kreskowym. Wynik nie został przypisany do skanowanego produktu.")
                    }
                    val wrapper = JSONObject().put("products", org.json.JSONArray().put(product))
                        val parsed = parseProducts(wrapper).firstOrNull()
                        if (parsed != null) {
                            parsed
                        } else {
                            val productName = productDisplayName(product)
                            if (productName.isBlank()) null else {
                                throw IllegalStateException(
                                    "Kod został rozpoznany. Produkt „$productName” jest w Open Food Facts, " +
                                        "ale brakuje w nim kompletnych wartości kcal, białka, tłuszczu i węglowodanów. " +
                                        "Nie dodaję niepełnych danych, żeby nie zafałszować bilansu."
                                )
                            }
                        }
                    }
            } finally {
                connection.disconnect()
            }
        }
    }

    /** Fetches one bounded page from a public food category; never downloads the whole database. */
    suspend fun searchCategory(
        categoryTag: String,
        limit: Int = 100,
        page: Int = 1
    ): List<FoodProduct> = withContext(Dispatchers.IO) {
        val normalizedTag = normalizeCategoryTag(categoryTag)
        val safePage = normalizeCategoryPage(page)
        val safeLimit = limit.coerceIn(1, 100)
        val fields = URLEncoder.encode(PRODUCT_FIELDS, "UTF-8")
        val tag = URLEncoder.encode(normalizedTag, "UTF-8")
        val url = URL("https://world.openfoodfacts.org/api/v2/search?categories_tags_en=$tag&lc=pl&cc=pl&page=$safePage&page_size=$safeLimit&fields=$fields")
        retryTransient {
            val connection = openJsonConnection(url, readTimeoutMillis = 15000)
            try {
                requireSuccessfulResponse(connection, "Limit zapytań Open Food Facts.")
                parseSearchResponse(readResponseBody(connection))
            } finally {
                connection.disconnect()
            }
        }
    }

    internal fun normalizeCategoryTag(categoryTag: String): String {
        val normalized = categoryTag.trim().lowercase(java.util.Locale.ROOT)
        require(normalized.matches(Regex("[a-z0-9-]{2,80}"))) { "Nieprawidłowa kategoria." }
        return normalized
    }

    internal fun normalizeCategoryPage(page: Int): Int {
        require(page in 1..10000) { "Nieprawidłowy numer strony." }
        return page
    }

    private class TransientServiceException(
        message: String,
        val retryDelayMillis: Long = 500L
    ) : IllegalStateException(message)

    /** Retries only transient gateway/service failures; validation and 4xx errors are not retried. */
    private suspend fun <T> retryTransient(block: suspend () -> T): T {
        var attempt = 0
        while (true) {
            try {
                return block()
            } catch (error: TransientServiceException) {
                if (attempt >= 2) throw error
                delay(error.retryDelayMillis.coerceIn(500L, 15_000L))
                attempt++
            }
        }
    }

    /** Uses one consistent HTTP policy for search, barcode and category endpoints. */
    private fun openJsonConnection(url: URL, readTimeoutMillis: Int = 12000): HttpURLConnection =
        (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = readTimeoutMillis
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }

    /** Accepts both numeric seconds and the HTTP-date form of Retry-After. */
    private fun parseRetryAfterSeconds(rawHeader: String?): Long? {
        val raw = rawHeader?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        raw.toLongOrNull()?.let { return it.takeIf { seconds -> seconds in 1..3600 } }
        return runCatching {
            val formatter = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("GMT")
            }
            val retryAtMillis = formatter.parse(raw)?.time ?: return@runCatching null
            (retryAtMillis - System.currentTimeMillis()) / 1000L
        }.getOrNull()?.takeIf { it in 1..3600 }
    }

    /** Honors numeric or date-form Retry-After values so rate-limit feedback is actionable. */
    private fun requireSuccessfulResponse(connection: HttpURLConnection, rateLimitMessage: String) {
        val status = try {
            connection.responseCode
        } catch (_: SocketTimeoutException) {
            throw TransientServiceException("Przekroczono czas oczekiwania na bazę produktów. Ponawiam próbę.")
        } catch (_: java.net.ConnectException) {
            throw TransientServiceException("Nie udało się połączyć z bazą produktów. Ponawiam próbę.")
        } catch (_: java.net.SocketException) {
            throw TransientServiceException("Połączenie z bazą produktów zostało przerwane. Ponawiam próbę.")
        } catch (_: UnknownHostException) {
            throw IllegalStateException("Brak połączenia z internetem. Sprawdź sieć i spróbuj ponownie.")
        } catch (_: IOException) {
            throw TransientServiceException("Wystąpił przejściowy błąd komunikacji z bazą produktów. Ponawiam próbę.")
        }
        if (status !in 200..299) {
            if (status == 429) {
                val retryAfterSeconds = parseRetryAfterSeconds(connection.getHeaderField("Retry-After"))
                if (retryAfterSeconds != null && retryAfterSeconds <= 15L) {
                    throw TransientServiceException(
                        "$rateLimitMessage Serwer prosi o odczekanie $retryAfterSeconds s przed ponowieniem.",
                        retryAfterSeconds * 1000L
                    )
                }
                val suffix = retryAfterSeconds?.let { " Spróbuj ponownie za około $it s." }
                    ?: " Spróbuj ponownie później."
                throw IllegalStateException(rateLimitMessage + suffix)
            }
            if (status in setOf(408, 425, 500, 502, 503, 504)) {
                throw TransientServiceException("Usługa produktów jest chwilowo niedostępna (HTTP $status).")
            }
            throw IllegalStateException("Baza produktów zwróciła błąd HTTP $status.")
        }
    }

    /** Enforces the same response-size ceiling for search, barcode and category endpoints. */
    private fun readResponseBody(connection: HttpURLConnection): String {
        val declaredLength = connection.contentLengthLong
        require(declaredLength < 0L || declaredLength <= MAX_RESPONSE_BYTES) {
            "Odpowiedź bazy produktów jest zbyt duża. Zmniejsz zakres wyszukiwania."
        }
        return try {
            connection.inputStream.use { readBoundedBody(it) }
        } catch (_: SocketTimeoutException) {
            throw TransientServiceException("Pobieranie produktów trwało zbyt długo. Ponawiam próbę.")
        } catch (_: java.net.ConnectException) {
            throw TransientServiceException("Połączenie z bazą produktów zostało przerwane podczas pobierania. Ponawiam próbę.")
        } catch (_: java.net.SocketException) {
            throw TransientServiceException("Wystąpił problem z połączeniem podczas pobierania produktów. Ponawiam próbę.")
        } catch (_: UnknownHostException) {
            throw IllegalStateException("Brak połączenia z internetem. Sprawdź sieć i spróbuj ponownie.")
        } catch (_: IOException) {
            throw TransientServiceException("Pobieranie z bazy produktów zostało przerwane. Ponawiam próbę.")
        }
    }

    private fun readBoundedBody(input: java.io.InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= MAX_RESPONSE_BYTES) {
                "Odpowiedź bazy produktów jest zbyt duża. Zmniejsz zakres wyszukiwania."
            }
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }
    private fun sanitizeSourceText(raw: String, maxLength: Int): String =
        raw.filter { !it.isISOControl() && Character.getType(it) != Character.FORMAT.toInt() }
            .replace(Regex("[\\u00A0\\u202F\\t\\r\\n]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLength)

    /** Reads OFF tag metadata whether the API supplies a JSON array or a comma-separated string. */
    private fun sourceTags(item: JSONObject, field: String, maxItems: Int = 3): String {
        val rawValues = item.optJSONArray(field)?.let { array ->
            buildList {
                for (index in 0 until minOf(array.length(), 20)) {
                    val value = array.optString(index).takeIf { it.isNotBlank() } ?: continue
                    add(value)
                }
            }
        } ?: item.optString(field).split(',')
        return rawValues.asSequence()
            .map { sanitizeSourceText(it.replace('-', ' ').replace('_', ' '), 60) }
            .filter { it.isNotBlank() && it.lowercase(Locale.ROOT) !in setOf("null", "unknown", "none") }
            .distinctBy { FoodProductSearchRanking.normalize(it) }
            .take(maxItems)
            .joinToString(" ")
    }

    /** Prefer a localized label, then a generic product description when the label is absent. */
    private fun productDisplayName(item: JSONObject): String {
        val name = sanitizeSourceText(
            item.optString("product_name_pl").takeIf { it.isNotBlank() }
                ?: item.optString("generic_name_pl").takeIf { it.isNotBlank() }
                ?: item.optString("product_name").takeIf { it.isNotBlank() }
                ?: item.optString("generic_name").takeIf { it.isNotBlank() }
                ?: item.optString("product_name_en").takeIf { it.isNotBlank() }
                ?: item.optString("generic_name_en"),
            150
        )
        if (name.isBlank()) return name

        // Package size helps distinguish otherwise identical variants in the result list.
        val quantity = sanitizeSourceText(item.optString("quantity"), 40)
        if (quantity.isBlank()) return name
        val nameTokens = FoodProductSearchRanking.normalize(name).split(' ').filter(String::isNotBlank)
        val quantityTokens = FoodProductSearchRanking.normalize(quantity).split(' ').filter(String::isNotBlank)
        val quantityAlreadyInName = quantityTokens.isNotEmpty() &&
            quantityTokens.size <= nameTokens.size &&
            nameTokens.windowed(quantityTokens.size).any { it == quantityTokens }
        return if (quantityAlreadyInName) name else "$name · $quantity"
    }

    private fun parseSearchResponse(body: String): List<FoodProduct> {
        if (body.isBlank()) {
            throw IllegalStateException("Open Food Facts zwrócił pustą odpowiedź. Spróbuj ponownie.")
        }
        val root = try {
            JSONObject(body)
        } catch (_: org.json.JSONException) {
            throw IllegalStateException("Open Food Facts zwrócił nieprawidłowe dane zamiast odpowiedzi JSON.")
        }
        val products = root.optJSONArray("products")
            ?: throw IllegalStateException("Odpowiedź Open Food Facts nie zawiera listy produktów. Spróbuj ponownie.")
        if (products.length() > MAX_PRODUCTS_PER_RESPONSE) {
            throw IllegalStateException("Open Food Facts zwrócił zbyt wiele produktów w jednej odpowiedzi.")
        }
        val parsed = parseProducts(root)
        if (products.length() > 0 && parsed.isEmpty()) {
            val namedCount = countNamedProducts(products)
            val incompleteCount = countProductsMissingCoreNutrition(products)
            if (incompleteCount > 0) {
                throw IllegalStateException(
                    "Open Food Facts znalazł $incompleteCount produkt(ów), ale nie udostępnia kompletu " +
                        "kalorii, białka, tłuszczu i węglowodanów na 100 g lub 100 ml. " +
                        "Nie dodaję niepełnych danych do bilansu. Spróbuj pełniejszej nazwy albo kodu kreskowego."
                )
            }
            if (namedCount == 0) {
                throw IllegalStateException(
                    "Open Food Facts zwrócił rekordy bez czytelnych nazw produktów. " +
                        "Wyników nie można bezpiecznie przedstawić. Spróbuj ponownie lub użyj kodu kreskowego."
                )
            }
            throw IllegalStateException(
                "Open Food Facts zwrócił produkty, ale ich dane nie przeszły walidacji " +
                    "(np. kod kreskowy lub wartości odżywcze). Spróbuj innej nazwy albo kodu kreskowego."
            )
        }
        return parsed
    }

    /** Counts readable product labels independently from nutrition completeness. */
    private fun countNamedProducts(products: org.json.JSONArray): Int {
        var named = 0
        for (index in 0 until minOf(products.length(), MAX_PRODUCTS_PER_RESPONSE)) {
            val item = products.optJSONObject(index) ?: continue
            if (productDisplayName(item).isNotBlank()) named++
        }
        return named
    }

    private fun countProductsMissingCoreNutrition(products: org.json.JSONArray): Int {
        var incomplete = 0
        for (index in 0 until minOf(products.length(), MAX_PRODUCTS_PER_RESPONSE)) {
            val item = products.optJSONObject(index) ?: continue
            val name = productDisplayName(item)
            if (name.isBlank()) continue
            val nutrients = item.optJSONObject("nutriments")
            if (nutrients == null) {
                incomplete++
                continue
            }
            val hasCompleteGrams = listOf(
                "energy-kcal_100g", "proteins_100g", "fat_100g", "carbohydrates_100g"
            ).all { firstNumber(nutrients, it) != null } ||
                (firstNumber(nutrients, "energy_100g") != null &&
                    listOf("proteins_100g", "fat_100g", "carbohydrates_100g").all { firstNumber(nutrients, it) != null })
            val hasCompleteMilliliters = listOf(
                "energy-kcal_100ml", "proteins_100ml", "fat_100ml", "carbohydrates_100ml"
            ).all { firstNumber(nutrients, it) != null } ||
                (firstNumber(nutrients, "energy_100ml") != null &&
                    listOf("proteins_100ml", "fat_100ml", "carbohydrates_100ml").all { firstNumber(nutrients, it) != null })
            if (!hasCompleteGrams && !hasCompleteMilliliters) incomplete++
        }
        return incomplete
    }

    internal fun parseProducts(root: JSONObject): List<FoodProduct> {
        val products = root.optJSONArray("products") ?: return emptyList()
        return buildList {
            for (index in 0 until minOf(products.length(), MAX_PRODUCTS_PER_RESPONSE)) {
                val item = products.optJSONObject(index) ?: continue
                try {
                val name = productDisplayName(item)
                val code = item.optString("code").filterNot(Char::isISOControl).trim()
                val nutrients = item.optJSONObject("nutriments") ?: continue
                val gramCalories = firstNumber(nutrients, "energy-kcal_100g")
                    ?: firstNumber(nutrients, "energy_100g")?.div(4.184)
                val gramProtein = firstNumber(nutrients, "proteins_100g")
                val gramFat = firstNumber(nutrients, "fat_100g")
                val gramCarbs = firstNumber(nutrients, "carbohydrates_100g")
                val mlCalories = firstNumber(nutrients, "energy-kcal_100ml")
                    ?: firstNumber(nutrients, "energy_100ml")?.div(4.184)
                val mlProtein = firstNumber(nutrients, "proteins_100ml")
                val mlFat = firstNumber(nutrients, "fat_100ml")
                val mlCarbs = firstNumber(nutrients, "carbohydrates_100ml")

                // Keep all four core values on one declared basis. Never mix partial
                // per-100-g data with per-100-ml values from the same API response.
                val basis: NutritionBasis
                val calories: Double
                val protein: Double
                val fat: Double
                val carbs: Double
                if (gramCalories != null && gramProtein != null && gramFat != null && gramCarbs != null) {
                    basis = NutritionBasis.GRAMS
                    calories = gramCalories
                    protein = gramProtein
                    fat = gramFat
                    carbs = gramCarbs
                } else if (mlCalories != null && mlProtein != null && mlFat != null && mlCarbs != null) {
                    basis = NutritionBasis.MILLILITERS
                    calories = mlCalories
                    protein = mlProtein
                    fat = mlFat
                    carbs = mlCarbs
                } else {
                    continue
                }
                if (name.isBlank() || name.length > 180 || code.length !in 4..32) continue
                if (code.any { it !in '0'..'9' }) continue
                // If the provider returns a standard GTIN length, reject a bad check digit.
                if (code.length in setOf(8, 12, 13, 14) && FoodBarcodeValidator.normalize(code) == null) continue
                if (calories !in 0.0..1000.0 || protein !in 0.0..100.0 || fat !in 0.0..100.0 || carbs !in 0.0..100.0) continue
                // A small tolerance covers label rounding; larger macro totals are implausible.
                if (protein + fat + carbs > 105.0) continue
                val brand = sanitizeSourceText(
                    item.optString("brands").takeIf { it.isNotBlank() }
                        ?: sourceTags(item, "brands_tags"),
                    120
                )
                val sourceStores = sanitizeSourceText(item.optString("stores"), 240)
                val taggedStores = sourceTags(item, "stores_tags", maxItems = 5)
                val stores = sourceStores.takeIf { it.isNotBlank() }
                    ?: taggedStores.takeIf { it.isNotBlank() }
                    ?: FoodRetailerBrandResolver.inferStores(brand)
                add(
                    FoodProduct(
                        id = "off:$code",
                        name = name,
                        caloriesPer100 = calories,
                        proteinPer100 = protein,
                        fatPer100 = fat,
                        carbohydratesPer100 = carbs,
                        barcode = code,
                        nutritionBasis = basis,
                        brand = brand.takeIf { it.isNotBlank() },
                        stores = stores,
                        nutrientProfile = parseNutrientProfile(nutrients, basis)
                    )
                )
                } catch (_: RuntimeException) {
                    // A malformed catalogue row must not discard otherwise valid products
                    // from the same Open Food Facts response.
                    continue
                }
            }
        }.distinctBy { it.id }
    }

    /**
     * Open Food Facts normalized _100g values are expressed in grams for weight-based
     * nutrients, including minerals and vitamins; for liquid products the normalized
     * _100g value represents 100 ml. Older responses may also expose _100ml fields.
     * Convert to FoodNutrientProfile units. Missing fields remain null, never zero.
     */
    private fun parseNutrientProfile(nutrients: JSONObject, basis: NutritionBasis): FoodNutrientProfile {
        fun value(name: String): Double? = if (basis == NutritionBasis.GRAMS) {
            firstNumber(nutrients, name + "_100g")
        } else {
            firstNumber(nutrients, name + "_100ml", name + "_100g")
        }
        val profile = FoodNutrientProfile(
            fiberGrams = value("fiber"),
            sugarsGrams = value("sugars"),
            saturatedFatGrams = value("saturated-fat"),
            sodiumMg = value("sodium")?.times(1000.0),
            potassiumMg = value("potassium")?.times(1000.0),
            calciumMg = value("calcium")?.times(1000.0),
            ironMg = value("iron")?.times(1000.0),
            magnesiumMg = value("magnesium")?.times(1000.0),
            vitaminCMg = value("vitamin-c")?.times(1000.0),
            vitaminDMicrograms = value("vitamin-d")?.times(1_000_000.0),
            vitaminB12Micrograms = value("vitamin-b12")?.times(1_000_000.0)
        )
        return if (profile.isValid()) profile else FoodNutrientProfile()
    }

    private fun firstNumber(json: JSONObject, vararg keys: String): Double? {
        for (key in keys) {
            if (!json.has(key) || json.isNull(key)) continue
            val value = json.optDouble(key, Double.NaN)
            if (value.isFinite() && value >= 0.0) return value
        }
        return null
    }
}