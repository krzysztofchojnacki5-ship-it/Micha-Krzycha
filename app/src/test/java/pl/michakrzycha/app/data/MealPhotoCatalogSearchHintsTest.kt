package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MealPhotoCatalogSearchHintsTest {
    @Test
    fun mapsSpecificVisualLabelsToPolishCatalogueQueries() {
        assertEquals("kurczak", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Chicken", 0.9)))
        assertEquals("ryby", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Fish", 0.8)))
        assertEquals("kasze i zboża", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Grain", 0.7)))
        assertEquals("jogurt", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Yogurt", 0.6)))
        assertEquals("frytki", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("French Fries", 0.8)))
        assertEquals("pierogi", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Dumpling", 0.8)))
        assertEquals("borówki", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Blueberry", 0.8)))
        assertEquals("kiełbasa", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Sausage", 0.8)))
        assertEquals("bułka", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Bread Roll", 0.8)))
        assertEquals("bajgiel", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Bagel", 0.8)))
        assertEquals("rogal", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Croissant", 0.8)))
    }

    @Test
    fun genericLabelsNeverBecomeCatalogueQueries() {
        listOf("Food", "Dish", "Ingredient", "Cuisine", "Recipe", "Bowl").forEach { raw ->
            assertNull(MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel(raw, 0.95)))
        }
    }

    @Test
    fun weakOrInvalidLabelsAreNotActionable() {
        assertNull(MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Chicken", 0.44)))
        assertNull(MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Chicken", Double.NaN)))
        assertNull(MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Chicken", 0.9), Double.NaN))
    }

    @Test
    fun unknownUsefulLabelsKeepTheirPolishDisplayName() {
        assertEquals("Baton", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("Baton", 0.8)))
    }

    @Test
    fun labelNormalizationIsLocaleIndependent() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"))
            assertEquals("ryby", MealPhotoCatalogSearchHints.queryFor(MealPhotoVisualLabel("FISH", 0.8)))
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }
}
