package pl.michakrzycha.app.data

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream

/**
 * Bounded importer for Shelfpedia's UTF-8 gzip CSV export.
 *
 * The caller owns the source stream. Parsing is deliberately separate from persistence so
 * the downloaded/bundled file can be validated before any database transaction is started.
 */
object FoodCatalogGzipImporter {
    /**
     * Decompresses and validates the export using the shared strict CSV/EAN/nutrition policy.
     * [minimumProductCount] is configurable for small fixtures; production imports should use
     * the default threshold to reject truncated downloads and unrelated CSV files.
     */
    fun parse(
        compressedInput: InputStream,
        minimumProductCount: Int = FoodCatalogDataSource.MIN_ACCEPTED_PRODUCTS
    ): FoodCsvParseResult {
        require(minimumProductCount >= 0) { "Minimalna liczba produktów nie może być ujemna." }
        val csv = GZIPInputStream(compressedInput).use { gzip ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val count = gzip.read(buffer)
                if (count < 0) break
                total += count
                require(total <= FoodCatalogDataSource.MAX_UNCOMPRESSED_BYTES) {
                    "Rozpakowany katalog przekracza limit 64 MiB."
                }
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name())
        }

        val parsed = FoodCsvImporter.parse(csv)
        if (parsed.products.size >= minimumProductCount) return parsed
        return parsed.copy(
            errors = (parsed.errors + "Katalog zawiera tylko ${parsed.products.size} poprawnych produktów; wymagane minimum: $minimumProductCount.").take(10)
        )
    }

    /**
     * Imports only after the minimum catalogue size has been met. Existing local products,
     * favourites and user-edited nutrition values are never overwritten.
     */
    fun import(
        compressedInput: InputStream,
        database: FoodDatabaseHelper
    ): FoodCatalogGzipImportResult {
        val parsed = parse(compressedInput)
        if (parsed.products.size < FoodCatalogDataSource.MIN_ACCEPTED_PRODUCTS) {
            return FoodCatalogGzipImportResult(
                parsedProducts = parsed.products.size,
                rejectedRows = parsed.rejectedRows,
                inserted = 0,
                duplicates = 0,
                errors = parsed.errors
            )
        }
        val persisted = database.importProducts(parsed.products, updateExisting = false)
        return FoodCatalogGzipImportResult(
            parsedProducts = parsed.products.size,
            rejectedRows = parsed.rejectedRows,
            inserted = persisted.inserted,
            duplicates = persisted.duplicates,
            errors = parsed.errors
        )
    }
}

data class FoodCatalogGzipImportResult(
    val parsedProducts: Int,
    val rejectedRows: Int,
    val inserted: Int,
    val duplicates: Int,
    val errors: List<String>
)
