package pl.michakrzycha.app.data

/**
 * Practical browse groups inferred from product names; classification never changes nutrition data.
 * Matching uses normalized word prefixes to support Polish variants without broad substring collisions.
 */
enum class FoodCatalogGroup(val title: String) {
    ALL("Wszystkie"),
    BREAD("Pieczywo"),
    FRUIT("Owoce"),
    VEGETABLE("Warzywa"),
    DAIRY("Nabiał i sery"),
    MEAT_FISH("Mięso i ryby"),
    DRY_GOODS("Kasze, ryż i makarony"),
    OTHER("Pozostałe")
}

object FoodCatalogGroups {
    private fun tokens(name: String): List<String> =
        FoodProductSearchRanking.normalize(name).split(Regex("\\s+")).filter(String::isNotBlank)

    private fun hasPrefix(tokens: List<String>, vararg prefixes: String): Boolean =
        tokens.any { token -> prefixes.any(token::startsWith) }

    fun classify(product: FoodProduct): FoodCatalogGroup {
        val words = tokens(product.name)
        // Flavour words describe a variant, not the product's main food group.
        val flavorMarker = words.indexOfFirst { it in setOf("smaku", "aromacie", "aromatu") }
        val categoryWords = if (flavorMarker >= 0) words.take(flavorMarker) else words
        val normalized = categoryWords.joinToString(" ")

        return when {
            hasPrefix(
                categoryWords, "bulka", "chleb", "pieczyw", "kajzer", "graham", "bagiet",
                "tortilla", "pita", "croissant", "rogal", "drozdzow", "paczek", "chalka", "obwarzan"
            ) || normalized.contains("bulka tarta") -> FoodCatalogGroup.BREAD

            normalized.contains("maslo orzechowe") -> FoodCatalogGroup.OTHER

            // Check the base product before fruit/vegetable flavour descriptors.
            hasPrefix(
                categoryWords, "mlek", "jogurt", "skyr", "kefir", "maslank", "serek", "twarog",
                "ser", "mozzarella", "gouda", "masl", "smietan"
            ) -> FoodCatalogGroup.DAIRY

            hasPrefix(
                categoryWords, "jablk", "banan", "gruszk", "pomarancz", "mandarynk", "winogron",
                "truskawk", "malin", "borow", "jagod", "wisni", "czere", "sliwk",
                "porzeczk", "jez", "zurawin", "papaj", "pomelo", "liczi", "marakuj",
                "brzoskw", "nektaryn", "kiwi", "mango", "ananas", "arbuz", "melon",
                "grejpfrut", "awokado", "cytryn", "granat", "fig", "daktyl", "rodzyn",
                "morel", "owoc"
            ) -> FoodCatalogGroup.FRUIT

            hasPrefix(
                categoryWords, "ryz", "makaron", "kasz", "bulgur", "komos", "quinoa",
                "platk", "owsian", "maka", "orkisz"
            ) -> FoodCatalogGroup.DRY_GOODS

            hasPrefix(
                categoryWords, "pomidor", "ogork", "papryk", "marchew", "brokul", "kalafior",
                "cukini", "cebul", "czosn", "salat", "szpinak", "pieczark", "kapust",
                "burak", "kukurydz", "grosz", "fasol", "ciecierzyc", "soczewic",
                "ziemniak", "warzyw"
            ) -> FoodCatalogGroup.VEGETABLE

            hasPrefix(
                categoryWords, "kurczak", "indyk", "wolowin", "wieprzowin", "schab", "losos",
                "tunczyk", "ryb", "wedlin", "szynk", "kielbas", "mieso"
            ) -> FoodCatalogGroup.MEAT_FISH

            else -> FoodCatalogGroup.OTHER
        }
    }

    fun matches(product: FoodProduct, group: FoodCatalogGroup): Boolean =
        group == FoodCatalogGroup.ALL || classify(product) == group
}
