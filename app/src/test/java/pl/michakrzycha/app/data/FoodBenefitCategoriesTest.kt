package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodBenefitCategoriesTest {

    private fun product(
        basis: NutritionBasis = NutritionBasis.GRAMS,
        protein: Double = 5.0,
        profile: FoodNutrientProfile = FoodNutrientProfile()
    ) = FoodProduct(
        id = "test-food",
        name = "Produkt testowy",
        caloriesPer100 = 100.0,
        proteinPer100 = protein,
        fatPer100 = 2.0,
        carbohydratesPer100 = 10.0,
        nutritionBasis = basis,
        nutrientProfile = profile
    )

    @Test
    fun missingNutrientValuesNeverQualifyForLowContentFilters() {
        val item = product()
        assertFalse(FoodBenefitCategories.matches(item, FoodBenefitCategory.LOW_SUGAR))
        assertFalse(FoodBenefitCategories.matches(item, FoodBenefitCategory.LOW_SODIUM))
        assertFalse(FoodBenefitCategories.matches(item, FoodBenefitCategory.LOW_SATURATED_FAT))
    }

    @Test
    fun lowSugarUsesDifferentThresholdsForSolidAndLiquidProducts() {
        val solidAtLimit = product(profile = FoodNutrientProfile(sugarsGrams = 5.0))
        val solidAboveLimit = product(profile = FoodNutrientProfile(sugarsGrams = 5.01))
        val liquidAtLimit = product(
            basis = NutritionBasis.MILLILITERS,
            profile = FoodNutrientProfile(sugarsGrams = 2.5)
        )
        val liquidAboveLimit = product(
            basis = NutritionBasis.MILLILITERS,
            profile = FoodNutrientProfile(sugarsGrams = 2.51)
        )

        assertTrue(FoodBenefitCategories.matches(solidAtLimit, FoodBenefitCategory.LOW_SUGAR))
        assertFalse(FoodBenefitCategories.matches(solidAboveLimit, FoodBenefitCategory.LOW_SUGAR))
        assertTrue(FoodBenefitCategories.matches(liquidAtLimit, FoodBenefitCategory.LOW_SUGAR))
        assertFalse(FoodBenefitCategories.matches(liquidAboveLimit, FoodBenefitCategory.LOW_SUGAR))
    }

    @Test
    fun lowSodiumRequiresMeasuredValueAtOrBelowThreshold() {
        val atLimit = product(profile = FoodNutrientProfile(sodiumMg = 48.0))
        val aboveLimit = product(profile = FoodNutrientProfile(sodiumMg = 48.01))

        assertTrue(FoodBenefitCategories.matches(atLimit, FoodBenefitCategory.LOW_SODIUM))
        assertFalse(FoodBenefitCategories.matches(aboveLimit, FoodBenefitCategory.LOW_SODIUM))
        val liquidAtLimit = product(
            basis = NutritionBasis.MILLILITERS,
            profile = FoodNutrientProfile(sodiumMg = 48.0)
        )
        assertEquals(
            listOf("Sód: 48,00 mg / 100 ml"),
            FoodBenefitCategories.evidenceFor(liquidAtLimit, FoodBenefitCategory.LOW_SODIUM)
        )
    }

    @Test
    fun saturatedFatThresholdAndProteinThresholdAreApplied() {
        val solidAtLimit = product(profile = FoodNutrientProfile(saturatedFatGrams = 1.5))
        val liquidAtLimit = product(
            basis = NutritionBasis.MILLILITERS,
            profile = FoodNutrientProfile(saturatedFatGrams = 0.75)
        )
        val proteinAtLimit = product(protein = 20.0)
        val proteinBelowLimit = product(protein = 19.99)

        assertTrue(FoodBenefitCategories.matches(solidAtLimit, FoodBenefitCategory.LOW_SATURATED_FAT))
        assertTrue(FoodBenefitCategories.matches(liquidAtLimit, FoodBenefitCategory.LOW_SATURATED_FAT))
        assertEquals(
            listOf("Tłuszcze nasycone: 0,75 g / 100 ml"),
            FoodBenefitCategories.evidenceFor(liquidAtLimit, FoodBenefitCategory.LOW_SATURATED_FAT)
        )
        assertTrue(FoodBenefitCategories.matches(proteinAtLimit, FoodBenefitCategory.PROTEIN_RICH))
        assertFalse(FoodBenefitCategories.matches(proteinBelowLimit, FoodBenefitCategory.PROTEIN_RICH))
    }

    @Test
    fun lowerSugarScorePrefersSmallerMeasuredAmounts() {
        val lower = product(profile = FoodNutrientProfile(sugarsGrams = 1.0))
        val higher = product(profile = FoodNutrientProfile(sugarsGrams = 4.0))

        assertTrue(
            FoodBenefitCategories.scoreFor(lower, FoodBenefitCategory.LOW_SUGAR) >
                FoodBenefitCategories.scoreFor(higher, FoodBenefitCategory.LOW_SUGAR)
        )
        assertEquals(
            listOf("Cukry: 1,00 g / 100 g"),
            FoodBenefitCategories.evidenceFor(lower, FoodBenefitCategory.LOW_SUGAR)
        )
    }
}
