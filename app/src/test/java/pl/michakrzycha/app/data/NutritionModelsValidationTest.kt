package pl.michakrzycha.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionModelsValidationTest {
    @Test
    fun acceptsValidProductAndRejectsInvalidNutritionValues() {
        val valid = FoodProduct("valid", "Ryż", 350.0, 7.0, 1.0, 78.0)
        assertTrue(valid.name == "Ryż")

        assertThrows(IllegalArgumentException::class.java) {
            FoodProduct("bad", " ", 100.0, 1.0, 1.0, 1.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FoodProduct("bad-kcal", "Produkt", Double.NaN, 1.0, 1.0, 1.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FoodProduct("bad-macro", "Produkt", 100.0, 101.0, 1.0, 1.0)
        }
    }

    @Test
    fun rejectsInvalidPortionsAndDailyGoals() {
        val product = FoodProduct("valid", "Ryż", 350.0, 7.0, 1.0, 78.0)
        assertThrows(IllegalArgumentException::class.java) {
            FoodEntry("bad-entry", product, 0.0, MealType.LUNCH)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FoodEntry("bad-entry", product, Double.POSITIVE_INFINITY, MealType.LUNCH)
        }
        assertFalse(DailyGoals(2000, Double.NaN, 70.0, 250.0).isValid())
        assertFalse(DailyGoals(0, 120.0, 70.0, 250.0).isValid())
        assertTrue(DailyGoals().isValid())
    }
}
