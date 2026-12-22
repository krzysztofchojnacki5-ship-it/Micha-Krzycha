package pl.michakrzycha.app.data

enum class BiologicalSex { MALE, FEMALE }
enum class ActivityLevel(val label: String, val factor: Double) {
    SEDENTARY("Mała · siedząca", 1.2),
    LIGHT("Lekka · głównie siedząco, trochę ruchu", 1.375),
    MODERATE("Umiarkowana · spacery i 3–5 treningów", 1.55),
    HIGH("Wysoka · aktywna praca, dużo chodzenia i treningi", 1.725),
    VERY_HIGH("Bardzo wysoka · ciężka praca fizyczna i treningi", 1.9)
}
enum class NutritionGoal(val label: String, val calorieFactor: Double) {
    LOSE("Redukcja", 0.85),
    MAINTAIN("Utrzymanie", 1.0),
    GAIN("Budowanie masy", 1.10)
}

data class UserProfile(
    val weightKg: Double = 86.0,
    val ageYears: Int = 37,
    val heightCm: Double = 180.0,
    val sex: BiologicalSex = BiologicalSex.MALE,
    val activity: ActivityLevel = ActivityLevel.HIGH,
    val goal: NutritionGoal = NutritionGoal.MAINTAIN
) {
    fun isValid(): Boolean =
        weightKg.isFinite() && weightKg in 25.0..350.0 &&
            ageYears in 15..100 &&
            heightCm.isFinite() && heightCm in 100.0..230.0

    val bmi: Double get() {
        val heightM = heightCm / 100.0
        return weightKg / (heightM * heightM)
    }

    val bmiCategory: String get() = when {
        ageYears < 18 -> "Dla osób poniżej 18 lat potrzebne są siatki centylowe"
        bmi < 18.5 -> "Niedowaga"
        bmi < 25.0 -> "Masa ciała w normie"
        bmi < 30.0 -> "Nadwaga"
        bmi < 35.0 -> "Otyłość I stopnia"
        bmi < 40.0 -> "Otyłość II stopnia"
        else -> "Otyłość III stopnia"
    }

    val usesAdultBmiReference: Boolean get() = ageYears >= 18

    /** Approximate adult weight interval corresponding to BMI 18.5–24.9. */
    val healthyWeightRangeKg: ClosedFloatingPointRange<Double> get() {
        val heightSquared = (heightCm / 100.0) * (heightCm / 100.0)
        return (18.5 * heightSquared)..(24.9 * heightSquared)
    }

    val bmr: Double get() = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears +
        if (sex == BiologicalSex.MALE) 5.0 else -161.0

    val maintenanceCalories: Double get() = bmr * activity.factor
    val recommendedCalories: Int get() = (maintenanceCalories * goal.calorieFactor).toInt()

    fun recommendedDailyGoals(): DailyGoals {
        val calories = recommendedCalories.coerceAtLeast(1200)
        val protein = weightKg * 1.8
        val fat = weightKg * 0.8
        val carbs = ((calories - protein * 4.0 - fat * 9.0) / 4.0).coerceAtLeast(0.0)
        return DailyGoals(calories, protein, fat, carbs.coerceAtLeast(1.0))
    }
}
