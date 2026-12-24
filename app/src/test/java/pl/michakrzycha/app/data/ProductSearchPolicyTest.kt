package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductSearchPolicyTest {
    @Test
    fun trimsAndCollapsesWhitespaceBeforeSearching() {
        assertEquals("pierś z kurczaka", ProductSearchPolicy.normalizedQuery("  pierś   z   kurczaka  "))
    }

    @Test
    fun localSearchWaitsForAtLeastTwoCharacters() {
        assertFalse(ProductSearchPolicy.shouldRunLocalSearch(" "))
        assertFalse(ProductSearchPolicy.shouldRunLocalSearch("j"))
        assertTrue(ProductSearchPolicy.shouldRunLocalSearch("ja"))
    }

    @Test
    fun onlineSearchWaitsForAtLeastThreeCharacters() {
        assertFalse(ProductSearchPolicy.shouldRunOnlineSearch("ja"))
        assertFalse(ProductSearchPolicy.shouldRunOnlineSearch("jaj"))
        assertTrue(ProductSearchPolicy.shouldRunOnlineSearch("jaj"))
    }

    @Test
    fun searchLimitsAndDebounceAreBoundedAndExplicit() {
        assertEquals(650L, ProductSearchPolicy.LOCAL_DEBOUNCE_MS)
        assertEquals(2000L, ProductSearchPolicy.ONLINE_DEBOUNCE_MS)
        assertEquals(100, ProductSearchPolicy.MAX_LOCAL_RESULTS)
        assertEquals(50, ProductSearchPolicy.MAX_INGREDIENT_RESULTS)
        assertEquals(20, ProductSearchPolicy.MAX_ONLINE_RESULTS)
    }
}
