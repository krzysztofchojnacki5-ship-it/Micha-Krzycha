package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FoodProductSearchRankingTest {
    private fun product(id: String, name: String) = FoodProduct(
        id = id, name = name, caloriesPer100 = 100.0,
        proteinPer100 = 5.0, fatPer100 = 3.0, carbohydratesPer100 = 10.0
    )

    @Test
    fun exactNameRanksAheadOfPartialMatches() {
        val exact = product("1", "Jogurt naturalny")
        val partial = product("2", "Jogurt naturalny pitny")
        val unrelated = product("3", "Deser mleczny")
        assertEquals(listOf(exact, partial),
            FoodProductSearchRanking.rank(listOf(unrelated, partial, exact), "jogurt naturalny"))
    }

    @Test
    fun rankingIgnoresPolishDiacriticsAndCase() {
        assertEquals("zolty ser", FoodProductSearchRanking.normalize("  ŻÓŁTY   SER "))
    }

    @Test
    fun duplicateIdsAreRemovedWithoutChangingStableOrder() {
        val first = product("1", "Banan")
        val duplicate = product("1", "Banan inny")
        val second = product("2", "Banan suszony")
        val result = FoodProductSearchRanking.rank(listOf(first, duplicate, second), "banan")
        assertEquals(2, result.size)
        assertNotEquals("Banan inny", result.first().name)
    }

    @Test
    fun duplicateBarcodesAndEquivalentNamesAreCollapsed() {
        val barcodeA = FoodProduct("a", "Jogurt", 60.0, 4.0, 2.0, 6.0, barcode = "5901234123457")
        val barcodeB = FoodProduct("b", "Jogurt naturalny", 61.0, 4.1, 2.0, 6.1, barcode = "5901234123457")
        val nameA = product("c", "Zółty ser")
        val nameB = product("d", "Zolty   ser")
        val result = FoodProductSearchRanking.rank(listOf(barcodeA, barcodeB, nameA, nameB), "jogurt zolty")
        assertEquals(2, result.size)
    }

    @Test
    fun differentBarcodesKeepSameNameBrandAndRetailerVariants() {
        val small = FoodProduct(
            "small", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0,
            barcode = "5901234123457", brand = "Pilos", stores = "Lidl"
        )
        val large = FoodProduct(
            "large", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0,
            barcode = "5901234123464", brand = "Pilos", stores = "Lidl"
        )
        assertEquals(2, FoodProductSearchRanking.rank(listOf(small, large), "jogurt").size)
    }

    @Test
    fun sameBarcodeStillCollapsesDuplicateProviderRecords() {
        val first = FoodProduct("first", "Jogurt", 60.0, 4.0, 2.0, 6.0, barcode = "5901234123457")
        val duplicate = FoodProduct("duplicate", "Jogurt naturalny", 61.0, 4.1, 2.1, 6.1, barcode = "5901234123457")
        assertEquals(1, FoodProductSearchRanking.rank(listOf(first, duplicate), "jogurt").size)
    }

    @Test
    fun richerNutritionProfileWinsWhenRelevanceIsEqual() {
        val sparse = product("sparse", "Jogurt naturalny")
        val rich = FoodProduct(
            id = "rich", name = "Jogurt naturalny", caloriesPer100 = 60.0,
            proteinPer100 = 4.0, fatPer100 = 2.0, carbohydratesPer100 = 6.0,
            barcode = "5901234123457",
            nutrientProfile = FoodNutrientProfile(fiberGrams = 0.0, sugarsGrams = 5.0, calciumMg = 120.0)
        )
        assertEquals("rich", FoodProductSearchRanking.rank(listOf(sparse, rich), "jogurt").first().id)
    }

    @Test
    fun polishLStrokeIsNormalizedForSearch() {
        assertEquals(
            FoodProductSearchRanking.normalize("Łosoś wędzony"),
            FoodProductSearchRanking.normalize("Losos wedzony")
        )
    }


    @Test
    fun brandAndRetailerMetadataAreSearchable() {
        val product = FoodProduct(
            id = "pilos-yogurt", name = "Jogurt naturalny", caloriesPer100 = 60.0,
            proteinPer100 = 4.0, fatPer100 = 2.0, carbohydratesPer100 = 6.0,
            brand = "Pilos", stores = "Lidl"
        )
        assertEquals(listOf(product), FoodProductSearchRanking.rank(listOf(product), "Pilos"))
        assertEquals(listOf(product), FoodProductSearchRanking.rank(listOf(product), "Lidl"))
    }

    @Test
    fun exactBrandOrRetailerMatchRanksAboveIncidentalNameSubstring() {
        val incidental = FoodProduct("incidental", "Pilosowy deser", 100.0, 5.0, 3.0, 10.0)
        val brandMatch = FoodProduct("brand", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0, brand = "Pilos")
        assertEquals("brand", FoodProductSearchRanking.rank(listOf(incidental, brandMatch), "Pilos").first().id)

        val retailerMatch = FoodProduct("retailer", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0, stores = "Lidl")
        assertEquals("retailer", FoodProductSearchRanking.rank(listOf(incidental, retailerMatch), "Lidl").first().id)
    }

    @Test
    fun multiWordQueriesMatchProductTokensRegardlessOfOrder() {
        val product = FoodProduct("p", "Jogurt naturalny wysokobiałkowy", 65.0, 10.0, 1.0, 4.0)
        assertEquals(listOf(product), FoodProductSearchRanking.rank(listOf(product), "wysokobiałkowy jogurt"))
    }

    @Test
    fun retailerVariantsWithSameNameAndDifferentBrandsAreNotCollapsed() {
        val lidl = FoodProduct("lidl", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0, brand = "Pilos", stores = "Lidl")
        val biedronka = FoodProduct("biedronka", "Jogurt naturalny", 61.0, 4.1, 2.1, 6.1, brand = "Mleczna Dolina", stores = "Biedronka")
        assertEquals(2, FoodProductSearchRanking.rank(listOf(lidl, biedronka), "jogurt").size)
    }

    @Test
    fun exactBarcodeQueryRanksMatchingProductFirst() {
        val wrong = FoodProduct("wrong", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0, barcode = "5901234123457")
        val match = FoodProduct("match", "Napój owocowy", 45.0, 0.2, 0.1, 11.0, barcode = "4006381333931")
        val results = FoodProductSearchRanking.rank(listOf(wrong, match), "4006381333931")
        assertEquals(listOf(match), results)
        assertEquals("match", results.first().id)
        assertEquals(
            emptyList<FoodProduct>(),
            FoodProductSearchRanking.rank(listOf(wrong), "4006381333931")
        )
    }

    @Test
    fun resultLimitIsAppliedAndClamped() {
        val products = (1..12).map { product("id-$it", "Produkt $it") }
        assertEquals(5, FoodProductSearchRanking.rank(products, "produkt", 5).size)
        assertEquals(1, FoodProductSearchRanking.rank(products, "produkt", 0).size)
    }

    @Test
    fun rankingSupportsLargeOfflineCataloguesBeyondOneHundredResults() {
        val products = (1..150).map { product("bulk-$it", "Banan produkt $it") }
        assertEquals(150, FoodProductSearchRanking.rank(products, "banan", 500).size)
    }

    @Test
    fun unrelatedCandidatesAreNotPresentedAsMatches() {
        val candidates = listOf(product("1", "Mleko"), product("2", "Chleb"))
        assertEquals(emptyList<FoodProduct>(), FoodProductSearchRanking.rank(candidates, "awokado"))
    }

    @Test
    fun unrelatedProductsKeepTheirInputOrder() {
        val first = product("1", "Produkt mleko")
        val second = product("2", "Produkt chleb")
        assertEquals(listOf(first, second),
            FoodProductSearchRanking.rank(listOf(first, second), "produkt"))
    }

    @Test
    fun multiplePartialWordPrefixesAreMatchedAndRankedByCoverage() {
        val complete = product("complete", "Jogurt naturalny wysokobiałkowy")
        val partial = product("partial", "Jogurt deserowy")
        assertEquals(
            listOf(complete, partial),
            FoodProductSearchRanking.rank(listOf(partial, complete), "jog nat")
        )
    }

    @Test
    fun productNameMatchOutranksTheSameWordsFoundOnlyInMetadata() {
        val nameMatch = FoodProduct("name", "Pilos jogurt naturalny", 60.0, 4.0, 2.0, 6.0)
        val metadataMatch = FoodProduct(
            "metadata", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0, brand = "Pilos"
        )
        assertEquals(
            "name",
            FoodProductSearchRanking.rank(listOf(metadataMatch, nameMatch), "pilos jogurt").first().id
        )
    }

    @Test
    fun partialBrandAndRetailerTokensRemainSearchableTogether() {
        val product = FoodProduct(
            "store-product", "Jogurt naturalny", 60.0, 4.0, 2.0, 6.0,
            brand = "Mleczna Dolina", stores = "Biedronka"
        )
        assertEquals(
            listOf(product),
            FoodProductSearchRanking.rank(listOf(product), "mle dol")
        )
    }

    @Test
    fun singleCharacterTokensDoNotCreateBroadPrefixMatches() {
        val candidates = listOf(product("1", "Jogurt naturalny"), product("2", "Jabłko"))
        assertEquals(
            emptyList<FoodProduct>(),
            FoodProductSearchRanking.rank(candidates, "x")
        )
    }

    @Test
    fun barcodeLookupIgnoresCommonSeparatorsInScannedOrTypedCode() {
        val match = FoodProduct("match", "Napój", 45.0, 0.2, 0.1, 11.0, barcode = "4006381333931")
        val unrelated = product("other", "Napój 4006381333931")
        assertEquals(listOf(match), FoodProductSearchRanking.rank(listOf(unrelated, match), "400 638 133 3931"))
        assertEquals(listOf(match), FoodProductSearchRanking.rank(listOf(unrelated, match), "400-638-133-3931"))
    }
}
