package pl.michakrzycha.app.data

import java.text.Normalizer
import java.util.Locale

/** Product-aware one-tap amounts for common foods; values are g or ml per product basis. */
object QuickAmountPresetCatalog {
    fun forProduct(product: FoodProduct): List<Double> {
        val name = normalize(product.name)
        return when {
            product.nutritionBasis == NutritionBasis.MILLILITERS -> when {
                hasAny(name, "kawa", "herbata", "espresso") -> listOf(30.0, 150.0, 200.0, 250.0)
                hasAny(name, "piwo", "lager", "radler") -> listOf(330.0, 500.0, 0.0, 0.0).filter { it > 0.0 }
                hasAny(name, "mleko", "maslanka", "kefir", "jogurt pitny") -> listOf(100.0, 200.0, 250.0, 500.0)
                hasAny(name, "woda", "napoj", "sok", "cola", "lemoniada") -> listOf(250.0, 330.0, 500.0, 1000.0)
                else -> listOf(50.0, 100.0, 150.0, 200.0)
            }
            hasAny(name, "maslo", "olej", "oliwa", "majonez", "ketchup", "musztarda") -> listOf(5.0, 10.0, 15.0, 30.0)
            hasAny(name, "wpc", "odzywka bialkowa", "bialko serwatkowe") -> listOf(20.0, 25.0, 30.0, 40.0)
            hasAny(name, "chleb", "bulka", "kajzerka", "pieczywo", "tost") -> listOf(30.0, 50.0, 70.0, 100.0)
            hasAny(name, "jajko", "jaja") -> listOf(50.0, 100.0, 150.0, 200.0)
            hasAny(name, "ryz", "makaron", "kasza", "platki owsiane") -> listOf(50.0, 75.0, 100.0, 150.0)
            hasAny(name, "ser zolty", "ser gouda", "mozzarella", "ser") -> listOf(20.0, 30.0, 50.0, 100.0)
            hasAny(name, "piers z kurczaka", "filet z kurczaka", "schab", "wolowina", "mieso", "losos", "tunczyk") -> listOf(100.0, 150.0, 200.0, 250.0)
            hasAny(name, "jogurt", "serek wiejski", "twarog", "skyr", "kefir") -> listOf(100.0, 150.0, 200.0, 250.0)
            hasAny(name, "banan", "jablko", "pomarancza", "gruszka") -> listOf(80.0, 120.0, 150.0, 200.0)
            else -> listOf(50.0, 100.0, 150.0, 200.0)
        }
    }

    private fun hasAny(name: String, vararg terms: String): Boolean = terms.any { term ->
        val normalized = normalize(term)
        name == normalized || name.startsWith("$normalized ") || name.contains(" $normalized ")
    }

    private fun normalize(value: String): String = Normalizer.normalize(
        value.lowercase(Locale.ROOT).replace('ł', 'l'), Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ").trim().replace(Regex("\\s+"), " ")
}
