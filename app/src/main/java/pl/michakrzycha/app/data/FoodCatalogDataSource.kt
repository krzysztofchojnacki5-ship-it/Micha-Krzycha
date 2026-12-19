package pl.michakrzycha.app.data

/**
 * Provenance and import contract for the Polish packaged-food catalogue.
 *
 * The application does not claim that generic starter foods are Lidl/Biedronka products.
 * Retailer identity and EAN must come from the source record, never from a guessed name.
 */
object FoodCatalogDataSource {
    const val SOURCE_NAME = "Open Food Facts przez Shelfpedię"
    const val DATA_PAGE_URL = "https://shelfpedia.com/pl-pl/dane/"
    const val PRODUCT_EXPORT_FILE = "pl-pl-products.csv.gz"
    const val PRODUCT_EXPORT_ROWS = 12_533
    const val SOURCE_SNAPSHOT_DATE = "2026-11-01"
    const val DATABASE_LICENSE = "ODbL 1.0"
    const val CONTENT_LICENSE = "DbCL 1.0"
    const val ATTRIBUTION =
        "Dane: współtwórcy Open Food Facts (ODbL), za pośrednictwem Shelfpedii."
    const val IMPORT_REQUIREMENTS =
        "Wymagaj poprawnego EAN, nazwy i kompletnych wartości odżywczych na 100 g; braków nie uzupełniaj szacunkami."
    const val MAX_UNCOMPRESSED_BYTES = 64L * 1024L * 1024L
    const val MIN_ACCEPTED_PRODUCTS = 10_000
}
