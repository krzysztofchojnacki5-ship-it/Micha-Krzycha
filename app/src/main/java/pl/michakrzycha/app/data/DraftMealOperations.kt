package pl.michakrzycha.app.data

import pl.michakrzycha.app.data.FoodEntry

/**
 * Small, deterministic operations for the in-memory meal draft.
 * Repeated additions of the same catalogue product are represented as one editable line.
 */
object DraftMealOperations {
    fun add(entries: List<FoodEntry>, incoming: FoodEntry): List<FoodEntry> {
        if (incoming.id.isBlank() || entries.any { it.id == incoming.id }) return entries
        if (!isEntryValid(incoming)) return entries
        val existingIndex = entries.indexOfFirst {
            it.product.id == incoming.product.id && it.meal == incoming.meal
        }
        if (existingIndex < 0) return entries + incoming
        val existing = entries[existingIndex]
        val combined = existing.amountGrams + incoming.amountGrams
        if (!combined.isFinite() || combined !in 0.000001..100000.0) return entries
        return entries.toMutableList().also { it[existingIndex] = existing.copy(amountGrams = combined) }
    }

    fun adjust(entries: List<FoodEntry>, entryId: String, delta: Double): List<FoodEntry> {
        val index = entries.indexOfFirst { it.id == entryId }
        if (index < 0 || !delta.isFinite()) return entries
        val next = entries[index].amountGrams + delta
        if (!next.isFinite() || next !in 0.000001..100000.0) return entries
        return entries.toMutableList().also { it[index] = it[index].copy(amountGrams = next) }
    }

    fun replaceAmount(entries: List<FoodEntry>, entryId: String, amount: Double): List<FoodEntry> {
        if (!amount.isFinite() || amount !in 0.000001..100000.0) return entries
        return entries.map { if (it.id == entryId) it.copy(amountGrams = amount) else it }
    }

    fun remove(entries: List<FoodEntry>, entryId: String): List<FoodEntry> =
        entries.filterNot { it.id == entryId }

    private fun isEntryValid(entry: FoodEntry): Boolean =
        entry.id.isNotBlank() && entry.amountGrams.isFinite() && entry.amountGrams in 0.000001..100000.0 &&
            entry.caloriesKcal.isFinite() && entry.caloriesKcal >= 0.0 &&
            entry.proteinGrams.isFinite() && entry.proteinGrams >= 0.0 &&
            entry.fatGrams.isFinite() && entry.fatGrams >= 0.0 &&
            entry.carbohydratesGrams.isFinite() && entry.carbohydratesGrams >= 0.0

    /** Returns a user-facing reason when a draft must not be persisted. */
    fun validationError(entries: List<FoodEntry>): String? {
        if (entries.isEmpty()) return "Dodaj przynajmniej jeden składnik przed zapisaniem dania."
        if (entries.any { it.id.isBlank() }) return "Jeden ze składników ma nieprawidłowy identyfikator."
        if (entries.map { it.id }.distinct().size != entries.size) return "Wykryto powtórzony identyfikator składnika. Usuń i dodaj pozycję ponownie."
        if (entries.any { !it.amountGrams.isFinite() || it.amountGrams !in 0.000001..100000.0 }) {
            return "Każdy składnik musi mieć ilość większą od zera i nie większą niż 100 000 g/ml."
        }
        if (entries.any {
            !it.caloriesKcal.isFinite() || it.caloriesKcal < 0.0 ||
                !it.proteinGrams.isFinite() || it.proteinGrams < 0.0 ||
                !it.fatGrams.isFinite() || it.fatGrams < 0.0 ||
                !it.carbohydratesGrams.isFinite() || it.carbohydratesGrams < 0.0
        }) return "Dane odżywcze jednego ze składników są nieprawidłowe. Sprawdź produkt w bazie."
        val totals = listOf(
            entries.sumOf { it.caloriesKcal },
            entries.sumOf { it.proteinGrams },
            entries.sumOf { it.fatGrams },
            entries.sumOf { it.carbohydratesGrams }
        )
        if (totals.any { !it.isFinite() }) {
            return "Suma wartości odżywczych przekracza bezpieczny zakres. Zmniejsz ilości składników."
        }
        return null
    }
}
