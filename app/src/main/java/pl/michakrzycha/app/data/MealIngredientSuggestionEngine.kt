package pl.michakrzycha.app.data

import java.text.Normalizer
import java.util.Locale

/**
 * Ingredient hints for common Polish dishes. Amounts are editable starting points,
 * not nutrition facts; every suggestion must be matched to a real catalogue product.
 */
data class MealIngredientSuggestion(
    val ingredientName: String,
    val amountGrams: Double,
    val role: String
) {
    init {
        require(ingredientName.isNotBlank() && ingredientName.length <= 100)
        require(amountGrams.isFinite() && amountGrams in 0.1..5000.0)
        require(role.isNotBlank() && role.length <= 80)
    }
}

data class MealSuggestionTemplate(
    val id: String,
    val title: String,
    val aliases: Set<String>,
    val ingredients: List<MealIngredientSuggestion>
)

object MealIngredientSuggestionEngine {
    private fun item(name: String, grams: Double, role: String) =
        MealIngredientSuggestion(name, grams, role)

    /** Quantities are per one typical serving and intentionally remain editable. */
    val templates: List<MealSuggestionTemplate> = listOf(
        MealSuggestionTemplate(
            id = "sandwich",
            title = "Kanapka",
            aliases = setOf("kanapka", "kanapki", "kanapke", "sandwich"),
            ingredients = listOf(
                item("Chleb", 70.0, "pieczywo"),
                item("Masło", 5.0, "smarowanie"),
                item("Szynka", 20.0, "dodatek"),
                item("Ser żółty", 20.0, "dodatek"),
                item("Pomidor", 30.0, "warzywo")
            )
        ),
        MealSuggestionTemplate(
            id = "cheese_toast",
            title = "Tosty z serem",
            aliases = setOf("tosty", "tost", "tost z serem", "tosty z serem", "tosty z serem zoltym", "tosty serowe", "kanapka z tostera", "tosty z tostera", "serowe tosty"),
            ingredients = listOf(
                item("Chleb tostowy pszenny", 56.0, "2 kromki po około 28 g — pieczywo"),
                item("Ser żółty typu Gouda", 40.0, "2 plastry po około 20 g — środek tostów")
            )
        ),
        MealSuggestionTemplate(
            id = "roll_with_cheese_ham_and_vegetables",
            title = "Bułka z serem, szynką i warzywami",
            aliases = setOf("bulka z serem i szynka", "bulka z szynka serem pomidorem", "bulka z dodatkami"),
            ingredients = listOf(
                item("Bułka pszenna zwykła", 60.0, "pieczywo"),
                item("Masło 82%", 10.0, "smarowanie"),
                item("Szynka wieprzowa gotowana", 40.0, "2 plasterki"),
                item("Ser żółty typu Gouda", 40.0, "2 plasterki"),
                item("Pomidor", 30.0, "2 plasterki"),
                item("Papryka czerwona", 20.0, "2 plasterki"),
                item("Ogórek", 30.0, "2 plasterki")
            )
        ),
        MealSuggestionTemplate(
            id = "breaded_chicken_butter",
            title = "Filet z kurczaka w panierce na maśle",
            aliases = setOf("kurczak w panierce", "piers panierowana", "kotlet drobiowy", "filet panierowany", "filet w panierce", "filet z kurczaka w panierce", "piers z kurczaka panierowana"),
            ingredients = listOf(
                item("Pierś z kurczaka smażona bez panierki (bez tłuszczu)", 150.0, "mięso — masa po obróbce"),
                item("Jajko", 30.0, "panierka"),
                item("Bułka tarta", 25.0, "panierka"),
                item("Mąka pszenna", 10.0, "panierka"),
                item("Masło", 30.0, "smażenie")
            )
        ),
        MealSuggestionTemplate(
            id = "chicken_butter_spices",
            title = "Filet z kurczaka bez panierki na maśle",
            aliases = setOf("filet z kurczaka", "piers z kurczaka", "kurczak bez panierki", "filet w przyprawach", "piers w przyprawach", "kurczak na masle"),
            ingredients = listOf(
                item("Pierś z kurczaka smażona bez panierki (bez tłuszczu)", 150.0, "mięso — masa po obróbce"),
                item("Masło", 30.0, "smażenie"),
                item("Papryka słodka", 1.0, "przyprawa"),
                item("Czosnek", 2.0, "przyprawa"),
                item("Sól", 0.5, "przyprawa"),
                item("Pieprz", 0.2, "przyprawa")
            )
        ),
        MealSuggestionTemplate(
            id = "potatoes_with_meat",
            title = "Ziemniaki z mięsem",
            aliases = setOf("ziemniaki z miesem", "obiad ziemniaki mieso"),
            ingredients = listOf(
                item("Ziemniaki", 250.0, "dodatek skrobiowy"),
                item("Mięso", 150.0, "główne źródło białka"),
                item("Olej", 5.0, "przygotowanie"),
                item("Surówka", 100.0, "warzywa")
            )
        ),
        MealSuggestionTemplate(
            id = "potatoes_with_chicken",
            title = "Ziemniaki z kurczakiem",
            aliases = setOf("kurczak z ziemniakami", "ziemniaki i kurczak"),
            ingredients = listOf(
                item("Ziemniaki", 250.0, "dodatek skrobiowy"),
                item("Pierś z kurczaka smażona bez panierki (bez tłuszczu)", 135.0, "mięso — masa po obróbce"),
                item("Olej rzepakowy", 5.0, "smażenie"),
                item("Surówka", 100.0, "warzywa")
            )
        ),
        MealSuggestionTemplate(
            id = "potatoes_with_pork",
            title = "Ziemniaki ze schabem",
            aliases = setOf("schab z ziemniakami", "ziemniaki i schab"),
            ingredients = listOf(
                item("Ziemniaki", 250.0, "dodatek skrobiowy"),
                item("Schab wieprzowy surowy", 160.0, "mięso — masa surowa"),
                item("Olej rzepakowy", 5.0, "smażenie"),
                item("Surówka", 100.0, "warzywa")
            )
        ),
        MealSuggestionTemplate(
            id = "rice_with_chicken",
            title = "Ryż z kurczakiem",
            aliases = setOf("kurczak z ryzem", "ryz i kurczak"),
            ingredients = listOf(
                item("Ryż", 75.0, "waga przed gotowaniem"),
                item("Pierś z kurczaka smażona bez panierki (bez tłuszczu)", 135.0, "mięso — masa po obróbce"),
                item("Brokuł", 100.0, "warzywo"),
                item("Olej rzepakowy", 5.0, "smażenie")
            )
        ),
        MealSuggestionTemplate(
            id = "pasta_with_chicken",
            title = "Makaron z kurczakiem",
            aliases = setOf("kurczak z makaronem", "makaron i kurczak"),
            ingredients = listOf(
                item("Makaron", 80.0, "waga przed gotowaniem"),
                item("Pierś z kurczaka smażona bez panierki (bez tłuszczu)", 135.0, "mięso — masa po obróbce"),
                item("Pomidor", 100.0, "warzywo"),
                item("Oliwa z oliwek", 5.0, "smażenie")
            )
        ),
        MealSuggestionTemplate(
            id = "oatmeal_banana_skyr",
            title = "Owsianka z bananem i skyrem",
            aliases = setOf("owsianka banan skyr", "platki owsiane z bananem", "owsianka z bananem", "platki z bananem i skyrem"),
            ingredients = listOf(
                item("Płatki owsiane", 50.0, "waga przed przygotowaniem"),
                item("Mleko 2%", 150.0, "płyn — mililitry"),
                item("Banan", 60.0, "owoc — część jadalna"),
                item("Skyr naturalny", 100.0, "źródło białka")
            )
        ),
        MealSuggestionTemplate(
            id = "quark_banana_bowl",
            title = "Twaróg z bananem",
            aliases = setOf("twarog z bananem", "twarog na slodko", "miska twarogu z bananem"),
            ingredients = listOf(
                item("Twaróg półtłusty", 150.0, "główne źródło białka"),
                item("Banan", 80.0, "owoc — część jadalna"),
                item("Jogurt naturalny 2%", 50.0, "dodatek — konsystencja")
            )
        ),
        MealSuggestionTemplate(
            id = "scrambled_eggs_butter",
            title = "Jajecznica na maśle",
            aliases = setOf("jajecznica", "jajecznica z cebula", "jajka na jajecznice", "jajecznica z 4 jaj", "jajecznica z czterech jaj"),
            ingredients = listOf(
                item("Jajko całe (surowe)", 220.0, "4 jajka — masa przed obróbką"),
                item("Masło 82%", 10.0, "smażenie"),
                item("Chleb pszenny", 35.0, "sucha kromka")
            )
        ),
        MealSuggestionTemplate(
            id = "tuna_salad",
            title = "Sałatka z tuńczykiem",
            aliases = setOf("salatka tunczyk", "salatka z tunczykiem", "tunczyk z warzywami"),
            ingredients = listOf(
                item("Tuńczyk w sosie własnym", 100.0, "po odsączeniu"),
                item("Sałata", 40.0, "warzywo"),
                item("Pomidor", 80.0, "warzywo"),
                item("Ogórek", 80.0, "warzywo"),
                item("Oliwa z oliwek", 5.0, "dressing")
            )
        ),
        MealSuggestionTemplate(
            id = "cottage_cheese_sandwich",
            title = "Kanapka z serkiem wiejskim",
            aliases = setOf("kanapka z serkiem wiejskim", "chleb z serkiem wiejskim", "serek wiejski na kanapce"),
            ingredients = listOf(
                item("Chleb", 70.0, "pieczywo"),
                item("Serek wiejski", 100.0, "źródło białka"),
                item("Pomidor", 30.0, "warzywo"),
                item("Ogórek", 30.0, "warzywo")
            )
        ),
        MealSuggestionTemplate(
            id = "fried_egg_butter",
            title = "Jajko sadzone na maśle",
            aliases = setOf("jajko sadzone", "jajka sadzone", "sadzone na masle", "jajko na masle"),
            ingredients = listOf(
                item("Jajko całe (surowe)", 110.0, "2 jajka — masa przed obróbką"),
                item("Masło 82%", 10.0, "smażenie")
            )
        ),
        MealSuggestionTemplate(
            id = "mizeria",
            title = "Mizeria",
            aliases = setOf("mizeria", "ogorki ze smietana"),
            ingredients = listOf(
                item("Ogórek", 150.0, "warzywo"),
                item("Śmietana", 30.0, "sos"),
                item("Koperek", 2.0, "przyprawa"),
                item("Sól", 0.5, "przyprawa")
            )
        )
    )

    /**
     * Only dishes explicitly requested for the quick meal builder are shown.
     * Other legacy templates remain available to exact-name resolution, but are
     * not promoted as unsolicited suggestions in the main Products screen.
     */
    val quickAccessTemplates: List<MealSuggestionTemplate>
        get() {
            val allowedIds = setOf(
                "sandwich",
                "cheese_toast",
                "breaded_chicken_butter",
                "chicken_butter_spices",
                "potatoes_with_chicken",
                "potatoes_with_pork",
                "rice_with_chicken",
                "pasta_with_chicken",
                "scrambled_eggs_butter",
                "roll_with_cheese_ham_and_vegetables",
                "cottage_cheese_sandwich",
                "fried_egg_butter",
                "tuna_salad"
            )
            return templates.filter { it.id in allowedIds }
        }

    fun suggestForDish(query: String): MealSuggestionTemplate? {
        val normalized = normalize(query)
        if (normalized.isBlank()) return null
        // Prefer a complete, specific dish name before a broader template alias.
        // Otherwise "kanapka z serkiem wiejskim" is swallowed by generic "kanapka".
        val exactMatch = templates.firstOrNull { template ->
            normalize(template.title) == normalized ||
                template.aliases.any { normalize(it) == normalized }
        }
        if (exactMatch != null) return exactMatch

        return templates.firstOrNull { template ->
            template.aliases.any { alias ->
                val normalizedAlias = normalize(alias)
                normalized.startsWith("$normalizedAlias ") ||
                    normalized.contains(" $normalizedAlias ")
            }
        }
    }

    /** Returns fresh editable values so callers cannot mutate the shared template list. */
    fun editableIngredients(query: String): List<MealIngredientSuggestion> =
        suggestForDish(query)?.ingredients?.map { it.copy() }.orEmpty()

    /** Scales one-serving quantities while keeping every ingredient independently editable. */
    fun scaledIngredients(query: String, servings: Int): List<MealIngredientSuggestion> {
        val safeServings = servings.coerceIn(1, 20)
        return editableIngredients(query).map { ingredient ->
            ingredient.copy(amountGrams = ingredient.amountGrams * safeServings)
        }
    }

    /** Avoid applying a suggested gram amount to an unrelated catalogue result. */
    fun matchesIngredientProduct(ingredientName: String, productName: String): Boolean {
        val normalizedProduct = normalize(productName)
        if (normalizedProduct.isBlank()) return false
        val productTokens = normalizedProduct.split(' ').toSet()
        val ingredient = normalize(ingredientName)
        // Avoid dangerous near-matches: plain butter must not resolve to peanut butter,
        // and chicken breast must not resolve to a stock cube or a ready-made sauce.
        if (ingredient.startsWith("maslo") && "orzechowe" in productTokens) return false
        if (ingredient.contains("kurczaka") && productTokens.any { it in setOf("kostka", "bulion", "sos") }) return false
        val cookedTerms = setOf(
            "gotowane", "gotowany", "smazone", "smazona", "smazony",
            "pieczone", "pieczona", "pieczony", "grillowane", "grillowana", "grillowany",
            "duszone", "duszony", "wedzone", "wedzony", "wedzona", "marynowany"
        )
        if (ingredient.startsWith("jajko cale surowe") &&
            (productTokens.any { it in cookedTerms || it in setOf("sadzone", "jajecznica", "omlet", "proszek", "proszku") })
        ) return false
        if (ingredient.startsWith("schab wieprzowy surowy") && productTokens.any { it in cookedTerms }) return false
        if (ingredient.contains("bez panierki") && productTokens.any { it in setOf("panierka", "panierowany", "panierowana", "bulka", "tarta") }) return false
        if (ingredient.contains("bez tluszczu") && productTokens.any { it in setOf("maslo", "olej", "oleju", "oliwa", "oliwie") }) return false
        if (ingredient.startsWith("tunczyk w sosie wlasnym") &&
            productTokens.any { it in setOf("olej", "oleju", "olejowy", "olejowym", "slonecznikowym", "roslinnym") }
        ) return false
        val flavouredTerms = setOf("smakowy", "owocowy", "waniliowy", "czekoladowy", "truskawkowy", "jagodowy")
        if ((ingredient.startsWith("serek wiejski") || ingredient.startsWith("jogurt naturalny") || ingredient.startsWith("maslanka")) &&
            productTokens.any { it in flavouredTerms }
        ) return false
        if (ingredient == "bialko wpc 80" && productTokens.any {
                it in setOf("smak", "smakowy", "wanilia", "waniliowy", "truskawkowy", "czekoladowy", "slodzony")
            }) return false
        return searchTermsForIngredient(ingredientName).any { term ->
            val normalizedTerm = normalize(term)
            if (normalizedTerm.isBlank()) return@any false
            val termTokens = normalizedTerm.split(' ')
            normalizedProduct == normalizedTerm ||
                normalizedProduct.startsWith("$normalizedTerm ") ||
                normalizedProduct.endsWith(" $normalizedTerm") ||
                normalizedProduct.contains(" $normalizedTerm ") ||
                (termTokens.size > 1 && termTokens.all { it in productTokens })
        }
    }

    /** Search alternatives for common catalogue naming differences; no fuzzy guessing. */
    fun searchTermsForIngredient(name: String): List<String> {
        val normalized = normalize(name)
        val alternatives = when {
            normalized.startsWith("jajko cale surowe") -> listOf("jajko", "jaja")
            normalized.startsWith("maslo") -> listOf("maslo")
            normalized.startsWith("chleb tostowy") -> listOf("chleb tostowy", "chleb pszenny", "chleb")
            normalized.startsWith("chleb pszenny") -> listOf("chleb pszenny", "chleb")
            normalized.startsWith("bulka pszenna") -> listOf("bulka pszenna", "bulka")
            normalized.startsWith("ser zolty typu") -> listOf("ser zolty", "ser gouda", "gouda", "ser edamski")
            normalized.startsWith("szynka wieprzowa gotowana") -> listOf("szynka wieprzowa gotowana", "szynka gotowana", "szynka")
            normalized.startsWith("tunczyk w sosie wlasnym") -> listOf("tunczyk w sosie wlasnym", "tunczyk w wodzie")
            normalized.startsWith("piers z kurczaka smazona bez panierki") -> listOf("piers z kurczaka smazona bez panierki", "filet z kurczaka smazony bez panierki")
            normalized.startsWith("schab wieprzowy surowy") -> listOf("schab wieprzowy surowy", "schab wieprzowy")
            normalized == "jajko" -> listOf("jajko", "jaja")
            normalized == "ser zolty" -> listOf("ser zolty", "ser gouda", "ser edamski")
            normalized == "piers z kurczaka" -> listOf("piers z kurczaka", "filet z kurczaka")
            normalized == "bulka tarta" -> listOf("bulka tarta", "tarta bulka")
            normalized == "maka pszenna" -> listOf("maka pszenna", "maka tortowa")
            normalized == "papryka slodka" -> listOf("papryka slodka", "papryka mielona")
            normalized == "pieprz" -> listOf("pieprz", "pieprz czarny")
            normalized == "koperek" -> listOf("koperek", "koper")
            normalized == "surowka" -> listOf("surowka", "surowka warzywna")
            normalized == "olej rzepakowy" -> listOf("olej rzepakowy")
            normalized == "maslo" -> listOf("maslo")
            normalized == "serek wiejski" -> listOf("serek wiejski", "twarozek ziarnisty", "serek ziarnisty")
            normalized == "jogurt naturalny" -> listOf("jogurt naturalny", "jogurt typu greckiego naturalny")
            normalized == "maslanka" -> listOf("maslanka", "maslanka naturalna")
            normalized == "bialko wpc 80" -> listOf("bialko wpc 80", "wpc 80", "koncentrat bialek serwatkowych")
            normalized == "ziemniaki" -> listOf("ziemniaki", "kartofle")
            normalized == "ogorek" -> listOf("ogorek", "ogorki")
            else -> listOf(normalized)
        }
        return alternatives.distinct()
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('ł', 'l')
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
}
