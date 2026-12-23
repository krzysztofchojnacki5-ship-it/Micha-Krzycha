package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickMealSuggestionRowsTest {
    @Test
    fun splitsNineSuggestionsIntoTwoBalancedRows() {
        val rows = QuickMealSuggestionRows.split((1..9).toList())
        assertEquals(listOf(1, 2, 3, 4, 5), rows[0])
        assertEquals(listOf(6, 7, 8, 9), rows[1])
    }

    @Test
    fun keepsSmallListsInOneRow() {
        assertEquals(listOf(listOf("Kanapka", "Jajecznica")), QuickMealSuggestionRows.split(listOf("Kanapka", "Jajecznica")))
    }

    @Test
    fun emptyListDoesNotCreateAnInvalidChunkSize() {
        assertEquals(emptyList<List<String>>(), QuickMealSuggestionRows.split(emptyList<String>()))
    }

    @Test
    fun preservesOrderAndNeverCreatesMoreThanTwoRows() {
        val items = (1..25).toList()
        val rows = QuickMealSuggestionRows.split(items)
        assertEquals(2, rows.size)
        assertEquals(items, rows.flatten())
    }
}
