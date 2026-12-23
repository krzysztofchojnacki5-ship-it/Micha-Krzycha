package pl.michakrzycha.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickProductSuggestionPolicyTest {
    @Test
    fun allowsOnlyRequestedEverydayStaples() {
        listOf(
            "Serek wiejski",
            "Serek wiejski lekki",
            "Jogurt naturalny 2%",
            "Maślanka naturalna",
            "Kefir",
            "WPC 80 naturalne bez dodatków",
            "Koncentrat białek serwatkowych",
            "Kawa parzona",
            "Mleko 2%",
            "Piwo jasne"
        ).forEach { assertTrue("$it powinien być proponowany", QuickProductSuggestionPolicy.isAllowed(it)) }
    }

    @Test
    fun excludesUnrequestedRecentAndUnrelatedProducts() {
        listOf(
            "Baton czekoladowy",
            "Jogurt owocowy",
            "Masło orzechowe",
            "Sok jabłkowy",
            "Kawałki kurczaka",
            "Napój białkowy smak waniliowy",
            "WPC 80 waniliowe",
            "Jogurt naturalny truskawkowy",
            "Kefir smakowy",
            "Mleko czekoladowe"
        ).forEach { assertFalse("$it nie powinien być proponowany", QuickProductSuggestionPolicy.isAllowed(it)) }
    }

    @Test
    fun matchingDoesNotUsePartialWordSubstrings() {
        assertFalse(QuickProductSuggestionPolicy.isAllowed("Kawałek sera"))
        assertFalse(QuickProductSuggestionPolicy.isAllowed("Mleczko kokosowe"))
    }
}
