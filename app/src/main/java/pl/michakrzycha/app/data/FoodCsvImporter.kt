package pl.michakrzycha.app.data

import java.util.UUID
import java.util.Locale

data class ProductBulkImportResult(val inserted: Int, val duplicates: Int, val updated: Int = 0)

data class FoodCsvParseResult(
    val products: List<FoodProduct>,
    val rejectedRows: Int,
    val errors: List<String>
)

/**
 * Imports a portable UTF-8 CSV catalogue.
 * Required columns: name, calories, protein, fat, carbohydrates.
 * Optional column: unit_weight_grams. Header aliases are accepted in Polish and English.
 */
object FoodCsvImporter {
    private val aliases = mapOf(
        "name" to setOf("name", "product", "product_name", "product_name_pl", "nazwa", "produkt"),
        "calories" to setOf("calories", "kcal", "calories_kcal_100", "kalorie", "kcal_100g", "kcal_100ml", "kcal/100g", "kcal/100ml", "energy-kcal_100g", "energy-kcal_100ml"),
        "protein" to setOf("protein", "protein_g_100", "bialko", "białko", "proteiny", "protein/100g", "protein/100ml", "proteins_100g", "proteins_100ml"),
        "fat" to setOf("fat", "fat_g_100", "tłuszcze", "tluszcze", "tłuszcz", "tluszcz", "fat/100g", "fat/100ml", "fat_100g", "fat_100ml"),
        "carbs" to setOf("carbohydrates", "carbs", "carbs_g_100", "weglowodany", "węglowodany", "wegle", "carbs/100g", "carbs/100ml", "carbohydrates_100g", "carbohydrates_100ml"),
        "unit_weight" to setOf("unit_weight_grams", "unit_weight_g", "grams_per_piece", "masa_sztuki_g", "masa_1_sztuki_g"),
        "barcode" to setOf("barcode", "barcode_ean", "ean", "ean8", "ean13", "ean_8", "ean_13", "gtin", "gtin8", "gtin12", "gtin13", "gtin14", "gtin_8", "gtin_12", "gtin_13", "gtin_14", "code", "kod_kreskowy"),
        "brand" to setOf("brand", "brands", "marka", "producent_marki"),
        "stores" to setOf("stores", "store", "retailers", "sklepy", "sklep"),
        "basis" to setOf("nutrition_basis", "basis", "unit", "jednostka", "baza"),
        "density" to setOf("density_grams_per_ml", "density", "gestosc_g_ml", "g_na_ml"),
        "fiber" to setOf("fiber_g", "fiber", "fiber_100g", "fiber_100ml", "blonnik_g", "błonnik_g"),
        "sugars" to setOf("sugars_g", "sugars", "sugars_100g", "sugars_100ml", "cukry_g"),
        "saturated_fat" to setOf("saturated_fat_g", "saturated_fat", "saturated-fat_100g", "saturated-fat_100ml", "kwasy_nasycone_g"),
        "sodium" to setOf("sodium_mg", "sodium", "sod_mg"),
        "potassium" to setOf("potassium_mg", "potassium", "potassium_100g", "potassium_100ml", "potas_mg"),
        "calcium" to setOf("calcium_mg", "calcium", "calcium_100g", "calcium_100ml", "wapn_mg", "wapń_mg"),
        "iron" to setOf("iron_mg", "iron", "iron_100g", "iron_100ml", "zelazo_mg", "żelazo_mg"),
        "magnesium" to setOf("magnesium_mg", "magnesium", "magnesium_100g", "magnesium_100ml", "magnez_mg"),
        "vitamin_c" to setOf("vitamin_c_mg", "vitamin_c", "vitamin-c_100g", "vitamin-c_100ml", "witamina_c_mg"),
        "vitamin_d" to setOf("vitamin_d_ug", "vitamin_d", "vitamin-d_100g", "vitamin-d_100ml", "witamina_d_ug"),
        "vitamin_b12" to setOf("vitamin_b12_ug", "vitamin_b12", "vitamin-b12_100g", "vitamin-b12_100ml", "witamina_b12_ug")
    )

    fun parse(csv: String): FoodCsvParseResult {
        val normalized = csv.removePrefix("\uFEFF").trim()
        if (normalized.isBlank()) return FoodCsvParseResult(emptyList(), 0, listOf("Plik jest pusty."))
        if (normalized.length > MAX_CSV_CHARS) {
            return FoodCsvParseResult(emptyList(), 0, listOf("Plik CSV jest za duży. Maksymalny rozmiar tekstu to 64 MB."))
        }
        val delimiter = detectDelimiter(normalized)
        val rows = try {
            parseRecords(normalized, delimiter)
        } catch (error: IllegalArgumentException) {
            return FoodCsvParseResult(emptyList(), 0, listOf(error.message ?: "Nieprawidłowa struktura CSV."))
        }
        if (rows.size > MAX_CSV_ROWS) {
            return FoodCsvParseResult(emptyList(), 0, listOf("Katalog zawiera ponad 100 000 wierszy. Podziel go na mniejsze pliki."))
        }
        if (rows.isEmpty()) return FoodCsvParseResult(emptyList(), 0, listOf("Nie znaleziono wiersza nagłówka."))
        if (rows.first().size > MAX_CSV_COLUMNS) {
            return FoodCsvParseResult(emptyList(), 0, listOf("CSV zawiera zbyt wiele kolumn. Maksymalnie: $MAX_CSV_COLUMNS."))
        }
        val header = rows.first().map { it.trim().lowercase(Locale.ROOT) }
        val recognizedHeaders = header.mapNotNull { cell ->
            aliases.entries.firstOrNull { (_, names) -> cell in names }?.key
        }
        val coreKeys = setOf("calories", "protein", "fat", "carbs")
        val dualBasisKeys = coreKeys + setOf(
            "fiber", "sugars", "saturated_fat", "potassium", "calcium", "iron",
            "magnesium", "vitamin_c", "vitamin_d", "vitamin_b12"
        )
        fun basisColumnIndex(key: String, suffix: String): Int =
            header.indexOfFirst { it in aliases[key].orEmpty() && it.endsWith(suffix) }
        val gramsComplete = coreKeys.all { basisColumnIndex(it, "_100g") >= 0 }
        val millilitersComplete = coreKeys.all { basisColumnIndex(it, "_100ml") >= 0 }
        val hasGramCoreColumn = coreKeys.any { basisColumnIndex(it, "_100g") >= 0 }
        val hasMilliliterCoreColumn = coreKeys.any { basisColumnIndex(it, "_100ml") >= 0 }
        if (hasGramCoreColumn && hasMilliliterCoreColumn && !gramsComplete && !millilitersComplete) {
            return FoodCsvParseResult(
                emptyList(), 0,
                listOf("CSV miesza niepełne wartości na 100 g i 100 ml. Uzupełnij jeden pełny zestaw, aby uniknąć błędnego przeliczenia.")
            )
        }
        val preferredBasisSuffix = when {
            gramsComplete -> "_100g"
            millilitersComplete -> "_100ml"
            else -> null
        }
        val duplicateHeaders = recognizedHeaders.groupingBy { it }.eachCount()
            .filter { (key, count) ->
                if (count <= 1) return@filter false
                val matching = header.filter { it in aliases[key].orEmpty() }
                val suffixes = matching.mapNotNull { cell ->
                    when {
                        cell.endsWith("_100g") -> "_100g"
                        cell.endsWith("_100ml") -> "_100ml"
                        else -> null
                    }
                }
                key !in dualBasisKeys || matching.size != 2 ||
                    suffixes.size != 2 || suffixes.toSet().size != 2
            }.keys
        if (duplicateHeaders.isNotEmpty()) {
            return FoodCsvParseResult(emptyList(), 0, listOf("Powtórzone kolumny CSV: " + duplicateHeaders.joinToString(", ")))
        }
        val indexes = aliases.mapValues { (key, names) ->
            val basisIndex = preferredBasisSuffix?.let { suffix ->
                header.indexOfFirst { it in names && it.endsWith(suffix) }
            } ?: -1
            if (basisIndex >= 0) basisIndex else header.indexOfFirst { it in names }
        }
        val required = listOf("name", "calories", "protein", "fat", "carbs")
        val missing = required.filter { (indexes[it] ?: -1) < 0 }
        if (missing.isNotEmpty()) {
            return FoodCsvParseResult(emptyList(), 0, listOf("Brak wymaganych kolumn: " + missing.joinToString(", ")))
        }

        val products = mutableListOf<FoodProduct>()
        val errors = mutableListOf<String>()
        val seenBarcodes = mutableSetOf<String>()
        rows.drop(1).forEachIndexed { index, row ->
            if (row.all { it.isBlank() }) return@forEachIndexed
            if (row.size > header.size) {
                errors += "Wiersz ${index + 2}: zawiera więcej pól niż nagłówek."
                return@forEachIndexed
            }
            fun value(key: String): String? = indexes[key]?.takeIf { it >= 0 }?.let(row::getOrNull)?.trim()
            val name = value("name").orEmpty()
            val calories = value("calories")?.toDoubleOrNullFlexible()
            val protein = value("protein")?.toDoubleOrNullFlexible()
            val fat = value("fat")?.toDoubleOrNullFlexible()
            val carbs = value("carbs")?.toDoubleOrNullFlexible()
            val weightText = value("unit_weight")
            val unitWeight = weightText?.takeIf { it.isNotBlank() }?.toDoubleOrNullFlexible()
            val rawBarcode = value("barcode")?.takeIf { it.isNotBlank() }
            val brand = value("brand")?.takeIf { it.isNotBlank() }?.take(160)
            val sourceStores = value("stores")?.takeIf { it.isNotBlank() }?.take(240)
            val stores = sourceStores ?: FoodRetailerBrandResolver.inferStores(brand)
            val barcode = rawBarcode?.let(FoodBarcodeValidator::normalize)
            val duplicateBarcode = barcode != null && !seenBarcodes.add(barcode)
            val basisText = value("basis")?.trim()?.lowercase(Locale.ROOT)
            val inferredBasis = indexes["calories"]?.let(header::getOrNull)?.endsWith("_100ml") == true ||
                indexes["protein"]?.let(header::getOrNull)?.endsWith("_100ml") == true
            val basis = when (basisText) {
                null, "" -> if (inferredBasis) NutritionBasis.MILLILITERS else NutritionBasis.GRAMS
                "g", "gram", "grams", "gramy", "gramów", "na 100 g", "100g" -> NutritionBasis.GRAMS
                "ml", "milliliter", "milliliters", "millilitre", "millilitres", "mililitr", "mililitry", "na 100 ml", "100ml" -> NutritionBasis.MILLILITERS
                else -> null
            }
            val densityText = value("density")
            val density = densityText?.takeIf { it.isNotBlank() }?.toDoubleOrNullFlexible()
            fun optionalNumber(key: String): Double? = value(key)?.takeIf { it.isNotBlank() }?.toDoubleOrNullFlexible()
            val nutrientProfile = FoodNutrientProfile(
                fiberGrams = optionalNumber("fiber"),
                sugarsGrams = optionalNumber("sugars"),
                saturatedFatGrams = optionalNumber("saturated_fat"),
                sodiumMg = optionalNumber("sodium"),
                potassiumMg = optionalNumber("potassium"),
                calciumMg = optionalNumber("calcium"),
                ironMg = optionalNumber("iron"),
                magnesiumMg = optionalNumber("magnesium"),
                vitaminCMg = optionalNumber("vitamin_c"),
                vitaminDMicrograms = optionalNumber("vitamin_d"),
                vitaminB12Micrograms = optionalNumber("vitamin_b12")
            )
            val nutrientFieldsValid = listOf("fiber", "sugars", "saturated_fat", "sodium", "potassium", "calcium", "iron", "magnesium", "vitamin_c", "vitamin_d", "vitamin_b12")
                .all { key -> value(key).isNullOrBlank() || optionalNumber(key)?.let { it.isFinite() && it >= 0.0 } == true }
            val metadataFieldsValid = listOfNotNull(brand, stores).all { metadata ->
                metadata.none(Char::isISOControl)
            }
            val valid = name.isNotBlank() && name.length <= 180 && basis != null && calories != null && protein != null && fat != null && carbs != null &&
                calories.isFinite() && calories in 0.0..1000.0 &&
                protein.isFinite() && protein in 0.0..100.0 &&
                fat.isFinite() && fat in 0.0..100.0 &&
                carbs.isFinite() && carbs in 0.0..100.0 &&
                (protein + fat + carbs) <= 105.0 &&
                (weightText.isNullOrBlank() || (unitWeight != null && unitWeight.isFinite() && unitWeight in 0.1..5000.0)) &&
                (rawBarcode == null || barcode != null) &&
                !duplicateBarcode &&
                (densityText.isNullOrBlank() || (density != null && density.isFinite() && density in 0.01..20.0)) &&
                nutrientFieldsValid && nutrientProfile.isValid() && metadataFieldsValid &&
                (basis != NutritionBasis.MILLILITERS || unitWeight == null || density != null)
            if (!valid) {
                errors += "Wiersz ${index + 2}: brak nazwy lub nieprawidłowe wartości."
            } else {
                products += FoodProduct(
                    id = "csv:${UUID.randomUUID()}",
                    name = name,
                    caloriesPer100 = calories!!,
                    proteinPer100 = protein!!,
                    fatPer100 = fat!!,
                    carbohydratesPer100 = carbs!!,
                    unitWeightGrams = unitWeight,
                    barcode = barcode,
                    nutritionBasis = basis!!,
                    densityGramsPerMl = density,
                    nutrientProfile = nutrientProfile,
                    brand = brand,
                    stores = stores
                )
            }
        }
        return FoodCsvParseResult(products, errors.size, errors.take(10))
    }

    fun templateCsv(): String {
        val header = "name;calories;protein;fat;carbohydrates;unit_weight_grams;barcode;nutrition_basis;density_grams_per_ml;fiber_g;sugars_g;saturated_fat_g;sodium_mg;potassium_mg;calcium_mg;iron_mg;magnesium_mg;vitamin_c_mg;vitamin_d_ug;vitamin_b12_ug"
        val emptyMicronutrients = List(11) { "" }.joinToString(";")
        val examples = listOf(
            "Jajko;143;12.6;9.5;0.7;55;;GRAMS;",
            "Banan;89;1.1;0.3;22.8;120;;GRAMS;",
            "Mleko 2%;50;3.4;2;4.8;;5901234123457;MILLILITERS;1.03"
        )
        return "\uFEFF" + (listOf(header) + examples.map { "$it$emptyMicronutrients" }).joinToString("\r\n")
    }

    fun exportProductsCsv(products: List<FoodProduct>): String {
        fun cell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
        val header = listOf("name", "calories", "protein", "fat", "carbohydrates", "unit_weight_grams", "barcode", "nutrition_basis", "density_grams_per_ml", "brand", "stores", "fiber_g", "sugars_g", "saturated_fat_g", "sodium_mg", "potassium_mg", "calcium_mg", "iron_mg", "magnesium_mg", "vitamin_c_mg", "vitamin_d_ug", "vitamin_b12_ug")
        val rows = products.map { product ->
            listOf(
                product.name,
                product.caloriesPer100.toString(),
                product.proteinPer100.toString(),
                product.fatPer100.toString(),
                product.carbohydratesPer100.toString(),
                product.unitWeightGrams?.toString().orEmpty(),
                product.barcode.orEmpty(),
                product.nutritionBasis.name,
                product.densityGramsPerMl?.toString().orEmpty(),
                product.brand.orEmpty(),
                product.stores.orEmpty(),
                product.nutrientProfile.fiberGrams?.toString().orEmpty(),
                product.nutrientProfile.sugarsGrams?.toString().orEmpty(),
                product.nutrientProfile.saturatedFatGrams?.toString().orEmpty(),
                product.nutrientProfile.sodiumMg?.toString().orEmpty(),
                product.nutrientProfile.potassiumMg?.toString().orEmpty(),
                product.nutrientProfile.calciumMg?.toString().orEmpty(),
                product.nutrientProfile.ironMg?.toString().orEmpty(),
                product.nutrientProfile.magnesiumMg?.toString().orEmpty(),
                product.nutrientProfile.vitaminCMg?.toString().orEmpty(),
                product.nutrientProfile.vitaminDMicrograms?.toString().orEmpty(),
                product.nutrientProfile.vitaminB12Micrograms?.toString().orEmpty()
            )
        }
        return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n") { row -> row.joinToString(";") { cell(it) } }
    }

    private fun detectDelimiter(text: String): Char {
        var semicolons = 0
        var commas = 0
        var quoted = false
        var index = 0
        while (index < text.length && text[index] != '\n' && text[index] != '\r') {
            val char = text[index]
            when {
                char == '"' && quoted && index + 1 < text.length && text[index + 1] == '"' -> index++
                char == '"' -> quoted = !quoted
                !quoted && char == ';' -> semicolons++
                !quoted && char == ',' -> commas++
            }
            index++
        }
        return if (semicolons >= commas) ';' else ','
    }

    private fun parseRecords(text: String, delimiter: Char): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var quoteClosed = false
        var fieldStarted = false
        var index = 0

        fun append(value: Char) {
            if (field.length >= MAX_CSV_FIELD_CHARS) {
                throw IllegalArgumentException("Pole CSV przekracza limit $MAX_CSV_FIELD_CHARS znaków.")
            }
            field.append(value)
        }

        fun finishField() {
            fields += field.toString()
            field.setLength(0)
            quoted = false
            quoteClosed = false
            fieldStarted = false
        }

        fun finishRecord() {
            finishField()
            if (fields.any { it.isNotBlank() }) records += fields
            fields = mutableListOf()
        }

        while (index < text.length) {
            val char = text[index]
            when {
                quoted && char == '"' && index + 1 < text.length && text[index + 1] == '"' -> {
                    append('"')
                    index++
                }
                quoted && char == '"' -> {
                    quoted = false
                    quoteClosed = true
                }
                quoted -> append(char)
                quoteClosed && char == delimiter -> finishField()
                quoteClosed && (char == '\n' || char == '\r') -> {
                    finishRecord()
                    if (char == '\r' && index + 1 < text.length && text[index + 1] == '\n') index++
                }
                quoteClosed && (char == ' ' || char == '\t') -> Unit
                quoteClosed -> throw IllegalArgumentException("Nieoczekiwany znak po zamknięciu pola tekstowego CSV.")
                char == '"' && !fieldStarted && field.isEmpty() -> {
                    quoted = true
                    fieldStarted = true
                }
                char == '"' -> throw IllegalArgumentException("Cudzysłów w niecytowanym polu CSV.")
                char == delimiter -> finishField()
                char == '\n' || char == '\r' -> {
                    finishRecord()
                    if (char == '\r' && index + 1 < text.length && text[index + 1] == '\n') index++
                }
                else -> {
                    append(char)
                    if (!char.isWhitespace()) fieldStarted = true
                }
            }
            index++
        }

        if (quoted) throw IllegalArgumentException("Niezamknięte pole tekstowe w CSV.")
        fields += field.toString()
        if (fields.any { it.isNotBlank() }) records += fields
        return records
    }

    private const val MAX_CSV_CHARS = 64_000_000
    private const val MAX_CSV_ROWS = 100_001
    private const val MAX_CSV_COLUMNS = 64
    private const val MAX_CSV_FIELD_CHARS = 4096

    private fun String.toDoubleOrNullFlexible(): Double? = replace(',', '.').toDoubleOrNull()
}
