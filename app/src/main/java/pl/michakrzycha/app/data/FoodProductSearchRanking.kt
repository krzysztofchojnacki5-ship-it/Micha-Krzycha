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
        val barcodeQuery = if (rawQuery.all { it.isDigit() || it.isWhitespace() || it in "-_." }) {
            // Strip visual separators before checksum validation; scanners commonly insert spaces or dashes.
            FoodBarcodeValidator.normalize(rawQuery.filter(Char::isDigit))
        } else null
        if (barcodeQuery != null) {
            return deduplicated.filter { product ->
                FoodBarcodeValidator.normalize(product.barcode.orEmpty()) == barcodeQuery
            }.take(limit)
        }
        val terms = query.split(' ').filter(String::isNotBlank).distinct()
        // Normalize each candidate once. Search ranking runs on every edit, so avoiding
        // repeated Unicode normalization and tokenization materially reduces allocations.
        return deduplicated
            .mapIndexed { index, product ->
                val name = normalize(product.name)
                val brand = normalize(product.brand.orEmpty())
                val retailer = normalize(product.stores.orEmpty())
                Triple(product, score(query, terms, name, brand, retailer), index)
            }
            .filter { it.second > 0 }
            .sortedWith(
                compareByDescending<Triple<FoodProduct, Int, Int>> { it.second }
                    // When relevance is equal, prefer concise names with fewer unrelated tokens.
                    .thenBy { normalize(it.first.name).split(' ').size }
                    .thenBy { normalize(it.first.name).length }
                    .thenByDescending { it.first.nutrientProfile.availableNutrientCount }
                    .thenByDescending { !it.first.barcode.isNullOrBlank() }
                    .thenBy { it.third }
            )
            .map { it.first }
            .take(limit)
    }

    private fun score(
        query: String,
        terms: List<String>,
        name: String,
        brand: String,
        retailer: String
    ): Int {
        if (name.isBlank() && brand.isBlank() && retailer.isBlank()) return Int.MIN_VALUE
        val nameWords = name.split(' ').filter(String::isNotBlank)
        val brandWords = brand.split(' ').filter(String::isNotBlank)
        val retailerWords = retailer.split(' ').filter(String::isNotBlank)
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

        // Score name tokens separately from metadata: a real product-name match must
        // outrank an incidental brand/store match with the same words.
        val nameExactMatches = terms.count { term -> nameWords.any { it == term } }
        val namePrefixMatches = terms.count { term ->
            term.length >= 2 && nameWords.any { it.startsWith(term) && it != term }
        }
        val metadataExactMatches = terms.count { term ->
            brandWords.contains(term) || retailerWords.contains(term)
        }
        val metadataPrefixMatches = terms.count { term ->
            term.length >= 2 && (
                brandWords.any { it.startsWith(term) && it != term } ||
                    retailerWords.any { it.startsWith(term) && it != term }
                )
        }
        val nameCoverage = nameExactMatches + namePrefixMatches
        val totalCoverage = terms.count { term ->
            nameWords.any { it == term || (term.length >= 2 && it.startsWith(term)) } ||
                brandWords.any { it == term || (term.length >= 2 && it.startsWith(term)) } ||
                retailerWords.any { it == term || (term.length >= 2 && it.startsWith(term)) }
        }

        // Exact full-name and phrase matches should stay ahead of loose token matches.
        if (name == query) score += 500
        else if (name.startsWith(query)) score += 220
        else if (name.contains(query)) score += 160
        if (brand == query) score += 180
        if (retailer == query) score += 140
        score += nameExactMatches * 125
        score += namePrefixMatches * 85
        // Exact brand/store matches should beat incidental prefixes inside unrelated product names.
        score += metadataExactMatches * 300
        score += metadataPrefixMatches * 20
        if (terms.isNotEmpty() && nameCoverage == terms.size) score += 240
        if (terms.isNotEmpty() && totalCoverage == terms.size) score += 180
        if (terms.size > 1 && name.contains(query)) score += 90
        // Penalize incomplete multi-word matches so unrelated products matching only
        // one common word do not crowd out products matching the whole query.
        if (terms.size > 1 && totalCoverage < terms.size) score -= (terms.size - totalCoverage) * 50
        return score
    }
}
