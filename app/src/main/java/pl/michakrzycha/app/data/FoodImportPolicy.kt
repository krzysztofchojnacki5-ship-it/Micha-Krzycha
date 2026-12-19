package pl.michakrzycha.app.data

/**
 * Deterministic guardrails for external catalogue imports.
 * This policy rejects unusable rows before they can alter the local catalogue.
 */
internal object FoodImportPolicy {
    fun isImportable(product: FoodProduct): Boolean {
        val name = product.name.trim()
        return name.isNotEmpty() &&
            name.length <= 180 &&
            product.hasPlausibleMacroTotal &&
            product.caloriesPer100.isFinite() &&
            product.proteinPer100.isFinite() &&
            product.fatPer100.isFinite() &&
            product.carbohydratesPer100.isFinite()
    }

    fun batchKey(product: FoodProduct): String {
        val barcode = product.barcode?.trim()?.takeIf { it.isNotEmpty() }
        return barcode?.let { "ean:$it" }
            ?: "name:" + product.name.trim().lowercase(java.util.Locale.ROOT)
    }
}
