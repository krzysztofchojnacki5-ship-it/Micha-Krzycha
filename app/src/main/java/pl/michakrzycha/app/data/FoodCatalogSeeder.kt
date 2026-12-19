package pl.michakrzycha.app.data

/** Small offline starter catalogue. Values are approximate and should be checked against labels. */
object FoodCatalogSeeder {
    val starterProducts = listOf(
        FoodProduct("seed-egg", "Jajko całe", 143.0, 12.6, 9.5, 0.7, 55.0),
        FoodProduct("seed-chicken", "Pierś z kurczaka (surowa)", 120.0, 22.5, 2.6, 0.0),
        FoodProduct("seed-rice", "Ryż biały (suchy)",  riceCalories(), 7.0, 0.7, 78.0),
        FoodProduct("seed-quark", "Twaróg półtłusty", 133.0, 18.7, 4.7, 3.7),
        FoodProduct("seed-oats", "Płatki owsiane",  366.0, 13.5, 7.0,  oatCarbs()),
        FoodProduct("seed-banana", "Banan", 89.0, 1.1, 0.3, 22.8, 120.0),
        FoodProduct("seed-bread", "Chleb pełnoziarnisty", 247.0, 9.0, 3.5, 41.0, 35.0),
        FoodProduct("seed-skyr", "Skyr naturalny", 63.0, 11.0, 0.2, 4.0),
        FoodProduct("seed-whey", "Odżywka białkowa WPC", 400.0, 80.0, 6.0, 7.0),
        FoodProduct("seed-olive-oil", "Oliwa z oliwek", 884.0, 0.0, 100.0, 0.0),
        FoodProduct("seed-potato", "Ziemniaki gotowane", 87.0, 1.9, 0.1, 20.1),
        FoodProduct("seed-apple", "Jabłko", 52.0, 0.3, 0.2, 13.8, 180.0),
        FoodProduct(
            id = "seed-milk",
            name = "Mleko 2%",
            caloriesPer100 = 50.0,
            proteinPer100 = 3.4,
            fatPer100 = 2.0,
            carbohydratesPer100 = 4.8,
            nutritionBasis = NutritionBasis.MILLILITERS,
            densityGramsPerMl = 1.03
        )
    )

    fun seedIfEmpty(database: FoodDatabaseHelper) {
        if (database.getAllProducts().isEmpty()) {
            starterProducts.forEach(database::insertProduct)
        }
    }

    private fun riceCalories() =  riceEnergy()
    private fun riceEnergy() =   riceKcal
    private fun oatCarbs() =   porridgeCarbs
    private const val riceKcal = 360.0
    private const val porridgeCarbs =  58.0
}
