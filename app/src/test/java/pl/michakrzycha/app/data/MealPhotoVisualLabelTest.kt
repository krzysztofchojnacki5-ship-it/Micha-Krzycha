package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MealPhotoVisualLabelTest {

    @Test
    fun labelConfidenceAndNameAreValidated() {
        assertTrue(MealPhotoVisualLabel("Food", 0.8).isValid())
        assertFalse(MealPhotoVisualLabel("", 0.8).isValid())
        assertFalse(MealPhotoVisualLabel("Food", Double.NaN).isValid())
        assertFalse(MealPhotoVisualLabel("Food", 1.01).isValid())
    }

    @Test
    fun commonFoodLabelsArePresentedInPolish() {
        assertEquals("Jedzenie", MealPhotoVisualLabel("Food", 0.9).displayName)
        assertEquals("Warzywa", MealPhotoVisualLabel("Vegetable", 0.8).displayName)
        assertEquals("Pieczywo", MealPhotoVisualLabel("Bread", 0.7).displayName)
        assertEquals("Kurczak", MealPhotoVisualLabel("Chicken", 0.8).displayName)
        assertEquals("Orzechy", MealPhotoVisualLabel("Nut", 0.7).displayName)
        assertEquals("Jogurt", MealPhotoVisualLabel("Yogurt", 0.6).displayName)
        assertEquals("Drób", MealPhotoVisualLabel("Poultry", 0.8).displayName)
        assertEquals("Soczewica", MealPhotoVisualLabel("Lentil", 0.7).displayName)
        assertEquals("Łosoś", MealPhotoVisualLabel("Salmon", 0.9).displayName)
        assertEquals("Owsianka", MealPhotoVisualLabel("Oatmeal", 0.8).displayName)
        assertEquals("Frytki", MealPhotoVisualLabel("French Fries", 0.8).displayName)
        assertEquals("Pierogi", MealPhotoVisualLabel("Dumpling", 0.8).displayName)
        assertEquals("Borówki", MealPhotoVisualLabel("Blueberry", 0.8).displayName)
        assertEquals("Kiełbasa", MealPhotoVisualLabel("Sausage", 0.8).displayName)
        assertEquals("Bułka", MealPhotoVisualLabel("Bread Roll", 0.8).displayName)
        assertEquals("Bajgiel", MealPhotoVisualLabel("Bagel", 0.8).displayName)
        assertEquals("Rogal", MealPhotoVisualLabel("Croissant", 0.8).displayName)
    }

    @Test
    fun confidenceBandsAreExplicitAndUseStableBoundaries() {
        assertEquals("wysoka", MealPhotoVisualLabel("Fruit", 0.75).confidenceDescription)
        assertEquals("średnia", MealPhotoVisualLabel("Fruit", 0.55).confidenceDescription)
        assertEquals("niska", MealPhotoVisualLabel("Fruit", 0.54).confidenceDescription)
    }

    @Test
    fun unknownLabelsKeepOriginalModelText() {
        assertEquals("Bowl", MealPhotoVisualLabel("Bowl", 0.75).displayName)
    }

    @Test
    fun labelNormalizationIsIndependentOfDeviceLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals("Ryby", MealPhotoVisualLabel("FISH", 0.8).displayName)
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun genericLabelsAreNotOfferedAsCatalogueSearchHints() {
        assertFalse(MealPhotoVisualLabel("Food", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Dish", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Meal", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Plate", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Bowl", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Tableware", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Ingredient", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Cuisine", 0.9).isUsefulSearchHint)
        assertFalse(MealPhotoVisualLabel("Recipe", 0.9).isUsefulSearchHint)
        assertTrue(MealPhotoVisualLabel("Vegetable", 0.9).isUsefulSearchHint)
        assertTrue(MealPhotoVisualLabel("Fruit", 0.9).isUsefulSearchHint)
    }

    @Test
    fun filterRemovesWeakInvalidAndDuplicateLabelsAndSortsByConfidence() {
        val selected = MealPhotoVisualLabelFilter.select(
            listOf(
                MealPhotoVisualLabel("Food", 0.5),
                MealPhotoVisualLabel("Vegetable", 0.9),
                MealPhotoVisualLabel("food", 0.8),
                MealPhotoVisualLabel("  FOOD   ", 0.7),
                MealPhotoVisualLabel("Weak", 0.2),
                MealPhotoVisualLabel("Invalid", Double.NaN)
            )
        )
        assertEquals(listOf("Vegetable", "food"), selected.map { it.rawLabel })
    }

    @Test
    fun filterRejectsInvalidConfigurationAndHonorsLimit() {
        assertTrue(MealPhotoVisualLabelFilter.select(emptyList(), Double.NaN).isEmpty())
        assertTrue(MealPhotoVisualLabelFilter.select(emptyList(), limit = 0).isEmpty())
        val labels = (1..10).map { MealPhotoVisualLabel("label-$it", it / 10.0) }
        assertEquals(3, MealPhotoVisualLabelFilter.select(labels, limit = 3).size)
    }

    @Test
    fun defaultFilterKeepsAtMostEightAndIncludesExactConfidenceBoundary() {
        val labels = (1..16).map { MealPhotoVisualLabel("label-$it", it / 20.0) }
        val selected = MealPhotoVisualLabelFilter.select(labels)
        assertEquals(8, selected.size)
        assertTrue(selected.all { it.confidence >= 0.35 })
        val boundary = MealPhotoVisualLabelFilter.select(
            listOf(MealPhotoVisualLabel("At threshold", 0.35), MealPhotoVisualLabel("Below", 0.349))
        )
        assertEquals(listOf("At threshold"), boundary.map { it.rawLabel })
    }
}
