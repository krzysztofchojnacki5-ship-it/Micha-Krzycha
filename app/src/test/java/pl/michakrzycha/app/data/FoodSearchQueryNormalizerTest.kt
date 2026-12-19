package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodSearchQueryNormalizerTest {
    @Test
    fun trimsAndCollapsesWhitespaceWithoutRemovingPolishLetters() {
        assertEquals("żółty ser", FoodSearchQueryNormalizer.normalize("  żółty\n  ser  "))
    }

    @Test
    fun removesControlCharacters() {
        assertEquals("mleko", FoodSearchQueryNormalizer.normalize("mle\u0000ko"))
    }

    @Test
    fun preservesDigitsAndPolishSearchTerms() {
        assertEquals("mleko 2% tłuszczu", FoodSearchQueryNormalizer.normalize("mleko 2% tłuszczu"))
        assertTrue(FoodSearchQueryNormalizer.isValid("B12"))
    }

    @Test
    fun acceptsTwoCharacterProductQueries() {
        assertTrue(FoodSearchQueryNormalizer.isValid("ser"))
        assertTrue(FoodSearchQueryNormalizer.isValid("ab"))
    }

    @Test
    fun validatesUsefulQueryLengthAndContent() {
        assertTrue(FoodSearchQueryNormalizer.isValid("jogurt"))
        assertFalse(FoodSearchQueryNormalizer.isValid("a"))
        assertFalse(FoodSearchQueryNormalizer.isValid("   "))
        assertFalse(FoodSearchQueryNormalizer.isValid("x".repeat(121)))
    }
}
