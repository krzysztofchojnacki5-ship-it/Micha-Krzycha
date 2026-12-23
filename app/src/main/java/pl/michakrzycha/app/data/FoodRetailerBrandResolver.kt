package pl.michakrzycha.app.data

/**
 * Conservative fallback for retailer identity when a source row has a brand but no store field.
 * Only well-documented private labels are mapped; unknown brands remain unassigned.
 * The label explicitly marks the store as inferred from the brand, not a live availability claim.
 */
object FoodRetailerBrandResolver {
    private val retailerByBrand = mapOf(
        // Lidl
        "pilos" to "Lidl",
        "pikok" to "Lidl",
        "vemondo" to "Lidl",
        "kania" to "Lidl",
        "ryneczek lidla" to "Lidl",
        "milbona" to "Lidl",
        "alesto" to "Lidl",
        "fin carre" to "Lidl",
        "chef select" to "Lidl",
        "freeway" to "Lidl",
        "solevita" to "Lidl",
        "freshona" to "Lidl",
        "favorina" to "Lidl",
        "snack day" to "Lidl",
        "cien" to "Lidl",
        "w5" to "Lidl",
        // Biedronka
        "go active" to "Biedronka",
        "delikate" to "Biedronka",
        "fruvita" to "Biedronka",
        "mleczna dolina" to "Biedronka",
        "swiatowid" to "Biedronka",
        "marinero" to "Biedronka",
        "kraina wedlin" to "Biedronka",
        "marletto" to "Biedronka",
        "vital fresh" to "Biedronka",
        "go vege" to "Biedronka",
        "gusto bello" to "Biedronka",
        // Aldi
        "milfina" to "Aldi",
        "milsani" to "Aldi",
        "choceur" to "Aldi",
        "sweet valley" to "Aldi",
        "snack fun" to "Aldi",
        "gourmet finest cuisine" to "Aldi",
        "cucina" to "Aldi",
        "kings crown" to "Aldi",
        "king s crown" to "Aldi",
        // Kaufland
        "k classic" to "Kaufland",
        "k bio" to "Kaufland",
        "k favorites" to "Kaufland",
        "k favourites" to "Kaufland"
    )

    /**
     * Returns a transparent inferred-store label for known own brands.
     * Brand strings may contain multiple comma/semicolon-separated values.
     */
    fun inferStores(rawBrands: String?): String? {
        val brands = rawBrands?.split(Regex("[,;|/\\r\\n]+"))
            ?.map(::normalizeBrand)
            ?.filter(String::isNotBlank)
            .orEmpty()
        val retailers = brands.mapNotNull(retailerByBrand::get).distinct()
        return retailers.takeIf { it.isNotEmpty() }
            ?.joinToString(" · ") { "$it (marka własna)" }
    }

    /**
     * OFF brand tags may be language-prefixed (e.g. "en:pilos") and can contain
     * trademark punctuation or repeated whitespace. Normalize only the label,
     * never the original brand shown to the user.
     */
    private fun normalizeBrand(raw: String): String {
        val withoutLanguage = raw.trim().replace(Regex("^[a-z]{2,3}:"), "")
        val withoutLegalSuffix = withoutLanguage.replace(
            Regex("\\b(®|™|\\(r\\)|\\(tm\\))\\b", RegexOption.IGNORE_CASE),
            " "
        )
        return FoodProductSearchRanking.normalize(withoutLegalSuffix)
    }
}
