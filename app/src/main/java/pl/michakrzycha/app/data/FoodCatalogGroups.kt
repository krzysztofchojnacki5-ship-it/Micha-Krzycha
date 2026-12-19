package pl.michakrzycha.app.data

/** Practical browse groups inferred from product names; this never changes nutrition data. */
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
    fun classify(product: FoodProduct): FoodCatalogGroup {
        val name = FoodProductSearchRanking.normalize(product.name)
        return when {
            listOf("bulka", "chleb", "kajzerka", "graham", "bagietka", "tortilla", "pita", "croissant", "rog al", "drozdzowka", "p aczek", "bulka tarta")
                .any { name.contains(it.replace(" ", "")) } -> FoodCatalogGroup.BREAD
            listOf("jablko", "banan", "gruszka", "pomarancza", "mandarynka", "winogrona", "truskawk", "malin", "borow", "jagod", "wisni", "czere", "sliwk", "brzoskw", "nektaryn", "kiwi", "mango", "ananas", "arbuz", "melon", "grejpfrut", "awokado", "cytryn", "granat", "figi", "daktyle", "rodzyn", "morele")
                .any(name::contains) -> FoodCatalogGroup.FRUIT
            listOf("pomidor", "ogorek", "papryk", "marchew", "brokul", "kalafior", "cukinia", "cebula", "czosnek", "salata", "szpinak", "pieczark", "kapusta", "burak", "kukurydza", "groszek", "fasola", "ciecierzyca", "soczewica", "ziemniak")
                .any(name::contains) -> FoodCatalogGroup.VEGETABLE
            listOf("mleko", "jogurt", "skyr", "kefir", "maslanka", "serek", "twarog", "ser ", "mozzarella", "gouda", "maslo", "smietana", "odzywka bialkowa")
                .any(name::contains) -> FoodCatalogGroup.DAIRY
            listOf("kurczak", "indyk", "wolowina", "wieprzowina", "schab", "losos", "tunczyk", "ryba", "wedlin", "szynk", "kielbas")
                .any(name::contains) -> FoodCatalogGroup.MEAT_FISH
            listOf("ryz", "makaron", "kasza", "bulgur", "komosa", "quinoa", "platki", "owsiane")
                .any(name::contains) -> FoodCatalogGroup.DRY_GOODS
            else -> FoodCatalogGroup.OTHER
        }
    }

    fun matches(product: FoodProduct, group: FoodCatalogGroup): Boolean =
        group == FoodCatalogGroup.ALL || classify(product) == group
}
