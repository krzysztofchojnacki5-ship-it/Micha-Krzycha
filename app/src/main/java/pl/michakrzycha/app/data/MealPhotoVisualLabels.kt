package pl.michakrzycha.app.data

import java.util.Locale

/** A broad visual label from the bundled on-device model; it is not an ingredient diagnosis. */
data class MealPhotoVisualLabel(
    val rawLabel: String,
    val confidence: Double
) {
    val displayName: String
        get() = POLISH_LABELS[rawLabel.trim().lowercase(Locale.ROOT)] ?: rawLabel.trim()

    /** Broad labels such as "Food" are not useful catalogue search terms. */
    val isUsefulSearchHint: Boolean
        get() = displayName.lowercase(Locale.ROOT) !in setOf("jedzenie", "potrawa", "składnik", "kuchnia", "przepis", "produkt spożywczy", "cuisine", "recipe", "food product", "meal", "plate", "bowl", "tableware")

    val confidenceDescription: String
        get() = when {
            confidence >= 0.75 -> "wysoka"
            confidence >= 0.55 -> "średnia"
            else -> "niska"
        }

    fun isValid(): Boolean =
        rawLabel.isNotBlank() && rawLabel.length <= 120 &&
            confidence.isFinite() && confidence in 0.0..1.0

    companion object {
        private val POLISH_LABELS = mapOf(
            "food" to "Jedzenie",
            "dish" to "Potrawa",
            "ingredient" to "Składnik",
            "vegetable" to "Warzywa",
            "fruit" to "Owoce",
            "meat" to "Mięso",
            "bread" to "Pieczywo",
            "dessert" to "Deser",
            "salad" to "Sałatka",
            "pizza" to "Pizza",
            "pasta" to "Makaron",
            "soup" to "Zupa",
            "beverage" to "Napój",
            "dairy" to "Nabiał",
            "egg" to "Jajko",
            "rice" to "Ryż",
            "seafood" to "Owoce morza",
            "fish" to "Ryby",
            "legume" to "Rośliny strączkowe",
            "grain" to "Zboża",
            "nut" to "Orzechy",
            "potato" to "Ziemniaki",
            "chicken" to "Kurczak",
            "beef" to "Wołowina",
            "pork" to "Wieprzowina",
            "cheese" to "Ser",
            "milk" to "Mleko",
            "yogurt" to "Jogurt",
            "sandwich" to "Kanapka",
            "snack" to "Przekąska",
            "poultry" to "Drób",
            "lentil" to "Soczewica",
            "bean" to "Fasola",
            "oat" to "Owies",
            "oatmeal" to "Owsianka",
            "tomato" to "Pomidor",
            "carrot" to "Marchew",
            "broccoli" to "Brokuł",
            "cucumber" to "Ogórek",
            "apple" to "Jabłko",
            "banana" to "Banan",
            "strawberry" to "Truskawka",
            "avocado" to "Awokado",
            "olive oil" to "Oliwa",
            "mushroom" to "Grzyby",
            "shrimp" to "Krewetki",
            "salmon" to "Łosoś",
            "tuna" to "Tuńczyk",
            "tofu" to "Tofu",
            "french fries" to "Frytki",
            "hamburger" to "Hamburger",
            "hot dog" to "Hot dog",
            "sausage" to "Kiełbasa",
            "bacon" to "Boczek",
            "pancake" to "Naleśnik",
            "pancakes" to "Naleśniki",
            "dumpling" to "Pierogi",
            "pierogi" to "Pierogi",
            "cabbage" to "Kapusta",
            "onion" to "Cebula",
            "bell pepper" to "Papryka",
            "pepper" to "Papryka",
            "corn" to "Kukurydza",
            "cereal" to "Płatki",
            "porridge" to "Owsianka",
            "potato chips" to "Chipsy",
            "cookie" to "Ciastko",
            "cake" to "Ciasto",
            "chocolate" to "Czekolada",
            "orange" to "Pomarańcza",
            "grape" to "Winogrona",
            "pear" to "Gruszka",
            "blueberry" to "Borówki",
            "watermelon" to "Arbuz",
            "mango" to "Mango",
            "lemon" to "Cytryna",
            "bread roll" to "Bułka",
            "roll" to "Bułka",
            "bagel" to "Bajgiel",
            "croissant" to "Rogal",
            "noodle" to "Makaron",
            "noodles" to "Makaron",
            "sauce" to "Sos"
        )
    }
}

/** Deterministic confidence filtering shared by the UI and regression tests. */
object MealPhotoVisualLabelFilter {
    fun select(
        labels: Iterable<MealPhotoVisualLabel>,
        minimumConfidence: Double = 0.35,
        limit: Int = 8
    ): List<MealPhotoVisualLabel> {
        if (!minimumConfidence.isFinite() || minimumConfidence !in 0.0..1.0 ||
            limit !in 1..20
        ) return emptyList()
        return labels.asSequence()
            .filter { it.isValid() && it.confidence >= minimumConfidence }
            .sortedByDescending { it.confidence }
            .distinctBy { it.rawLabel.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT) }
            .take(limit)
            .toList()
    }
}
