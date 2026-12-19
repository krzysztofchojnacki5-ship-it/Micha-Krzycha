package pl.michakrzycha.app.data

import java.util.Locale
import java.text.Normalizer

/**
 * Portable, semicolon-delimited meal-template format.
 * One CSV row represents one product within a named meal template.
 */
data class MealTemplateCsvParseResult(
    val templates: List<SavedMealTemplate>,
    val errors: List<String>
)

object MealTemplateCsvTransfer {
    private val header = listOf(
        "template_name", "meal", "product_id", "product_name",
        "calories_per_100", "protein_per_100", "fat_per_100",
        "carbohydrates_per_100", "amount", "nutrition_basis",
        "density_grams_per_ml", "unit_weight_grams", "barcode"
    )

    fun templateCsv(): String = header.joinToString(";") + "\n"

    fun export(templates: List<SavedMealTemplate>): String = buildString {
        append('\uFEFF')
        append(header.joinToString(";"))
        append('\n')
        templates.forEach { template ->
            template.items.forEach { item ->
                val p = item.product
                val fields = listOf(
                    template.name, template.meal.name, p.id, p.name,
                    number(p.caloriesPer100), number(p.proteinPer100),
                    number(p.fatPer100), number(p.carbohydratesPer100),
                    number(item.amountGrams), p.nutritionBasis.name,
                    p.densityGramsPerMl?.let(::number).orEmpty(),
                    p.unitWeightGrams?.let(::number).orEmpty(), p.barcode.orEmpty()
                )
                append(fields.joinToString(";") { escape(it) })
                append('\n')
            }
        }
    }

    fun parse(csv: String): MealTemplateCsvParseResult {
        val rows = parseRows(csv.removePrefix("\uFEFF"))
        if (rows.isEmpty()) return MealTemplateCsvParseResult(emptyList(), listOf("Plik CSV jest pusty."))
        val normalizedHeader = rows.first().map { it.trim().lowercase(Locale.ROOT) }
        val indexes = header.associateWith { normalizedHeader.indexOf(it) }
        val missing = header.take(10).filter { (indexes[it] ?: -1) < 0 }
        if (missing.isNotEmpty()) return MealTemplateCsvParseResult(emptyList(), listOf("Brak wymaganych kolumn: ${missing.joinToString(", ")}"))
        val grouped = linkedMapOf<String, MutableList<SavedMealTemplateItem>>()
        val meals = linkedMapOf<String, MealType>()
        val errors = mutableListOf<String>()
        rows.drop(1).forEachIndexed { index, row ->
            val line = index + 2
            try {
                fun value(key: String): String {
                    val column = indexes[key] ?: -1
                    return if (column >= 0) row.getOrNull(column)?.trim().orEmpty() else ""
                }
                val name = value("template_name")
                require(name.isNotBlank() && name.length <= 100) { "nieprawidłowa nazwa szablonu" }
                val meal = MealType.valueOf(value("meal").uppercase(Locale.ROOT))
                val productName = value("product_name")
                require(productName.isNotBlank() && productName.length <= 180) { "nieprawidłowa nazwa produktu" }
                fun numeric(key: String, required: Boolean = true): Double? {
                    val raw = value(key)
                    if (raw.isBlank() && !required) return null
                    return raw.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
                        ?: throw IllegalArgumentException("nieprawidłowa wartość $key")
                }
                val basis = NutritionBasis.valueOf(value("nutrition_basis").uppercase(Locale.ROOT))
                val density = numeric("density_grams_per_ml", false)
                val barcode = value("barcode").ifBlank { null }
                require(barcode == null || FoodBarcodeValidator.normalize(barcode) != null) { "nieprawidłowy kod kreskowy" }
                val product = FoodProduct(
                    id = value("product_id").ifBlank { "import:${normalizeName(productName)}" },
                    name = productName,
                    caloriesPer100 = numeric("calories_per_100")!!,
                    proteinPer100 = numeric("protein_per_100")!!,
                    fatPer100 = numeric("fat_per_100")!!,
                    carbohydratesPer100 = numeric("carbohydrates_per_100")!!,
                    unitWeightGrams = numeric("unit_weight_grams", false),
                    barcode = value("barcode").ifBlank { null },
                    nutritionBasis = basis,
                    densityGramsPerMl = density
                )
                val amount = numeric("amount")!!
                require(amount in 0.01..100000.0) { "ilość poza dozwolonym zakresem" }
                val key = normalizeName(name)
                val existingMeal = meals[key]
                require(existingMeal == null || existingMeal == meal) { "jeden szablon zawiera różne typy posiłku" }
                meals[key] = meal
                grouped.getOrPut(key) { mutableListOf() }.add(SavedMealTemplateItem(product, amount))
            } catch (e: Exception) {
                errors += "Wiersz $line: ${e.message ?: "nieprawidłowe dane"}."
            }
        }
        val templates = grouped.map { (key, items) ->
            SavedMealTemplate("import:$key", rows.drop(1).firstOrNull { normalizeName(it.getOrNull(indexes["template_name"] ?: -1)?.trim().orEmpty()) == key }?.getOrNull(indexes["template_name"] ?: -1)?.trim().orEmpty(), meals.getValue(key), items)
        }.filter { it.items.isNotEmpty() && it.name.isNotBlank() }
        return MealTemplateCsvParseResult(templates, errors)
    }

    private fun normalizeName(value: String): String =
        Normalizer.normalize(value.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun number(value: Double): String = String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
    private fun escape(value: String): String =
        if (value.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"${value.replace("\"", "\"\"")}\"" else value

    private fun parseRows(input: String): List<List<String>> {
        val result = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                quoted && ch == '"' && i + 1 < input.length && input[i + 1] == '"' -> { field.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                ch == ';' && !quoted -> { row.add(field.toString()); field.setLength(0) }
                (ch == '\n' || ch == '\r') && !quoted -> {
                    if (ch == '\r' && i + 1 < input.length && input[i + 1] == '\n') i++
                    row.add(field.toString()); field.setLength(0)
                    if (row.any { it.isNotBlank() }) result.add(row)
                    row = mutableListOf()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (quoted) throw IllegalArgumentException("Niezamknięte pole tekstowe w CSV.")
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            if (row.any { it.isNotBlank() }) result.add(row)
        }
        return result
    }
}
