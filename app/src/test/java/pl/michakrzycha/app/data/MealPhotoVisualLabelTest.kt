package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
    }

    @Test
    fun unknownLabelsKeepOriginalModelText() {
        assertEquals("Bowl", MealPhotoVisualLabel("Bowl", 0.75).displayName)
    }
}
