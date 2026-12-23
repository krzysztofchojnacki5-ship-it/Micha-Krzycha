package pl.michakrzycha.app.data

/** Small, product-aware quantity adjustments for the meal-entry form. */
object MealQuantityAdjustmentPolicy {
    fun steps(product: FoodProduct): List<Double> = when {
        product.nutritionBasis == NutritionBasis.MILLILITERS -> listOf(10.0, 25.0, 50.0)
        isFatOrCondiment(product.name) -> listOf(1.0, 5.0, 10.0)
        isSmallPortion(product.name) -> listOf(1.0, 5.0, 10.0)
        else -> listOf(5.0, 10.0, 25.0)
    }

    fun adjust(current: String, delta: Double, maximum: Double = 100000.0): String? {
        if (!delta.isFinite() || !maximum.isFinite() || maximum <= 0.0) return null
        val parsed = current.trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed <= 0.0 || parsed > maximum) return null
        val next = parsed + delta
        if (!next.isFinite() || next <= 0.0 || next > maximum) return null
        return if (next % 1.0 == 0.0) next.toLong().toString()
        else next.toBigDecimal().stripTrailingZeros().toPlainString()
    }

    private fun isFatOrCondiment(name: String): Boolean {
        val value = normalize(name)
        return listOf("maslo", "olej", "oliwa", "majonez", "ketchup", "musztarda")
            .any { value.contains(it) }
    }

    private fun isSmallPortion(name: String): Boolean {
        val value = normalize(name)
        return listOf("sol", "cukier", "przypraw", "czosnek", "maslo orzechowe")
            .any { value.contains(it) }
    }

    private fun normalize(value: String): String = java.text.Normalizer.normalize(
        value.lowercase(java.util.Locale.ROOT).replace('ł', 'l'),
        java.text.Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
}
