package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecentAmountCacheTest {
    @Test fun mergeKeepsExistingSessionValue() {
        assertEquals(mapOf("a" to 150.0), RecentAmountCache.merge(mapOf("a" to 150.0), mapOf("a" to 100.0)))
    }

    @Test fun mergeAddsNewDatabaseValues() {
        assertEquals(mapOf("a" to 100.0, "b" to 200.0), RecentAmountCache.merge(mapOf("a" to 100.0), mapOf("b" to 200.0)))
    }

    @Test fun mergeRejectsInvalidDatabaseValues() {
        assertEquals(emptyMap<String, Double>(), RecentAmountCache.merge(emptyMap(), mapOf(" " to 10.0, "bad" to Double.NaN, "zero" to 0.0, "huge" to 100001.0)))
    }

    @Test fun rememberUpdatesOneProductWithoutLosingOthers() {
        assertEquals(mapOf("a" to 100.0, "b" to 250.0), RecentAmountCache.remember(mapOf("a" to 100.0), "b", 250.0))
    }

    @Test fun rememberRejectsInvalidIdentityAndAmount() {
        val initial = mapOf("a" to 100.0)
        assertEquals(initial, RecentAmountCache.remember(initial, "", 50.0))
        assertEquals(initial, RecentAmountCache.remember(initial, "b", Double.POSITIVE_INFINITY))
        assertEquals(initial, RecentAmountCache.remember(initial, "b", -1.0))
    }

    @Test fun missingIdsAreDistinctAndExcludeCachedOnes() {
        assertEquals(listOf("b", "c"), RecentAmountCache.missingIds(listOf("a", "b", "b", "c", ""), mapOf("a" to 100.0)))
    }

    @Test fun resolveReturnsCachedValidAmount() {
        assertEquals(125.0, RecentAmountCache.resolve("a", mapOf("a" to 125.0))!!, 0.0)
    }

    @Test fun resolveReturnsNullForUnknownOrInvalidValue() {
        assertNull(RecentAmountCache.resolve("missing", emptyMap()))
        assertNull(RecentAmountCache.resolve("a", mapOf("a" to Double.NaN)))
    }

    @Test fun emptyRequestDoesNotProduceMissingIds() {
        assertEquals(emptyList<String>(), RecentAmountCache.missingIds(emptyList(), emptyMap()))
    }
}
