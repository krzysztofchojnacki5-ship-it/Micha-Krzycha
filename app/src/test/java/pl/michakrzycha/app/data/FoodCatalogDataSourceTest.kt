package pl.michakrzycha.app.data

import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCatalogDataSourceTest {
    @Test
    fun sourceAndReuseLicencesAreExplicit() {
        assertTrue(FoodCatalogDataSource.SOURCE_NAME.contains("Open Food Facts"))
        assertTrue(FoodCatalogDataSource.DATA_PAGE_URL.startsWith("https://"))
        assertTrue(FoodCatalogDataSource.DATABASE_LICENSE == "ODbL 1.0")
        assertTrue(FoodCatalogDataSource.CONTENT_LICENSE == "DbCL 1.0")
        assertTrue(FoodCatalogDataSource.ATTRIBUTION.contains("Shelfpedii"))
    }

    @Test
    fun importPolicyDoesNotAllowEstimatedMissingNutrition() {
        assertTrue(FoodCatalogDataSource.IMPORT_REQUIREMENTS.contains("braków nie uzupełniaj szacunkami"))
        assertTrue(FoodCatalogDataSource.IMPORT_REQUIREMENTS.contains("poprawnego EAN"))
    }
}
