package pl.michakrzycha.app.data

/**
 * Conservative fallback for retailer identity when a source row has a brand but no store field.
 * Only well-documented private labels are mapped; unknown brands remain unassigned.
 * The label explicitly marks the store as inferred from the brand, not a live availability claim.
 */
object FoodRetailerBrandResolver {
    private val retailerByBrand = mapOf(
        "pilos" to "Lidl",
        "pikok" to "Lidl",
        "vemondo" to "Lidl",
        "kania" to "Lidl",
        "ryneczek lidla" to "Lidl",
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
        "gusto bello" to "Biedronka"
    )

    /**
     * Returns a transparent inferred-store label for known own brands.
     * Brand strings may contain multiple comma/semicolon-separated values.
     */
    fun inferStores(rawBrands: String?): String? {
        val brands = rawBrands?.split(Regex("[,;|/\\\\r\\\\n]+"))
            ?.map(FoodProductSearchRanking::normalize)
            ?.filter(String::isNotBlank)
            .orEmpty()
        val retailers = brands.mapNotNull(retailerByBrand::get).distinct()
        return retailers.takeIf { it.isNotEmpty() }
            ?.joinToString(" · ") { "$it (marka własna)" }
    }
}
