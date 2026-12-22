package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {
    @Test
    fun bmiUsesWeightAndHeightInMetres() {
        val profile = UserProfile(70.0, 30, 175.0, BiologicalSex.MALE)
        assertEquals(22.86, profile.bmi, 0.02)
        assertEquals("Masa ciała w normie", profile.bmiCategory)
    }

    @Test
    fun mifflinStJeorUsesSexAndAge() {
        val male = UserProfile(80.0, 30, 180.0, BiologicalSex.MALE)
        val female = male.copy(sex = BiologicalSex.FEMALE)
        assertEquals(1780.0, male.bmr, 0.001)
        assertEquals(1614.0, female.bmr, 0.001)
    }

    @Test
    fun goalChangesCaloriesAndMacrosRemainPositive() {
        val profile = UserProfile(80.0, 30, 180.0, BiologicalSex.MALE)
        val lose = profile.copy(goal = NutritionGoal.LOSE).recommendedDailyGoals()
        val maintain = profile.copy(goal = NutritionGoal.MAINTAIN).recommendedDailyGoals()
        val gain = profile.copy(goal = NutritionGoal.GAIN).recommendedDailyGoals()
        assertTrue(lose.caloriesKcal < maintain.caloriesKcal)
        assertTrue(gain.caloriesKcal > maintain.caloriesKcal)
        assertTrue(lose.isValid())
        assertTrue(maintain.isValid())
        assertTrue(gain.isValid())
    }

    @Test
    fun newProfileDefaultsToActiveWorkAndTrainingLevel() {
        assertEquals(ActivityLevel.HIGH, UserProfile().activity)
        assertTrue(UserProfile().recommendedDailyGoals().proteinGrams in 150.0..160.0)
    }

    @Test
    fun profileRejectsImplausibleOrInvalidMeasurements() {
        assertTrue(!UserProfile(weightKg = -1.0).isValid())
        assertTrue(!UserProfile(ageYears = 0).isValid())
        assertTrue(!UserProfile(heightCm = Double.NaN).isValid())
    }
}
