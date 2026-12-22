package pl.michakrzycha.app.data

/**
 * Embedded starter catalogue. Generic foods use representative values per 100 g;
 * packaged/retailer-specific nutrition must come from a verified label or Open Food Facts.
 * Import is idempotent and adds missing entries on upgrades without replacing user data.
 */
object FoodCatalogSeeder {
    private fun food(id: String, name: String, kcal: Double, protein: Double, fat: Double, carbs: Double, piece: Double? = null) =
        FoodProduct("seed-$id", name, kcal, protein, fat, carbs, piece)

    val starterProducts = listOf(
        food("egg", "Jajko całe (surowe)", 143.0, 12.6, 9.5, 0.7, 55.0),
        food("egg-boiled", "Jajko gotowane", 155.0, 12.6, 10.6, 1.1, 55.0),
        food("egg-fried-no-fat", "Jajko sadzone bez dodatku tłuszczu", 196.0, 13.6, 14.8, 0.8, 60.0),
        food("scrambled-eggs-no-fat", "Jajecznica bez dodatku tłuszczu", 149.0, 10.0, 11.0, 1.6),
        food("chicken", "Pierś z kurczaka (surowa)", 120.0, 22.5, 2.6, 0.0),
        food("chicken-boiled", "Pierś z kurczaka gotowana", 151.0, 29.0, 3.2, 0.0),
        food("chicken-pan-cooked", "Pierś z kurczaka smażona bez panierki (bez tłuszczu)", 165.0, 31.0, 3.6, 0.0),
        food("chicken-baked", "Pierś z kurczaka pieczona", 165.0, 31.0, 3.6, 0.0),
        food("rice", "Ryż biały (suchy)", 360.0, 7.0, 0.7, 78.0),
        food("quark", "Twaróg półtłusty", 133.0, 18.7, 4.7, 3.7),
        food("oats", "Płatki owsiane", 366.0, 13.5, 7.0, 58.0),
        food("banana", "Banan", 89.0, 1.1, 0.3, 22.8, 120.0),
        food("bread", "Chleb pełnoziarnisty", 247.0, 9.0, 3.5, 41.0, 35.0),
        food("skyr", "Skyr naturalny", 63.0, 11.0, 0.2, 4.0),
        food("whey", "Odżywka białkowa WPC", 400.0, 80.0, 6.0, 7.0),
        // Czyste WPC 80 bez aromatów i substancji słodzących — wartości orientacyjne.
        food("wpc80-natural-clean", "WPC 80 naturalne bez dodatków (czyste)", 400.0, 80.0, 6.0, 7.0),
        food("olive-oil", "Oliwa z oliwek", 884.0, 0.0, 100.0, 0.0),
        food("potato", "Ziemniaki gotowane", 87.0, 1.9, 0.1, 20.1),
        food("apple", "Jabłko", 52.0, 0.3, 0.2, 13.8, 180.0),
        FoodProduct("seed-milk", "Mleko 2%", 50.0, 3.4, 2.0, 4.8, nutritionBasis = NutritionBasis.MILLILITERS, densityGramsPerMl = 1.03),

        // Pieczywo i wypieki – wartości orientacyjne dla rodzaju produktu, nie konkretnej marki.
        food("kajzerka", "Bułka kajzerka pszenna", 286.0, 9.0, 3.5, 54.0, 55.0),
        food("bulka-pszenna", "Bułka pszenna zwykła", 275.0, 8.5, 2.5, 54.0, 60.0),
        food("bulka-grahamka", "Grahamka", 265.0, 9.0, 2.8, 49.0, 65.0),
        food("bulka-zytnia", "Bułka żytnia", 259.0, 8.5, 2.7, 48.0, 65.0),
        food("bulka-razowa", "Bułka razowa", 252.0, 9.0, 3.0, 46.0, 65.0),
        food("bulka-wieloziarnista", "Bułka wieloziarnista", 285.0, 10.0, 6.0, 45.0, 75.0),
        food("bulka-slonecznik", "Bułka ze słonecznikiem", 305.0, 10.0, 8.0, 45.0, 75.0),
        food("bulka-dynia", "Bułka z pestkami dyni", 300.0, 10.0, 7.0, 46.0, 75.0),
        food("bulka-orkisz", "Bułka orkiszowa", 275.0, 9.5, 3.5, 50.0, 70.0),
        food("bulka-maslana", "Bułka maślana", 330.0, 9.0, 7.5, 56.0, 60.0),
        food("bulka-mleczna", "Bułka mleczna", 315.0, 9.0, 6.0, 54.0, 55.0),
        food("bulka-hotdog", "Bułka do hot doga", 285.0, 8.5, 4.0, 53.0, 65.0),
        food("bulka-hamburger", "Bułka hamburgerowa", 290.0, 9.0, 5.0, 52.0, 75.0),
        food("bulka-tarta", "Bułka tarta", 350.0, 11.0, 2.0,  78.0),
        food("bagietka", "Bagietka pszenna", 274.0, 9.0, 1.5, 56.0),
        food("chleb-pszenny", "Chleb pszenny", 265.0, 8.5, 2.5, 52.0),
        food("chleb-zytni", "Chleb żytni", 259.0, 6.5, 1.2, 53.0),
        food("chleb-razowy", "Chleb razowy", 230.0, 8.0, 2.5, 43.0),
        food("chleb-graham", "Chleb graham", 245.0, 8.5, 2.5, 47.0),
        food("chleb-proteinowy", "Chleb wysokobiałkowy (typowy)", 265.0, 20.0, 10.0, 20.0),
        food("tortilla-pszenna", "Tortilla pszenna", 310.0, 8.0, 8.0, 50.0),
        food("pita", "Chlebek pita", 275.0, 9.0, 1.2, 56.0),
        food("croissant", "Rogal maślany croissant", 406.0, 8.2, 21.0, 45.0),
        food("drozdzowka", "Drożdżówka bez nadzienia", 330.0, 8.0, 7.0, 58.0),
        food("paczki", "Pączek z marmoladą", 340.0, 6.0, 14.0, 49.0),
        food("chleb-tostowy", "Chleb tostowy pszenny", 265.0, 9.0, 3.2, 49.0, 28.0),
        food("chal-ka", "Chałka drożdżowa", 333.0, 9.0, 7.0, 56.0, 45.0),
        food("obwarzanek", "Obwarzanek krakowski", 310.0, 10.0, 3.0, 59.0, 90.0),
        food("bulka-zapiekankowa", "Bułka do zapiekanek", 275.0, 8.5, 2.5, 54.0, 100.0),

        // Owoce świeże, mrożone i suszone.
        food("gruszka", "Gruszka", 57.0, 0.4, 0.1, 15.2, 170.0),
        food("pomarancza", "Pomarańcza", 47.0, 0.9, 0.1, 11.8, 180.0),
        food("mandarynka", "Mandarynka", 53.0, 0.8, 0.3, 13.3, 80.0),
        food("winogrona", "Winogrona", 69.0, 0.7, 0.2, 18.1),
        food("truskawki", "Truskawki", 32.0, 0.7, 0.3, 7.7),
        food("maliny", "Maliny", 52.0, 1.2, 0.7, 11.9),
        food("borowki", "Borówki amerykańskie", 57.0, 0.7, 0.3, 14.5),
        food("jagody", "Jagody leśne", 57.0, 0.7, 0.3, 14.5),
        food("wisnie", "Wiśnie", 50.0, 1.0, 0.3, 12.2),
        food("czereśnie", "Czereśnie", 63.0, 1.1, 0.2, 16.0),
        food("sliwka", "Śliwki", 46.0, 0.7, 0.3, 11.4),
        food("brzoskwinia", "Brzoskwinia", 39.0, 0.9, 0.3, 9.5),
        food("nektarynka", "Nektarynka", 44.0, 1.1, 0.3, 10.6),
        food("kiwi", "Kiwi", 61.0, 1.1, 0.5, 14.7),
        food("mango", "Mango", 60.0, 0.8, 0.4, 15.0),
        food("ananas", "Ananas świeży", 50.0, 0.5, 0.1, 13.1),
        food("arbuz", "Arbuz", 30.0, 0.6, 0.2, 7.6),
        food("melon", "Melon", 34.0, 0.8, 0.2, 8.2),
        food("grejpfrut", "Grejpfrut", 42.0, 0.8, 0.1, 10.7),
        food("awokado", "Awokado", 160.0, 2.0, 14.7, 8.5),
        food("cytryna", "Cytryna", 29.0, 1.1, 0.3, 9.3),
        food("granat", "Granat", 83.0, 1.7, 1.2, 18.7),
        food("porzeczki", "Porzeczki czarne", 63.0, 1.4, 0.4, 15.4),
        food("jezyny", "Jeżyny", 43.0, 1.4, 0.5, 9.6),
        food("zurawina", "Żurawina świeża", 46.0, 0.4, 0.1, 12.2),
        food("papaja", "Papaja", 43.0, 0.5, 0.3, 10.8),
        food("pomelo", "Pomelo", 38.0, 0.8, 0.0, 9.6),
        food("figi-suszone", "Figi suszone", 249.0, 3.3, 0.9, 63.9),
        food("daktyle", "Daktyle suszone", 282.0, 2.5, 0.4, 75.0),
        food("rodzynki", "Rodzynki", 299.0, 3.1, 0.5, 79.2),
        food("morele-suszone", "Morele suszone", 241.0, 3.4, 0.5, 62.6),
        food("banan-suszony", "Banan suszony", 346.0, 3.9, 1.8,  88.0),
        food("jablko-mrozone", "Jabłka mrożone bez dodatku cukru", 48.0, 0.3, 0.2, 12.5),
        food("truskawki-mrozone", "Truskawki mrożone bez dodatku cukru", 35.0, 0.8, 0.4, 7.0),
        food("jagody-mrozone", "Owoce jagodowe mrożone bez cukru", 45.0, 0.8, 0.4, 10.0),

        // Warzywa i strączki.
        food("pomidor", "Pomidor", 18.0, 0.9, 0.2, 3.9),
        food("ogorek", "Ogórek", 15.0, 0.7, 0.1, 3.6),
        food("papryka", "Papryka czerwona", 31.0, 1.0, 0.3, 6.0),
        food("marchew", "Marchew", 41.0, 0.9, 0.2, 9.6),
        food("brokul", "Brokuł", 34.0, 2.8, 0.4, 6.6),
        food("kalafior", "Kalafior", 25.0, 1.9, 0.3, 5.0),
        food("cukinia", "Cukinia", 17.0, 1.2, 0.3, 3.1),
        food("cebula", "Cebula", 40.0, 1.1, 0.1, 9.3),
        food("czosnek", "Czosnek", 149.0, 6.4, 0.5, 33.1),
        food("salata", "Sałata", 15.0, 1.4, 0.2, 2.9),
        food("szpinak", "Szpinak", 23.0, 2.9, 0.4, 3.6),
        food("pieczarki", "Pieczarki", 22.0, 3.1, 0.3, 3.3),
        food("kapusta", "Kapusta biała", 25.0, 1.3, 0.1, 5.8),
        food("burak", "Burak gotowany", 44.0, 1.7, 0.2, 10.0),
        food("kukurydza", "Kukurydza gotowana", 96.0, 3.4, 1.5, 21.0),
        food("groszek", "Groszek zielony", 81.0, 5.4, 0.4, 14.5),
        food("fasola", "Fasola biała gotowana", 139.0, 9.7, 0.5, 25.1),
        food("ciecierzyca", "Ciecierzyca gotowana", 164.0, 8.9, 2.6, 27.4),
        food("soczewica", "Soczewica gotowana", 116.0, 9.0, 0.4, 20.1),

        // Nabiał i podstawowe produkty.
        food("jogurt-naturalny", "Jogurt naturalny 2%", 60.0, 4.3, 2.0, 6.2),
        food("jogurt-grecki", "Jogurt grecki naturalny", 97.0, 9.0, 5.0, 3.9),
        food("kefir", "Kefir naturalny 2%", 51.0, 3.4, 2.0, 4.7),
        food("maslanka", "Maślanka naturalna", 45.0, 3.4, 1.5, 4.8),
        food("serek-wiejski", "Serek wiejski", 97.0, 11.0, 5.0, 2.5),
        // Podstawowe dodatki używane przez lokalne podpowiedzi dań.
        food("maka-pszenna", "Mąka pszenna", 364.0, 10.3, 1.0, 76.0),
        food("sol-kuchenna", "Sól kuchenna", 0.0, 0.0, 0.0, 0.0),
        food("pieprz-czarny", "Pieprz czarny mielony", 251.0, 10.4, 3.3, 64.0),
        food("papryka-slodka", "Papryka słodka mielona", 282.0, 14.1, 12.9, 54.0),
        food("koperek", "Koperek świeży", 43.0, 3.5, 1.1, 7.0),
        food("olej-rzepakowy", "Olej rzepakowy", 884.0, 0.0, 100.0, 0.0),
        food("surowka-warzywna", "Surówka warzywna bez sosu", 35.0, 1.2, 0.2, 7.0),
        food("mozzarella", "Mozzarella", 280.0, 18.0, 21.0, 2.0),
        food("gouda", "Ser żółty typu Gouda", 356.0, 25.0, 27.0, 2.2),
        food("maslo", "Masło 82%", 744.0, 0.7, 82.0, 0.7),
        FoodProduct("seed-coffee-black", "Kawa czarna bez dodatków", 1.0, 0.1, 0.0, 0.0, nutritionBasis = NutritionBasis.MILLILITERS, densityGramsPerMl = 1.0),
        food("smietana-18", "Śmietana 18%", 184.0, 2.6, 18.0, 3.6),
        food("tofu", "Tofu naturalne", 144.0, 17.0, 9.0, 2.8),
        food("losos", "Łosoś świeży", 208.0, 20.0, 13.0, 0.0),
        food("tunczyk", "Tuńczyk w sosie własnym (odsączony)", 116.0, 26.0, 1.0, 0.0),
        food("wolowina", "Wołowina chuda (surowa)", 137.0, 21.0, 5.0, 0.0),
        food("indyk", "Pierś z indyka (surowa)",  110.0, 23.0, 1.5, 0.0),
        food("wieprzowina", "Schab wieprzowy (surowy)", 143.0, 21.0, 6.0, 0.0),
        food("makaron", "Makaron pszenny (suchy)",  371.0, 13.0, 1.5, 72.0),
        food("kasza-gryczana", "Kasza gryczana (sucha)", 343.0, 13.3, 3.4, 71.5),
        food("kasza-jaglana", "Kasza jaglana (sucha)", 378.0, 11.0, 4.2, 72.9),
        food("bulgur", "Kasza bulgur (sucha)", 342.0, 12.3, 1.3, 75.9),
        food("quinoa", "Komosa ryżowa (sucha)", 368.0, 14.1, 6.1, 64.2),
        food("orzechy-wloskie", "Orzechy włoskie", 654.0, 15.2, 65.2, 13.7),
        food("migdal", "Migdały", 579.0, 21.2, 49.9, 21.6),
        food("szynka-drobiowa", "Szynka z piersi kurczaka", 105.0, 20.0, 2.0, 1.0),
        food("szynka-wieprzowa", "Szynka wieprzowa gotowana", 145.0, 18.0, 8.0, 1.0),
        food("twarog-chudy", "Twaróg chudy", 99.0, 19.8, 0.5, 3.5),
        food("platki-kukurydziane", "Płatki kukurydziane", 370.0, 7.0, 0.8, 84.0),
        food("maslo-orzechowe", "Masło orzechowe 100%", 588.0, 25.0, 50.0, 20.0)
    )

    fun seedIfEmpty(database: FoodDatabaseHelper) {
        // Idempotent bulk import also upgrades existing installations with new built-in foods.
        database.importProducts(starterProducts, updateExisting = false)
        seedPersonalMealTemplates(database)
    }

    /**
     * Adds the user's everyday meals only to a brand-new template library.
     * Ingredient weights are practical estimates; cooking fat and coating are included explicitly.
     */
    private fun seedPersonalMealTemplates(database: FoodDatabaseHelper) {
        val existingNames = database.getMealTemplates().mapTo(mutableSetOf()) { it.name }
        val products = database.getAllProducts().associateBy { it.name }
        fun save(name: String, meal: MealType, ingredients: List<Pair<String, Double>>) {
            if (name in existingNames) return
            val selected = ingredients.mapNotNull { (productName, amount) ->
                products[productName]?.let { product ->
                    FoodEntry(java.util.UUID.randomUUID().toString(), product, amount, meal)
                }
            }
            if (selected.size == ingredients.size && selected.isNotEmpty()) {
                if (database.saveMealTemplate(name, meal, selected)) existingNames.add(name)
            }
        }

        // 4 eggs (55 g each), 10 g butter and one dry 35 g bread slice.
        save("Jajecznica + kromka", MealType.BREAKFAST, listOf(
            "Jajko całe (surowe)" to 220.0, "Masło 82%" to 10.0, "Chleb pszenny" to 35.0
        ))
        // Two eggs fried in 10 g butter.
        save("2 jajka sadzone", MealType.BREAKFAST, listOf(
            "Jajko całe (surowe)" to 110.0, "Masło 82%" to 10.0
        ))
        // One 60 g roll, two cheese and ham slices, vegetables and 10 g butter.
        save("Bułka z serem i szynką", MealType.BREAKFAST, listOf(
            "Bułka pszenna zwykła" to 60.0, "Ser żółty typu Gouda" to 40.0,
            "Szynka wieprzowa gotowana" to 40.0, "Pomidor" to 30.0,
            "Papryka czerwona" to 20.0, "Ogórek" to 30.0, "Masło 82%" to 10.0
        ))
        // Breaded chicken: 180 g raw fillet, egg 30 g, breadcrumbs 20 g, flour 10 g,
        // 15 g butter for frying, 250 g boiled potatoes and a simple cucumber salad.
        save("Kurczak panierowany + mizeria", MealType.LUNCH, listOf(
            "Pierś z kurczaka (surowa)" to 180.0, "Jajko całe (surowe)" to 30.0,
            "Bułka tarta" to 20.0, "Mąka pszenna" to 10.0, "Masło 82%" to 30.0,
            "Ziemniaki gotowane" to 250.0, "Ogórek" to 150.0, "Śmietana 18%" to 30.0
        ))
        save("Kurczak panierowany + buraczki", MealType.LUNCH, listOf(
            "Pierś z kurczaka (surowa)" to 180.0, "Jajko całe (surowe)" to 30.0,
            "Bułka tarta" to 20.0, "Mąka pszenna" to 10.0, "Masło 82%" to 15.0,
            "Ziemniaki gotowane" to 250.0, "Burak gotowany" to 150.0
        ))

        // Separate one-tap portions; users can edit the amount before adding if needed.
        save("Białko WPC 80", MealType.SNACK, listOf("WPC 80 naturalne bez dodatków (czyste)" to 30.0))
        save("Kawa czarna", MealType.SNACK, listOf("Kawa czarna bez dodatków" to 200.0))
        save("Mleko 2%", MealType.SNACK, listOf("Mleko 2%" to 100.0))
        save("Jogurt naturalny", MealType.SNACK, listOf("Jogurt naturalny 2%" to 150.0))
        save("Kefir", MealType.SNACK, listOf("Kefir naturalny 2%" to 250.0))
        save("Serek wiejski", MealType.SNACK, listOf("Serek wiejski" to 200.0))
    }

    private fun driedBananaCarbs() = 88.0
    private fun turkeyKcal() = 110.0
    private fun pastaKcal() = 371.0
}
