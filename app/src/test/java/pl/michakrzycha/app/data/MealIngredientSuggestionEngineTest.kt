package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealIngredientSuggestionEngineTest {
    @Test
    fun suggestsRealisticEditableSandwichIngredients() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("KANAPKĘ")
        assertEquals(listOf("Chleb", "Masło", "Szynka", "Ser żółty", "Pomidor"), ingredients.map { it.ingredientName })
        assertEquals(5.0, ingredients.first { it.ingredientName == "Masło" }.amountGrams, 0.0)
        assertEquals(20.0, ingredients.first { it.ingredientName == "Szynka" }.amountGrams, 0.0)
    }

    @Test
    fun filledRollContainsTwoSlicesOfEachToppingAndLocalCatalogProducts() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("bułka z serem i szynką")
        assertEquals(7, ingredients.size)
        assertEquals(60.0, ingredients.first { it.ingredientName == "Bułka pszenna zwykła" }.amountGrams, 0.0)
        assertEquals(40.0, ingredients.first { it.ingredientName == "Szynka wieprzowa gotowana" }.amountGrams, 0.0)
        assertEquals(40.0, ingredients.first { it.ingredientName == "Ser żółty typu Gouda" }.amountGrams, 0.0)
        val catalog = FoodCatalogSeeder.starterProducts
        ingredients.forEach { ingredient ->
            assertTrue("Brak produktu: ${ingredient.ingredientName}", catalog.any { product ->
                MealIngredientSuggestionEngine.matchesIngredientProduct(ingredient.ingredientName, product.name)
            })
        }
    }

    @Test
    fun breadedChickenUsesSmallSeparateBreadingAmounts() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("filet panierowany")
        assertEquals(25.0, ingredients.first { it.ingredientName == "Bułka tarta" }.amountGrams, 0.0)
        assertEquals(10.0, ingredients.first { it.ingredientName == "Mąka pszenna" }.amountGrams, 0.0)
        assertEquals(30.0, ingredients.first { it.ingredientName == "Masło" }.amountGrams, 0.0)
        assertEquals(150.0, ingredients.first { it.ingredientName == "Pierś z kurczaka smażona bez panierki (bez tłuszczu)" }.amountGrams, 0.0)
    }

    @Test
    fun chickenWithoutBreadingUsesButterAndSeasonings() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("filet z kurczaka")
        assertEquals(150.0, ingredients.first { it.ingredientName == "Pierś z kurczaka smażona bez panierki (bez tłuszczu)" }.amountGrams, 0.0)
        assertEquals(30.0, ingredients.first { it.ingredientName == "Masło" }.amountGrams, 0.0)
        assertTrue(ingredients.any { it.ingredientName == "Papryka słodka" })
        assertTrue(ingredients.none { it.ingredientName == "Bułka tarta" || it.ingredientName == "Jajko" })
    }

    @Test
    fun potatoMealAndMizeriaHaveDistinctIngredientSets() {
        assertTrue(MealIngredientSuggestionEngine.editableIngredients("ziemniaki z mięsem").any { it.ingredientName == "Surówka" })
        val mizeria = MealIngredientSuggestionEngine.editableIngredients("mizeria")
        assertEquals(150.0, mizeria.first { it.ingredientName == "Ogórek" }.amountGrams, 0.0)
        assertEquals(30.0, mizeria.first { it.ingredientName == "Śmietana" }.amountGrams, 0.0)
    }

    @Test
    fun potatoMealsOfferExplicitChickenAndPorkVariants() {
        val chicken = MealIngredientSuggestionEngine.editableIngredients("kurczak z ziemniakami")
        assertEquals(135.0, chicken.first { it.ingredientName == "Pierś z kurczaka smażona bez panierki (bez tłuszczu)" }.amountGrams, 0.0)
        assertTrue(chicken.any { it.ingredientName == "Surówka" })
        val pork = MealIngredientSuggestionEngine.editableIngredients("schab z ziemniakami")
        assertEquals(160.0, pork.first { it.ingredientName == "Schab wieprzowy surowy" }.amountGrams, 0.0)
    }

    @Test
    fun newPotatoMealTemplatesResolveEveryIngredientFromOfflineCatalog() {
        val catalog = FoodCatalogSeeder.starterProducts
        listOf("kurczak z ziemniakami", "schab z ziemniakami").forEach { dish ->
            val ingredients = MealIngredientSuggestionEngine.editableIngredients(dish)
            assertTrue("$dish powinno mieć komplet składników", ingredients.isNotEmpty())
            ingredients.forEach { ingredient ->
                assertTrue(
                    "$dish: brak lokalnego produktu dla ${ingredient.ingredientName}",
                    catalog.any { product ->
                        MealIngredientSuggestionEngine.matchesIngredientProduct(ingredient.ingredientName, product.name)
                    }
                )
            }
        }
    }

    @Test
    fun riceAndPastaChickenMealsHaveDistinctEditableRawWeights() {
        val rice = MealIngredientSuggestionEngine.editableIngredients("ryż z kurczakiem")
        assertEquals(75.0, rice.first { it.ingredientName == "Ryż" }.amountGrams, 0.0)
        assertEquals(135.0, rice.first { it.ingredientName == "Pierś z kurczaka smażona bez panierki (bez tłuszczu)" }.amountGrams, 0.0)
        val pasta = MealIngredientSuggestionEngine.editableIngredients("makaron z kurczakiem")
        assertEquals(80.0, pasta.first { it.ingredientName == "Makaron" }.amountGrams, 0.0)
        assertEquals(135.0, pasta.first { it.ingredientName == "Pierś z kurczaka smażona bez panierki (bez tłuszczu)" }.amountGrams, 0.0)
    }

    @Test
    fun riceAndPastaChickenSuggestionsResolveToEmbeddedFoods() {
        val catalog = FoodCatalogSeeder.starterProducts
        listOf("ryż z kurczakiem", "makaron z kurczakiem").forEach { dish ->
            MealIngredientSuggestionEngine.editableIngredients(dish).forEach { ingredient ->
                assertTrue(
                    "$dish: brak produktu dla ${ingredient.ingredientName}",
                    catalog.any { product ->
                        MealIngredientSuggestionEngine.matchesIngredientProduct(ingredient.ingredientName, product.name)
                    }
                )
            }
        }
    }

    @Test
    fun commonSeasoningAndSideDishNamesHaveSafeSearchAliases() {
        assertTrue(MealIngredientSuggestionEngine.matchesIngredientProduct("Papryka słodka", "Papryka słodka mielona"))
        assertTrue(MealIngredientSuggestionEngine.matchesIngredientProduct("Surówka", "Surówka warzywna bez sosu"))
        assertTrue(!MealIngredientSuggestionEngine.matchesIngredientProduct("Olej rzepakowy", "Olej silnikowy"))
    }

    @Test
    fun oatmealWithBananaAndSkyrHasPracticalBreakfastPortions() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("owsianka z bananem")
        assertEquals(50.0, ingredients.first { it.ingredientName == "Płatki owsiane" }.amountGrams, 0.0)
        assertEquals(150.0, ingredients.first { it.ingredientName == "Mleko 2%" }.amountGrams, 0.0)
        assertEquals(60.0, ingredients.first { it.ingredientName == "Banan" }.amountGrams, 0.0)
        assertEquals(100.0, ingredients.first { it.ingredientName == "Skyr naturalny" }.amountGrams, 0.0)
    }

    @Test
    fun quarkBananaBowlHasEditableProteinAndFruitAmounts() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("twaróg z bananem")
        assertEquals(150.0, ingredients.first { it.ingredientName == "Twaróg półtłusty" }.amountGrams, 0.0)
        assertEquals(80.0, ingredients.first { it.ingredientName == "Banan" }.amountGrams, 0.0)
        assertEquals(50.0, ingredients.first { it.ingredientName == "Jogurt naturalny 2%" }.amountGrams, 0.0)
    }

    @Test
    fun newBreakfastSuggestionsResolveEveryIngredientFromOfflineCatalog() {
        val catalog = FoodCatalogSeeder.starterProducts
        listOf("owsianka z bananem", "twaróg z bananem").forEach { dish ->
            val ingredients = MealIngredientSuggestionEngine.editableIngredients(dish)
            assertTrue("$dish powinno mieć komplet składników", ingredients.isNotEmpty())
            ingredients.forEach { ingredient ->
                assertTrue(
                    "$dish: brak lokalnego produktu dla ${ingredient.ingredientName}",
                    catalog.any { product ->
                        MealIngredientSuggestionEngine.matchesIngredientProduct(ingredient.ingredientName, product.name)
                    }
                )
            }
        }
    }

    @Test
    fun breadedChickenPhraseSelectsBreadedVariantExplicitly() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("filet z kurczaka w panierce")
        assertTrue(ingredients.any { it.ingredientName == "Bułka tarta" })
        assertTrue(ingredients.any { it.ingredientName == "Jajko" })
        assertTrue(ingredients.none { it.ingredientName == "Papryka słodka" })
    }

    @Test
    fun scrambledEggsSuggestionUsesFourEggsButterAndDryBread() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("jajecznica z 4 jaj")
        assertEquals(220.0, ingredients.first { it.ingredientName == "Jajko całe (surowe)" }.amountGrams, 0.0)
        assertEquals(10.0, ingredients.first { it.ingredientName == "Masło 82%" }.amountGrams, 0.0)
        assertEquals(35.0, ingredients.first { it.ingredientName == "Chleb pszenny" }.amountGrams, 0.0)
        assertEquals(3, ingredients.size)
    }

    @Test
    fun tunaSaladUsesDrainedFishAndMeasuredVegetables() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("sałatka z tuńczykiem")
        assertEquals(100.0, ingredients.first { it.ingredientName == "Tuńczyk w sosie własnym" }.amountGrams, 0.0)
        assertEquals(80.0, ingredients.first { it.ingredientName == "Pomidor" }.amountGrams, 0.0)
        assertEquals(5.0, ingredients.first { it.ingredientName == "Oliwa z oliwek" }.amountGrams, 0.0)
    }

    @Test
    fun cottageCheeseSandwichUsesExistingOfflineDairyAndBread() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("kanapka z serkiem wiejskim")
        assertEquals(100.0, ingredients.first { it.ingredientName == "Serek wiejski" }.amountGrams, 0.0)
        assertEquals(70.0, ingredients.first { it.ingredientName == "Chleb" }.amountGrams, 0.0)
    }

    @Test
    fun newEverydayMealsResolveAllIngredientsInOfflineCatalog() {
        val catalog = FoodCatalogSeeder.starterProducts
        listOf("jajecznica", "sałatka z tuńczykiem", "kanapka z serkiem wiejskim").forEach { dish ->
            val ingredients = MealIngredientSuggestionEngine.editableIngredients(dish)
            assertTrue("$dish powinno mieć komplet składników", ingredients.isNotEmpty())
            ingredients.forEach { ingredient ->
                assertTrue(
                    "$dish: brak lokalnego produktu dla ${ingredient.ingredientName}",
                    catalog.any { product ->
                        MealIngredientSuggestionEngine.matchesIngredientProduct(ingredient.ingredientName, product.name)
                    }
                )
            }
        }
    }

    @Test
    fun friedEggsOnButterSuggestTwoEggsAndSeparateButter() {
        val ingredients = MealIngredientSuggestionEngine.editableIngredients("jajka sadzone na maśle")
        assertEquals(2, ingredients.size)
        assertEquals(110.0, ingredients.first { it.ingredientName == "Jajko całe (surowe)" }.amountGrams, 0.0)
        assertEquals(10.0, ingredients.first { it.ingredientName == "Masło 82%" }.amountGrams, 0.0)
        assertEquals("smażenie", ingredients.first { it.ingredientName == "Masło 82%" }.role)
    }

    @Test
    fun servingMultiplierScalesAllIngredientsWithoutMutatingBaseTemplate() {
        val doubled = MealIngredientSuggestionEngine.scaledIngredients("Kanapka", 2)
        assertEquals(140.0, doubled.first { it.ingredientName == "Chleb" }.amountGrams, 0.0)
        assertEquals(10.0, doubled.first { it.ingredientName == "Masło" }.amountGrams, 0.0)
        assertEquals(70.0, MealIngredientSuggestionEngine.editableIngredients("Kanapka").first().amountGrams, 0.0)
    }

    @Test
    fun servingMultiplierIsBoundedAndIngredientAliasesAreAvailable() {
        assertEquals(20, MealIngredientSuggestionEngine.scaledIngredients("Kanapka", 99)
            .first { it.ingredientName == "Chleb" }.amountGrams.toInt() / 70)
        assertEquals(listOf("piers z kurczaka", "filet z kurczaka"),
            MealIngredientSuggestionEngine.searchTermsForIngredient("Pierś z kurczaka"))
        assertEquals(listOf("bulka tarta", "tarta bulka"),
            MealIngredientSuggestionEngine.searchTermsForIngredient("Bułka tarta"))
    }

    @Test
    fun ingredientProductMatchingAcceptsAliasesButRejectsUnrelatedProducts() {
        assertTrue(MealIngredientSuggestionEngine.matchesIngredientProduct("Pierś z kurczaka", "Filet z kurczaka świeży"))
        assertTrue(MealIngredientSuggestionEngine.matchesIngredientProduct("Ser żółty", "Ser Gouda plastry"))
        assertTrue(!MealIngredientSuggestionEngine.matchesIngredientProduct("Masło", "Margaryna do pieczenia"))
        assertTrue(!MealIngredientSuggestionEngine.matchesIngredientProduct("Jajko", "Jogurt naturalny"))
    }

    @Test
    fun quickAccessShowsOnlyTheDishesRequestedForTheMainMealBuilder() {
        val titles = MealIngredientSuggestionEngine.quickAccessTemplates.map { it.title }
        assertEquals(
            listOf(
                "Kanapka",
                "Tosty z serem",
                "Bułka z serem, szynką i warzywami",
                "Filet z kurczaka w panierce na maśle",
                "Filet z kurczaka bez panierki na maśle",
                "Ziemniaki z kurczakiem",
                "Ziemniaki ze schabem",
                "Ryż z kurczakiem",
                "Makaron z kurczakiem",
                "Jajecznica na maśle",
                "Sałatka z tuńczykiem",
                "Kanapka z serkiem wiejskim",
                "Jajko sadzone na maśle"
            ),
            titles
        )
        assertTrue(MealIngredientSuggestionEngine.suggestForDish("mizeria") != null)
    }

    @Test
    fun unknownDishDoesNotInventIngredientsAndReturnedValuesAreIndependent() {
        assertNull(MealIngredientSuggestionEngine.suggestForDish("nieznane danie"))
        val first = MealIngredientSuggestionEngine.editableIngredients("kanapka").toMutableList()
        first[0] = first[0].copy(amountGrams = 1.0)
        assertEquals(70.0, MealIngredientSuggestionEngine.editableIngredients("kanapka").first().amountGrams, 0.0)
    }
    @Test
    fun plainButterDoesNotMatchPeanutButterAndChickenDoesNotMatchSauce() {
        assertTrue(!MealIngredientSuggestionEngine.matchesIngredientProduct("Masło", "Masło orzechowe kremowe"))
        assertTrue(!MealIngredientSuggestionEngine.matchesIngredientProduct("Pierś z kurczaka", "Kostka bulionowa drobiowa"))
        assertTrue(MealIngredientSuggestionEngine.matchesIngredientProduct("Masło", "Masło ekstra 82%"))
    }

    @Test
    fun dairyAndProteinIngredientsExposeUsefulCatalogSearchAliases() {
        assertTrue(MealIngredientSuggestionEngine.searchTermsForIngredient("Serek wiejski").contains("twarozek ziarnisty"))
        assertTrue(MealIngredientSuggestionEngine.searchTermsForIngredient("Jogurt naturalny").contains("jogurt naturalny"))
        assertTrue(MealIngredientSuggestionEngine.searchTermsForIngredient("Maślanka").contains("maslanka naturalna"))
        assertTrue(MealIngredientSuggestionEngine.searchTermsForIngredient("Białko WPC 80").contains("wpc 80"))
    }

}
