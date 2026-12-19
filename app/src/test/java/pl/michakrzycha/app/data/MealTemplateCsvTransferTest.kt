package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MealTemplateCsvTransferTest {
    @Test
    fun exportAndParsePreservesTemplateItemsAndNutritionBasis() {
        val product = FoodProduct(
            id = "food-1",
            name = "Twaróg; półtłusty",
            caloriesPer100 = 133.0,
            proteinPer100 = 18.7,
            fatPer100 = 4.7,
            carbohydratesPer100 = 3.7,
            nutritionBasis = NutritionBasis.GRAMS
        )
        val original = listOf(
            SavedMealTemplate(
                id = "template-1",
                name = "Śniadanie \"moc\"",
                meal = MealType.BREAKFAST,
                items = listOf(SavedMealTemplateItem(product, 175.5))
            )
        )

        val parsed = MealTemplateCsvTransfer.parse(MealTemplateCsvTransfer.export(original))

        assertTrue(parsed.errors.isEmpty())
        assertEquals(1, parsed.templates.size)
        assertEquals("Śniadanie \"moc\"", parsed.templates.single().name)
        assertEquals(MealType.BREAKFAST, parsed.templates.single().meal)
        assertEquals("Twaróg; półtłusty", parsed.templates.single().items.single().product.name)
        assertEquals(175.5, parsed.templates.single().items.single().amountGrams, 0.000001)
        assertEquals(133.0, parsed.templates.single().items.single().product.caloriesPer100, 0.000001)
    }

    @Test
    fun parserRejectsInvalidRowsWithoutDiscardingValidTemplates() {
        val csv = MealTemplateCsvTransfer.templateCsv() +
            "Poprawny;BREAKFAST;id-1;Jajko;143;12.6;9.5;0.7;55;GRAMS;;;;\n" +
            "Błędny;BREAKFAST;id-2;Banan;89;1.1;0.3;22.8;-1;GRAMS;;;;\n"

        val parsed = MealTemplateCsvTransfer.parse(csv)

        assertEquals(1, parsed.templates.size)
        assertEquals("Poprawny", parsed.templates.single().name)
        assertEquals(1, parsed.errors.size)
    }

    @Test
    fun parserRejectsUnclosedQuotedField() {
        val csv = MealTemplateCsvTransfer.templateCsv() +
            "\"Nie zamknięta;BREAKFAST;id-1;Jajko;143;12.6;9.5;0.7;55;GRAMS;;;;\n"

        val result = runCatching { MealTemplateCsvTransfer.parse(csv) }

        assertTrue(result.isFailure)
    }
}
