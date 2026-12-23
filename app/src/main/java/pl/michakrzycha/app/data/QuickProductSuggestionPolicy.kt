package pl.michakrzycha.app.data

/**
 * Curated quick-access products requested for the user's everyday diary.
 * This is intentionally a whitelist: recent history must not silently expand it.
 */
object QuickProductSuggestionPolicy {
    private val allowedNamePhrases = listOf(
        "serek wiejski",
        "twarozek ziarnisty",
        "serek ziarnisty",
        "jogurt naturalny",
        "maslanka",
        "kefir",
        "wpc 80",
        "koncentrat bialek serwatkowych",
        "kawa",
        "mleko",
        "piwo"
    )

    fun isAllowed(productName: String): Boolean {
        val normalized = FoodProductSearchRanking.normalize(productName)
        if (normalized.isBlank()) return false
        val padded = " $normalized "
        // Do not let flavoured dairy or sweetened protein variants enter a list
        // explicitly intended for plain products.
        val blockedTokens = setOf(
            "smak", "smakowy", "wanilia", "waniliowy", "waniliowe", "waniliowa",
            "truskawka", "truskawkowy", "truskawkowe", "truskawkowa",
            "owocowy", "owocowe", "czekoladowy", "czekoladowe", "czekoladowa", "slodzony",
            "slodzik", "karmel", "cookies"
        )
        if (normalized.split(' ').any { it in blockedTokens }) return false
        return allowedNamePhrases.any { phrase ->
            padded.contains(" $phrase ")
        }
    }

    /** Stable priority keeps the requested everyday staples ahead of less-used variants. */
    fun filter(products: List<FoodProduct>, limit: Int = 12): List<FoodProduct> {
        val safeLimit = limit.coerceIn(1, 30)
        return products.asSequence()
            .filter { isAllowed(it.name) }
            .distinctBy { FoodProductSearchRanking.normalize(it.name) }
            .take(safeLimit)
            .toList()
    }
}
