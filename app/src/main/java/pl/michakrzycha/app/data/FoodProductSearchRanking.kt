package pl.michakrzycha.app.data

import java.text.Normalizer
import java.util.Locale

/** Deterministic relevance ranking for catalogue search; it never changes nutrition values. */
object FoodProductSearchRanking {
    fun normalize(value: String): String = Normalizer.normalize(
        value.trim().lowercase(Locale.ROOT).replace('ł', 'l'),
        Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim().replace(Regex("\\s+"), " ")

    fun rank(products: List<FoodProduct>, rawQuery: String, maxResults: Int = 50): List<FoodProduct> {
        val limit = maxResults.coerceIn(1, 500)
        val query = normalize(rawQuery)
        val seenKeys = mutableSetOf<String>()
        val deduplicated = products.withIndex()
            .sortedWith(
                compareByDescending<IndexedValue<FoodProduct>> { it.value.nutrientProfile.availableNutrientCount }
                    .thenByDescending { !it.value.barcode.isNullOrBlank() }
                    .thenBy { it.index }
            )
            .map { it.value }
            .filter { product ->
                val normalizedBarcode = product.barcode?.filter(Char::isDigit).orEmpty()
                val keys = buildList {
                    add("id:" + product.id)
                    if (normalizedBarcode.isNotEmpty()) {
                        // Different GTINs can represent real package-size or recipe variants.
                        // Collapse only identical barcodes, not every same-name branded product.
                        add("ean:$normalizedBarcode")
                    } else {
                        add("name:" + normalize(product.name) + "|brand:" + normalize(product.brand.orEmpty()) + "|stores:" + normalize(product.stores.orEmpty()))
                    }
                }
                if (keys.any(seenKeys::contains)) false else {
                    seenKeys.addAll(keys)
                    true
                }
            }
        if (query.isBlank()) return deduplicated.take(limit)
        // Barcode scanners and manual entry may include spaces or common separators.
        // Treat an EAN-sized digit sequence as an identifier lookup, never as name text.
        val barcodeQuery = rawQuery.filter(Char::isDigit).takeIf { digits ->
            digits.length in 8..14 && rawQuery.all { it.isDigit() || it.isWhitespace() || it in "-_." }
        }
        if (barcodeQuery != null) {
            return deduplicated.filter { product ->
                product.barcode?.filter(Char::isDigit) == barcodeQuery
            }.take(limit)
        }
        val terms = query.split(' ').filter(String::isNotBlank)
        return deduplicated
            .mapIndexed { index, product ->
                Triple(product, score(product, query, terms), index)
            }
            .filter { it.second > 0 }
            .sortedWith(
                compareByDescending<Triple<FoodProduct, Int, Int>> { it.second }
                    .thenByDescending { it.first.nutrientProfile.availableNutrientCount }
                    .thenByDescending { !it.first.barcode.isNullOrBlank() }
                    .thenBy { it.third }
            )
            .map { it.first }
            .take(limit)
    }

    private fun score(product: FoodProduct, query: String, terms: List<String>): Int {
        val name = normalize(product.name)
        val barcode = product.barcode?.filter(Char::isDigit).orEmpty()
        if (barcode.isNotEmpty() && query.filter(Char::isDigit) == barcode) return 1200
        val searchable = normalize(listOfNotNull(product.name, product.brand, product.stores).joinToString(" "))
        if (searchable.isBlank()) return Int.MIN_VALUE
        val words = searchable.split(' ')
        val brand = normalize(product.brand.orEmpty())
        val retailer = normalize(product.stores.orEmpty())
        val brandExact = brand == query
        val retailerExact = retailer == query
        var score = when {
            name == query -> 1200
            brandExact -> 1100
            retailerExact -> 1080
            name.startsWith(query) -> 1000
            name.contains(query) -> 850
            brand.startsWith(query) -> 740
            retailer.startsWith(query) -> 720
            else -> 0
        }
        val matched = terms.count { term -> words.any { it == term } }
        val metadataMatched = terms.count { term ->
            brand.split(" ").contains(term) || retailer.split(" ").contains(term)
        }
        score += matched * 100
        score += metadataMatched * 45
        if (terms.isNotEmpty() && matched + metadataMatched == terms.size) score += 180
        if (terms.any { term -> words.any { it.startsWith(term) } }) score += 40
        return score
    }
}
