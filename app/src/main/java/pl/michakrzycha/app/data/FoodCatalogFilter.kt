package pl.michakrzycha.app.data

import java.text.Normalizer
import java.util.Locale

/** Local catalogue filters. They work on saved products and never require a network request. */
enum class FoodRetailer(val title: String, private val aliases: Set<String>) {
    ANY("Wszystkie sklepy", emptySet()),
    LIDL("Lidl", setOf("lidl", "pilos", "pikok", "vemondo", "kania", "ryneczek lidla")),
    BIEDRONKA("Biedronka", setOf("biedronka", "go active", "go vege", "delikate", "fruvita", "mleczna dolina", "swiatowid", "marinero", "kraina wedlin", "marletto", "vital fresh", "gusto bello"));

    fun matches(product: FoodProduct): Boolean {
        if (this == ANY) return true
        val metadata = normalize(listOfNotNull(product.stores, product.brand).joinToString(" "))
        if (aliases.any { alias -> containsPhrase(metadata, normalize(alias)) }) return true
        // Explicit retailer tags take precedence; never classify an unknown brand by guesswork.
        return when (this) {
            LIDL -> containsPhrase(normalize(product.stores.orEmpty()), "lidl")
            BIEDRONKA -> containsPhrase(normalize(product.stores.orEmpty()), "biedronka")
            ANY -> true
        }
    }

    companion object {
        internal fun normalize(value: String): String = Normalizer.normalize(
            value.lowercase(Locale.ROOT).replace('ł', 'l'),
            Normalizer.Form.NFD
        ).replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ").trim().replace(Regex("\\s+"), " ")

        private fun containsPhrase(text: String, phrase: String): Boolean =
            text.split(' ').windowed(phrase.split(' ').size).any { it.joinToString(" ") == phrase }
    }
}

/**
 * Single local filtering entry point for catalogue screens.
 * Search, retailer and food-group filters compose without depending on Shelfpedia/Open Food Facts.
 */
object FoodCatalogFilter {
    fun filter(
        products: List<FoodProduct>,
        query: String = "",
        retailer: FoodRetailer = FoodRetailer.ANY,
        group: FoodCatalogGroup = FoodCatalogGroup.ALL,
        maxResults: Int = 100
    ): List<FoodProduct> {
        val locallyEligible = products.filter { product ->
            retailer.matches(product) && FoodCatalogGroups.matches(product, group)
        }
        return if (query.isBlank()) {
            locallyEligible.take(maxResults.coerceIn(1, 500))
        } else {
            FoodProductSearchRanking.rank(locallyEligible, query, maxResults.coerceIn(1, 500))
        }
    }
}
