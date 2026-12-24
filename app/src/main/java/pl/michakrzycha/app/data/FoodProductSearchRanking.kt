package pl.michakrzycha.app.data

import java.text.Normalizer
import java.util.Locale

/** Deterministic relevance ranking for catalogue search; it never changes nutrition values. */
object FoodProductSearchRanking {
    fun normalize(value: String): String {
        val separatedUnits = value.trim().lowercase(Locale.ROOT).replace('ł', 'l')
            // Treat "500g", "500 g" and "500-g" as the same searchable quantity.
            .replace(Regex("(\\d)(kg|mg|ml|kcal|kj|g|l)\\b"), "$1 $2")
        return Normalizer.normalize(separatedUnits, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim().replace(Regex("\\s+"), " ")
    }

    fun rank(products: List<FoodProduct>, rawQuery: String, maxResults: Int = 50): List<FoodProduct> {
        val limit = maxResults.coerceIn(1, 500)
        val query = normalizeEverydayFoodQuery(normalize(rawQuery))
        val seenKeys = mutableSetOf<String>()
        val deduplicated = products.withIndex()
            .sortedWith(
                compareByDescending<IndexedValue<FoodProduct>> { it.value.nutrientProfile.availableNutrientCount }
                    .thenByDescending { !it.value.barcode.isNullOrBlank() }
                    .thenBy { it.index }
            )
            .map { it.value }
            .filter { product ->
                val normalizedBarcode = product.barcode?.filter(Char::isDigit).orEmpty()
                val keys = buildList {
                    add("id:" + product.id)
                    if (normalizedBarcode.isNotEmpty()) {
                        // Different GTINs can represent real package-size or recipe variants.
                        // Collapse only identical barcodes, not every same-name branded product.
                        add("ean:$normalizedBarcode")
                    } else {
                        // Without a GTIN, collapse only nutritionally identical catalogue copies.
                        // Same-name products with different recipes/macros remain selectable.
                        val nutritionKey = listOf(
                            product.nutritionBasis.name,
                            product.caloriesPer100,
                            product.proteinPer100,
                            product.fatPer100,
                            product.carbohydratesPer100
                        ).joinToString(":") { value ->
                            if (value is Double) "%.1f".format(Locale.ROOT, value) else value.toString()
                        }
                        add("name:" + normalize(product.name) + "|brand:" + normalize(product.brand.orEmpty()) +
                            "|stores:" + normalize(product.stores.orEmpty()) + "|nutrition:" + nutritionKey)
                    }
                }
                if (keys.any(seenKeys::contains)) false else {
                    seenKeys.addAll(keys)
                    true
                }
            }
        if (query.isBlank()) return deduplicated.take(limit)
        // Barcode scanners and manual entry may include spaces or common separators.
        // Treat an EAN-sized digit sequence as an identifier lookup, never as name text.
        val barcodeQuery = if (rawQuery.all { it.isDigit() || it.isWhitespace() || it in "-_." }) {
            // Strip visual separators before checksum validation; scanners commonly insert spaces or dashes.
            FoodBarcodeValidator.normalize(rawQuery.filter(Char::isDigit))
        } else null
        if (barcodeQuery != null) {
            return deduplicated.filter { product ->
                FoodBarcodeValidator.normalize(product.barcode.orEmpty()) == barcodeQuery
            }.take(limit)
        }
        val terms = query.split(' ').filter(String::isNotBlank).distinct()
        // Normalize each candidate once. Search ranking runs on every edit, so avoiding
        // repeated Unicode normalization and tokenization materially reduces allocations.
        return deduplicated
            .mapIndexed { index, product ->
                val name = normalize(product.name)
                val brand = normalize(product.brand.orEmpty())
                val retailer = normalize(product.stores.orEmpty())
                Triple(product, score(query, terms, name, brand, retailer), index)
            }
            .filter { it.second > 0 }
            .sortedWith(
                compareByDescending<Triple<FoodProduct, Int, Int>> { it.second }
                    // Equal relevance: prefer records with richer validated nutrition data first,
                    // so a usable product is not hidden behind a sparse catalogue duplicate.
                    .thenByDescending { it.first.nutrientProfile.availableNutrientCount }
                    .thenByDescending { !it.first.barcode.isNullOrBlank() }
                    // Then prefer concise names with fewer unrelated tokens.
                    .thenBy { normalize(it.first.name).split(' ').size }
                    .thenBy { normalize(it.first.name).length }
                    .thenBy { it.third }
            )
            .map { it.first }
            .take(limit)
    }

    /** Returns true only when two words differ by one insertion, deletion or substitution. */
    private fun isOneEditAway(first: String, second: String): Boolean {
        if (kotlin.math.abs(first.length - second.length) > 1 || first == second) return false
        var left = 0
        var right = 0
        var edits = 0
        while (left < first.length && right < second.length) {
            if (first[left] == second[right]) {
                left++
                right++
            } else {
                edits++
                if (edits > 1) return false
                if (first.length >= second.length) left++
                if (second.length >= first.length) right++
            }
        }
        if (left < first.length || right < second.length) edits++
        return edits == 1
    }

    // Conservative Polish inflection handling: strip only common endings and keep a
    // minimum four-character stem, so short words such as "ser" are never conflated.
    private val polishInflectionEndings = listOf(
        "owego", "owych", "owej", "owej", "owym", "ami", "ach", "owie",
        "iego", "iej", "emu", "ego", "ych", "owi", "owa", "owe",
        "ów", "om", "em", "ie", "a", "u", "y", "i", "ę", "ą"
    ).distinct().sortedByDescending { it.length }

    private fun polishStem(word: String): String {
        if (word.length < 6) return word
        val ending = polishInflectionEndings.firstOrNull { suffix ->
            word.endsWith(suffix) && word.length - suffix.length >= 4
        } ?: return word
        return word.dropLast(ending.length)
    }

    /** Exact, prefix and conservative inflection match for one token. */
    private fun wordMatches(queryWord: String, candidateWord: String): Boolean =
        queryWord == candidateWord ||
            (queryWord.length >= 2 && candidateWord.startsWith(queryWord)) ||
            (queryWord.length >= 4 && polishStem(queryWord) == polishStem(candidateWord))

    // Common Polish colloquialisms and equivalent everyday product names.
    // Replacements affect the query only, never catalogue names or nutrition data.
    // Phrase aliases stay phrase-aware to avoid unsafe token-level conflation.
    private val everydayFoodAliases = listOf(
        "twarozek ziarnisty" to "serek wiejski",
        "serek ziarnisty" to "serek wiejski",
        "ser bialy" to "twarog",
        "bialy ser" to "twarog",
        "woda z gazem" to "woda gazowana",
        "gazowana woda" to "woda gazowana",
        "woda bez gazu" to "woda niegazowana",
        "ziemniory" to "ziemniaki",
        "pyry" to "ziemniaki",
        "kuraka" to "kurczak",
        "kurak" to "kurczak",
        // Common, unambiguous shopping-list abbreviations.
        "jog nat" to "jogurt naturalny",
        "jogurt nat" to "jogurt naturalny",
        "kefir nat" to "kefir naturalny",
        "maslanka nat" to "maslanka naturalna",
        "mleko bez lak" to "mleko bez laktozy",
        "bez lakto" to "bez laktozy",
        "bez glut" to "bez glutenu",
        "oliwa extra verg" to "oliwa extra vergine",
        "olej rzep" to "olej rzepakowy",
        "makar pelnoz" to "makaron pelnoziarnisty",
        "chleb pelnoz" to "chleb pelnoziarnisty",
        "serek wiej" to "serek wiejski",
        "twarog poltl" to "twarog poltlusty",
        "platki ows" to "platki owsiane",
        "ryz braz" to "ryz brazowy"
    )

    private fun normalizeEverydayFoodQuery(query: String): String {
        var result = " $query "
        for ((alias, canonical) in everydayFoodAliases.sortedByDescending { it.first.length }) {
            result = result.replace(" $alias ", " $canonical ")
        }
        return result.trim().replace(Regex("\\s+"), " ")
    }

    // High-confidence everyday food vocabulary. Search aliases never rewrite
    // catalogue names, barcode data or nutrition values.
    private val foodSynonymGroups: List<Set<String>> = listOf(
        setOf("ziemniak", "ziemniaki", "kartofel", "kartofle"),
        setOf("szczypiorek", "szczypior"),
        setOf("jajko", "jaja"),
        setOf("mandarynka", "mandarynki"),
        setOf("burak", "buraczki"),
        // Common singular/plural and everyday Polish names used in food searches.
        setOf("jablko", "jablka", "jablko"),
        setOf("banan", "banany"),
        setOf("pomidor", "pomidory"),
        setOf("ogorek", "ogorki"),
        setOf("marchew", "marchewka", "marchewki"),
        setOf("papryka", "papryki"),
        setOf("pieczarka", "pieczarki"),
        setOf("truskawka", "truskawki"),
        setOf("winogrono", "winogrona"),
        setOf("pomarancza", "pomarancze"),
        setOf("cytryna", "cytryny"),
        setOf("gruszka", "gruszki"),
        setOf("cukinia", "cukinie"),
        setOf("rzodkiewka", "rzodkiewki"),
        setOf("oliwka", "oliwki")
    )

    private val foodSynonymsByToken: Map<String, Set<String>> = buildMap {
        for (group in foodSynonymGroups) {
            val tokens = group.flatMap { it.split(' ') }.toSet()
            for (token in tokens) put(token, tokens)
        }
    }

    private fun wordMatchesSearch(queryWord: String, candidateWord: String): Boolean =
        wordMatches(queryWord, candidateWord) ||
            candidateWord in foodSynonymsByToken[queryWord].orEmpty()

    /** A complete token match excludes loose prefixes inside longer words. */
    private fun wordMatchesComplete(queryWord: String, candidateWord: String): Boolean =
        queryWord == candidateWord ||
            isInflectionMatch(queryWord, candidateWord) ||
            candidateWord in foodSynonymsByToken[queryWord].orEmpty()

    private fun isInflectionMatch(queryWord: String, candidateWord: String): Boolean =
        queryWord != candidateWord &&
            !(queryWord.length >= 2 && candidateWord.startsWith(queryWord)) &&
            queryWord.length >= 4 &&
            polishStem(queryWord) == polishStem(candidateWord)

    private fun List<String>.indexOfFirstFrom(startIndex: Int, predicate: (String) -> Boolean): Int {
        for (index in startIndex.coerceAtLeast(0) until size) {
            if (predicate(this[index])) return index
        }
        return -1
    }

    /**
     * Counts query tokens that can be paired with distinct candidate tokens.
     * This supports natural word-order variation without allowing one candidate
     * word to satisfy several repeated query terms.
     */
    private fun unorderedTokenCoverage(
        queryTerms: List<String>,
        candidateWords: List<String>
    ): Int {
        if (queryTerms.isEmpty() || candidateWords.isEmpty()) return 0
        val used = BooleanArray(candidateWords.size)
        var matched = 0
        // Match the most specific (longest) terms first. This avoids a short
        // prefix such as "ser" consuming the candidate token "sery" when the
        // query also contains the more specific word "sery".
        for (term in queryTerms.sortedByDescending(String::length)) {
            val candidateIndex = candidateWords.indices.firstOrNull { index ->
                !used[index] && wordMatchesSearch(term, candidateWords[index])
            } ?: continue
            used[candidateIndex] = true
            matched++
        }
        return matched
    }

    /** Converts package quantities to comparable base units for variant matching. */
    private fun quantitySignatures(value: String): Set<String> {
        val pattern = Regex("(\\d+(?:[.,]\\d+)?)\\s*(kg|g|mg|l|ml)\\b")
        return pattern.findAll(value).mapNotNull { match ->
            val amount = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
            val unit = match.groupValues[2]
            val normalized = when (unit) {
                "kg" -> amount * 1000.0 to "g"
                "mg" -> amount to "mg"
                "g" -> amount to "g"
                "l" -> amount * 1000.0 to "ml"
                "ml" -> amount to "ml"
                else -> return@mapNotNull null
            }
            val rounded = (normalized.first * 1000.0).toLong() / 1000.0
            "${rounded} ${normalized.second}"
        }.toSet()
    }

    private data class VariantQualifier(val alternatives: List<Set<String>>) {
        fun matchingAlternative(words: List<String>): Int = alternatives.indexOfFirst { aliases ->
            aliases.any { alias ->
                val aliasWords = alias.split(' ')
                words.size >= aliasWords.size && words.windowed(aliasWords.size).any { window ->
                    window.zip(aliasWords).all { (candidate, requested) ->
                        candidate == requested ||
                            (candidate.length >= 5 && requested.length >= 5 &&
                                polishStem(candidate) == polishStem(requested))
                    }
                }
            }
        }
    }

    // Only explicit, mutually exclusive labels affect ranking; missing labels are neutral.
    private val variantQualifiers = listOf(
        VariantQualifier(listOf(
            setOf("bez cukru", "zero cukru", "bez dodatku cukru", "sugar free", "no added sugar"),
            setOf("z cukrem", "cukier", "with sugar", "sweetened")
        )),
        VariantQualifier(listOf(
            setOf("bez laktozy", "lactose free", "lactose-free"),
            setOf("z laktoza", "lactose")
        )),
        VariantQualifier(listOf(
            setOf("bez glutenu", "gluten free", "gluten-free"),
            setOf("z glutenem", "gluten")
        )),
        VariantQualifier(listOf(
            setOf("pelnoziarnisty", "pelnoziarniste", "wholegrain", "whole wheat"),
            setOf("bialy", "pszenne", "white bread", "refined wheat")
        )),
        VariantQualifier(listOf(
            setOf("w oleju", "in oil"),
            setOf("w sosie wlasnym", "w zalewie", "in brine", "in water")
        )),
        // Explicit dairy fat labels are mutually exclusive when present.
        VariantQualifier(listOf(
            setOf("mleko odtluszczone", "mleko 0", "0 procent tluszczu", "skimmed milk", "fat free milk"),
            setOf("mleko pelne", "mleko 3 2", "3 2 procent tluszczu", "whole milk", "full fat milk")
        )),
        VariantQualifier(listOf(
            setOf("jogurt naturalny", "naturalny jogurt", "plain yogurt", "natural yogurt"),
            setOf("jogurt owocowy", "jogurt smakowy", "o smaku", "fruit yogurt", "flavoured yogurt")
        )),
        VariantQualifier(listOf(
            setOf("ryz brazowy", "ryz pelnoziarnisty", "brown rice", "wholegrain rice"),
            setOf("ryz bialy", "white rice", "polished rice")
        )),
        VariantQualifier(listOf(
            setOf("twarog chudy", "twarog odtluszczony", "lean quark"),
            setOf("twarog tlusty", "twarog pelnotlusty", "full fat quark")
        )),
        // Preparation state changes nutrition materially; never treat raw and cooked as interchangeable.
        VariantQualifier(listOf(
            setOf("surowy", "surowa", "surowe", "raw", "uncooked"),
            setOf("gotowany", "gotowana", "gotowane", "pieczony", "pieczona", "pieczone", "smazony", "smazona", "smazone", "cooked", "roasted", "fried", "boiled")
        )),
        VariantQualifier(listOf(
            setOf("panierowany", "panierowana", "panierowane", "w panierce", "breaded"),
            setOf("bez panierki", "niepanierowany", "niepanierowana", "niepanierowane", "unbreaded")
        )),
        VariantQualifier(listOf(
            setOf("wedzony", "wedzona", "wedzone", "smoked"),
            setOf("niewedzony", "niewedzona", "niewedzone", "unsmoked")
        )),
        VariantQualifier(listOf(
            setOf("solony", "solona", "solone", "salted"),
            setOf("bez soli", "niesolony", "niesolona", "niesolone", "unsalted")
        )),
        VariantQualifier(listOf(
            setOf("ze skora", "ze skorka", "with skin"),
            setOf("bez skory", "bez skorki", "skinless")
        )),
        // Distinguish cooking methods when the user explicitly names one.
        VariantQualifier(listOf(
            setOf("smazony", "smazona", "smazone", "fried"),
            setOf("pieczony", "pieczona", "pieczone", "baked", "roasted")
        )),
        VariantQualifier(listOf(
            setOf("gotowany", "gotowana", "gotowane", "boiled"),
            setOf("smazony", "smazona", "smazone", "fried")
        )),
        VariantQualifier(listOf(
            setOf("grillowany", "grillowana", "grillowane", "grilled"),
            setOf("smazony", "smazona", "smazone", "fried")
        ))
    )

    private fun variantQualifierScore(queryWords: List<String>, productWords: List<String>): Int {
        var score = 0
        for (qualifier in variantQualifiers) {
            val requestedAlternative = qualifier.matchingAlternative(queryWords)
            if (requestedAlternative < 0) continue
            val productAlternative = qualifier.matchingAlternative(productWords)
            when {
                productAlternative == requestedAlternative -> score += 190
                productAlternative >= 0 -> score -= 260
                // OFF names often omit claims; absence is not evidence of the opposite variant.
            }
        }
        return score
    }

    /** Rewards a complete phrase in metadata without letting loose token matches dominate. */
    private fun metadataPhraseScore(query: String, field: String, brandField: Boolean): Int {
        if (query.isBlank() || field.isBlank()) return 0
        val boundaryPhrase = " $field "
        val paddedQuery = " $query "
        return when {
            field == query -> 0 // Exact metadata matches already have their dedicated score.
            field.startsWith(query) -> if (brandField) 115 else 65
            boundaryPhrase.contains(paddedQuery) -> if (brandField) 90 else 45
            query.startsWith("$field ") -> if (brandField) 35 else 18
            else -> 0
        }
    }

    private fun score(
        query: String,
        terms: List<String>,
        name: String,
        brand: String,
        retailer: String
    ): Int {
        if (name.isBlank() && brand.isBlank() && retailer.isBlank()) return Int.MIN_VALUE
        val nameWords = name.split(' ').filter(String::isNotBlank)
        val brandWords = brand.split(' ').filter(String::isNotBlank)
        val retailerWords = retailer.split(' ').filter(String::isNotBlank)
        val requestedQuantities = quantitySignatures(query)
        val candidateQuantities = quantitySignatures(name)
        val hasMatchingPackageSize = requestedQuantities.isNotEmpty() &&
            candidateQuantities.any(requestedQuantities::contains)
        val hasConflictingPackageSize = requestedQuantities.isNotEmpty() &&
            candidateQuantities.isNotEmpty() && !hasMatchingPackageSize
        val nameExactMatches = terms.count { term -> nameWords.any { wordMatchesSearch(term, it) } }
        val namePrefixMatches = terms.count { term ->
            term.length >= 2 && nameWords.any { it.startsWith(term) && it != term }
        }
        // Inflected forms (e.g. "pomidorów" vs "pomidor") get a useful,
        // but deliberately lower, score than exact and prefix matches.
        val nameInflectionMatches = terms.count { term ->
            nameWords.any { isInflectionMatch(term, it) }
        }
        val metadataExactMatches = terms.count { term ->
            brandWords.any { wordMatchesSearch(term, it) } || retailerWords.any { wordMatchesSearch(term, it) }
        }
        val metadataPrefixMatches = terms.count { term ->
            term.length >= 2 && (
                brandWords.any { it.startsWith(term) && it != term } ||
                    retailerWords.any { it.startsWith(term) && it != term }
                )
        }
        val metadataInflectionMatches = terms.count { term ->
            (brandWords + retailerWords).any { isInflectionMatch(term, it) }
        }
        // One-character typo tolerance is deliberately conservative: only longer words
        // qualify, and fuzzy matches carry much less weight than exact/prefix matches.
        val nameFuzzyMatches = terms.count { term ->
            term.length >= 5 &&
                nameWords.none { it == term || it.startsWith(term) } &&
                nameWords.any { isOneEditAway(term, it) }
        }
        val metadataFuzzyMatches = terms.count { term ->
            term.length >= 5 &&
                brandWords.none { it == term || it.startsWith(term) } &&
                retailerWords.none { it == term || it.startsWith(term) } &&
                (brandWords + retailerWords).any { isOneEditAway(term, it) }
        }
        val nameCoverage = nameExactMatches + namePrefixMatches + nameInflectionMatches + nameFuzzyMatches
        val totalCoverage = terms.count { term ->
            nameWords.any { wordMatchesSearch(term, it) || (term.length >= 5 && isOneEditAway(term, it)) } ||
                brandWords.any { wordMatchesSearch(term, it) || (term.length >= 5 && isOneEditAway(term, it)) } ||
                retailerWords.any { wordMatchesSearch(term, it) || (term.length >= 5 && isOneEditAway(term, it)) }
        }
        // Keep separate coverage scores so a brand-only hit cannot masquerade
        // as a complete product-name match.
        val unorderedNameCoverage = unorderedTokenCoverage(terms, nameWords)
        val unorderedBrandCoverage = unorderedTokenCoverage(terms, brandWords)
        val unorderedRetailerCoverage = unorderedTokenCoverage(terms, retailerWords)
        val phraseInName = (" $name ").contains(" $query ")
        val orderedNameMatch = terms.size > 1 && nameWords.windowed(terms.size)
            .any { window -> window.zip(terms).all { (candidate, requested) -> wordMatchesSearch(requested, candidate) } }
        // Product titles often insert flavour, size or preparation details between
        // the words typed by the user; accept the same ordered words with gaps.
        var orderedCursor = 0
        val orderedNameSubsequence = terms.size > 1 && terms.all { term ->
            val matchIndex = nameWords.indexOfFirstFrom(orderedCursor) { wordMatchesSearch(term, it) }
            if (matchIndex < 0) false else {
                orderedCursor = matchIndex + 1
                true
            }
        }
        val startsWithAllNameTerms = terms.isNotEmpty() &&
            nameWords.take(terms.size).zip(terms).all { (word, term) ->
                wordMatchesComplete(term, word)
            }

        // Name relevance always dominates incidental matches in brand/store metadata.
        var score = when {
            name == query -> 2000
            // Prefix means a complete first token/phrase, not an incidental substring
            // inside a longer word ("pilosowy" must not outrank brand "Pilos").
            name.startsWith("$query ") -> 1650
            phraseInName -> 1450
            else -> 0
        }
        score += nameExactMatches * 180
        score += namePrefixMatches * 105
        score += nameInflectionMatches * 125
        score += nameFuzzyMatches * 48
        // Explicit preparation and dietary variants should outrank near-identical alternatives.
        score += variantQualifierScore(terms, nameWords)
        if (orderedNameMatch) score += 420
        else if (orderedNameSubsequence) score += 210
        if (startsWithAllNameTerms) score += 260
        // "żółty ser" and "ser żółty" should both find the same product,
        // while ordered exact/prefix matches retain the stronger relevance bonus.
        if (terms.size > 1 && unorderedNameCoverage == terms.size &&
            !orderedNameMatch && !orderedNameSubsequence) score += 300
        else if (terms.size > 1 && unorderedNameCoverage > 0) {
            score += unorderedNameCoverage * 42
        }
        if (brand == query) score += 220
        if (brand.isNotBlank() && nameWords.any { nameWord -> terms.any { wordMatchesSearch(it, nameWord) } } && brandWords.any { brandWord -> terms.any { wordMatchesSearch(it, brandWord) } }) score += 150
        // Full-name coverage is valuable for multi-word queries. For a single
        // token, a loose name prefix (e.g. "Pilosowy" for "Pilos") must not
        // outrank an exact brand or retailer metadata match.
        if (terms.size > 1 && nameCoverage == terms.size) score += 360
        if (terms.size > 1 && totalCoverage == terms.size) score += 100

        // Brand/store matches help identify a product but cannot outrank a clear name match.
        score += metadataExactMatches * 65
        score += metadataPrefixMatches * 18
        score += metadataInflectionMatches * 24
        score += metadataFuzzyMatches * 10
        if (brand == query) score += 90
        if (retailer == query) score += 35
        // Match complete brand/store phrases such as multi-word brand and retailer names.
        score += metadataPhraseScore(query, brand, brandField = true)
        score += metadataPhraseScore(query, retailer, brandField = false)
        // Reordered brand/store words are useful hints, but remain weaker
        // than a match against the actual product name.
        if (terms.size > 1 && unorderedBrandCoverage == terms.size) score += 85
        else if (terms.size > 1) score += unorderedBrandCoverage * 12
        if (terms.size > 1 && unorderedRetailerCoverage == terms.size) score += 45
        else if (terms.size > 1) score += unorderedRetailerCoverage * 7

        // Avoid promoting a long, noisy title when a shorter title matches equally well.
        if (nameWords.size > terms.size + 3) score -= (nameWords.size - terms.size - 3) * 12
        // A requested pack size is a variant constraint, not just another search word.
        // Normalize kg/g and l/ml so equivalent quantities rank together.
        if (hasMatchingPackageSize) score += 300
        if (hasConflictingPackageSize) score -= 340

        if (terms.size > 1 && totalCoverage < terms.size) {
            // Apply one bounded partial-coverage penalty. A second overlapping
            // penalty used to erase legitimate partial matches from the result list.
            score -= (terms.size - totalCoverage) * 90
        }
        return score
    }
}
