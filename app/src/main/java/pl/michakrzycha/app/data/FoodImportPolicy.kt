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
            name.none { it.isISOControl() } &&
            product.hasPlausibleMacroTotal &&
            barcodeIsValid(product.barcode) &&
            product.caloriesPer100.isFinite() &&
            product.proteinPer100.isFinite() &&
            product.fatPer100.isFinite() &&
            product.carbohydratesPer100.isFinite()
    }

    private fun barcodeIsValid(raw: String?): Boolean {
        val barcode = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return true
        if (barcode.any { it !in '0'..'9' }) return false
        return barcode.length !in setOf(8, 12, 13, 14) ||
            FoodBarcodeValidator.normalize(barcode) != null
    }

    /** Name identity includes retailer metadata so same-named store variants remain distinct. */
    fun nameIdentityKey(name: String, brand: String?, stores: String?): String? {
        val normalizedName = FoodProductSearchRanking.normalize(name)
        if (normalizedName.isBlank()) return null
        val normalizedBrand = FoodProductSearchRanking.normalize(brand.orEmpty())
        val normalizedStores = FoodProductSearchRanking.normalize(stores.orEmpty())
        return if (normalizedBrand.isBlank() && normalizedStores.isBlank()) {
            "name:$normalizedName"
        } else {
            "name:$normalizedName|brand:$normalizedBrand|stores:$normalizedStores"
        }
    }

    fun batchKey(product: FoodProduct): String {
        val barcode = product.barcode?.trim()?.takeIf { it.isNotEmpty() }
        return barcode?.let { "ean:$it" }
            ?: nameIdentityKey(product.name, product.brand, product.stores).orEmpty()
    }
}
