package pl.michakrzycha.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID
import java.util.Locale
import java.text.Normalizer
import java.time.LocalDate
import org.json.JSONObject

/**
 * Local SQLite storage for the food catalogue, meal journal and daily targets.
 * Journal rows contain a nutrition snapshot so later catalogue edits cannot rewrite history.
 */
class FoodDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        createProductsTable(db)
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_products_barcode ON $TABLE_PRODUCTS(barcode) WHERE barcode IS NOT NULL AND barcode <> ''")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_products_name ON food_products(name COLLATE NOCASE)")
        createJournalTable(db)
        createGoalsTable(db)
        createPortionsTable(db)
        createMealTemplatesTables(db)
        createUserProfileTable(db)
        createBodyWeightTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createJournalTable(db)
            createGoalsTable(db)
        }
        if (oldVersion < 3) createPortionsTable(db)
        if (oldVersion < 4) createMealTemplatesTables(db)
        if (oldVersion < 6) createUserProfileTable(db)
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE $TABLE_PRODUCTS ADD COLUMN unit_weight_grams REAL")
            db.execSQL("UPDATE $TABLE_PRODUCTS SET unit_weight_grams = 55.0 WHERE id = 'seed-egg' AND unit_weight_grams IS NULL")
            db.execSQL("UPDATE $TABLE_PRODUCTS SET unit_weight_grams = 120.0 WHERE id = 'seed-banana' AND unit_weight_grams IS NULL")
            db.execSQL("UPDATE $TABLE_PRODUCTS SET unit_weight_grams = 180.0 WHERE id = 'seed-apple' AND unit_weight_grams IS NULL")
            db.execSQL("UPDATE $TABLE_PRODUCTS SET unit_weight_grams = 35.0 WHERE id = 'seed-bread' AND unit_weight_grams IS NULL")
        }
        if (oldVersion < 14) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_entries_product_latest ON $TABLE_ENTRIES(product_id, entry_date)")
        }
        if (oldVersion < 15) ensureColumn(db, TABLE_ENTRIES, "nutrient_profile_json", "TEXT")
        if (oldVersion < 16) ensureColumn(db, TABLE_MEAL_TEMPLATE_ITEMS, "nutrient_profile_json", "TEXT")
        if (oldVersion < 18) db.execSQL("DROP TABLE IF EXISTS $TABLE_CREATINE_LOG")
        if (oldVersion < 8) {
            ensureColumn(db, TABLE_PRODUCTS, "barcode", "TEXT")
            ensureColumn(db, TABLE_PRODUCTS, "nutrition_basis", "TEXT NOT NULL DEFAULT 'GRAMS'")
            ensureColumn(db, TABLE_PRODUCTS, "density_grams_per_ml", "REAL")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_products_barcode ON $TABLE_PRODUCTS(barcode) WHERE barcode IS NOT NULL AND barcode <> ''")
            ensureColumn(db, TABLE_ENTRIES, "nutrition_basis", "TEXT NOT NULL DEFAULT 'GRAMS'")
            ensureColumn(db, TABLE_ENTRIES, "density_grams_per_ml", "REAL")
            ensureColumn(db, TABLE_MEAL_TEMPLATE_ITEMS, "nutrition_basis", "TEXT NOT NULL DEFAULT 'GRAMS'")
            ensureColumn(db, TABLE_MEAL_TEMPLATE_ITEMS, "density_grams_per_ml", "REAL")
        }
        if (oldVersion < 9) db.execSQL("CREATE INDEX IF NOT EXISTS idx_products_name ON $TABLE_PRODUCTS(name COLLATE NOCASE)")
        if (oldVersion < 10) createBodyWeightTable(db)
        if (oldVersion < 11) {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_WATER_ENTRIES")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_WATER_GOAL")
        }
        if (oldVersion < 12) ensureColumn(db, TABLE_PRODUCTS, "nutrient_profile_json", "TEXT")
        if (oldVersion < 13) {
            ensureColumn(db, TABLE_PRODUCTS, "brand", "TEXT")
            ensureColumn(db, TABLE_PRODUCTS, "stores", "TEXT")
        }
    }

    private fun ensureColumn(db: SQLiteDatabase, table: String, column: String, definition: String) {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            var found = false
            while (cursor.moveToNext()) {
                if (nameIndex >= 0 && cursor.getString(nameIndex).equals(column, ignoreCase = true)) {
                    found = true
                    break
                }
            }
            found
        }
        if (!exists) db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
    }

    private fun createBodyWeightTable(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS $TABLE_BODY_WEIGHT (
            id TEXT PRIMARY KEY NOT NULL,
            entry_date TEXT NOT NULL,
            weight_kg REAL NOT NULL CHECK(weight_kg >= 25 AND weight_kg <= 350),
            UNIQUE(entry_date)
        )""".trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_body_weight_date ON $TABLE_BODY_WEIGHT(entry_date)")
    }

    /** One measurement per calendar day; saving again replaces that day's value. */
    fun saveBodyWeight(date: String, weightKg: Double): Boolean {
        val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull() ?: return false
        if (parsedDate.isAfter(LocalDate.now())) return false
        if (!weightKg.isFinite() || weightKg !in 25.0..350.0) return false
        val values = ContentValues().apply {
            put("id", "weight:$parsedDate")
            put("entry_date", parsedDate.toString())
            put("weight_kg", weightKg)
        }
        return try {
            writableDatabase.insertWithOnConflict(
                TABLE_BODY_WEIGHT, null, values, SQLiteDatabase.CONFLICT_REPLACE
            ) != -1L
        } catch (_: android.database.sqlite.SQLiteException) {
            false
        }
    }

    /** Restores a deleted measurement only when its date is still free; never overwrites newer data. */
    fun restoreBodyWeightEntry(entry: BodyWeightEntry): Boolean {
        if (entry.date.isAfter(LocalDate.now()) || !entry.weightKg.isFinite() || entry.weightKg !in 25.0..350.0) return false
        val values = ContentValues().apply {
            put("id", entry.id)
            put("entry_date", entry.date.toString())
            put("weight_kg", entry.weightKg)
        }
        return try {
            writableDatabase.insertWithOnConflict(
                TABLE_BODY_WEIGHT, null, values, SQLiteDatabase.CONFLICT_IGNORE
            ) != -1L
        } catch (_: android.database.sqlite.SQLiteException) {
            false
        }
    }

    fun getBodyWeightEntries(fromDate: String, throughDate: String): List<BodyWeightEntry> {
        val from = runCatching { LocalDate.parse(fromDate) }.getOrNull() ?: return emptyList()
        val through = runCatching { LocalDate.parse(throughDate) }.getOrNull() ?: return emptyList()
        if (through.isBefore(from)) return emptyList()
        return readableDatabase.query(
            TABLE_BODY_WEIGHT, arrayOf("id", "entry_date", "weight_kg"),
            "entry_date >= ? AND entry_date <= ?",
            arrayOf(from.toString(), through.toString()), null, null, "entry_date ASC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val date = runCatching { LocalDate.parse(cursor.getString(1)) }.getOrNull() ?: continue
                    add(BodyWeightEntry(cursor.getString(0), date, cursor.getDouble(2)))
                }
            }
        }
    }

    fun deleteBodyWeightEntry(entryId: String): Boolean =
        writableDatabase.delete(TABLE_BODY_WEIGHT, "id = ?", arrayOf(entryId)) == 1

    private fun createUserProfileTable(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS $TABLE_USER_PROFILE (
            id INTEGER PRIMARY KEY CHECK(id = 1),
            weight_kg REAL NOT NULL,
            age_years INTEGER NOT NULL,
            height_cm REAL NOT NULL,
            sex TEXT NOT NULL,
            activity TEXT NOT NULL,
            goal TEXT NOT NULL
        )""".trimIndent())
    }

    fun getUserProfile(): UserProfile? =
        readableDatabase.query(
            TABLE_USER_PROFILE,
            arrayOf("weight_kg", "age_years", "height_cm", "sex", "activity", "goal"),
            "id = 1", null, null, null, null
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else runCatching {
                UserProfile(
                    weightKg = cursor.getDouble(0),
                    ageYears = cursor.getInt(1),
                    heightCm = cursor.getDouble(2),
                    sex = BiologicalSex.valueOf(cursor.getString(3)),
                    activity = ActivityLevel.valueOf(cursor.getString(4)),
                    goal = NutritionGoal.valueOf(cursor.getString(5))
                )
            }.getOrNull()
        }

    fun saveUserProfile(profile: UserProfile): Boolean {
        if (!profile.isValid()) return false
        val values = ContentValues().apply {
            put("id", 1)
            put("weight_kg", profile.weightKg)
            put("age_years", profile.ageYears)
            put("height_cm", profile.heightCm)
            put("sex", profile.sex.name)
            put("activity", profile.activity.name)
            put("goal", profile.goal.name)
        }
        return try {
            writableDatabase.insertWithOnConflict(
                TABLE_USER_PROFILE, null, values, SQLiteDatabase.CONFLICT_REPLACE
            ) != -1L
        } catch (_: android.database.sqlite.SQLiteException) {
            false
        }
    }

    private fun encodeNutrientProfile(profile: FoodNutrientProfile): String? {
        if (!profile.isValid()) return null
        val values = linkedMapOf(
            "fiber_g" to profile.fiberGrams, "sugars_g" to profile.sugarsGrams,
            "saturated_fat_g" to profile.saturatedFatGrams, "sodium_mg" to profile.sodiumMg,
            "potassium_mg" to profile.potassiumMg, "calcium_mg" to profile.calciumMg,
            "iron_mg" to profile.ironMg, "magnesium_mg" to profile.magnesiumMg,
            "vitamin_c_mg" to profile.vitaminCMg, "vitamin_d_ug" to profile.vitaminDMicrograms,
            "vitamin_b12_ug" to profile.vitaminB12Micrograms
        )
        val json = JSONObject()
        values.forEach { (key, value) -> if (value != null) json.put(key, value) }
        return if (values.values.any { it != null }) json.toString() else null
    }

    private fun decodeNutrientProfile(raw: String?): FoodNutrientProfile {
        if (raw.isNullOrBlank()) return FoodNutrientProfile()
        return runCatching {
            val json = JSONObject(raw)
            fun number(key: String): Double? {
                if (!json.has(key) || json.isNull(key)) return null
                return json.optDouble(key, Double.NaN).takeIf { it.isFinite() && it >= 0.0 }
            }
            FoodNutrientProfile(
                fiberGrams = number("fiber_g"), sugarsGrams = number("sugars_g"),
                saturatedFatGrams = number("saturated_fat_g"), sodiumMg = number("sodium_mg"),
                potassiumMg = number("potassium_mg"), calciumMg = number("calcium_mg"),
                ironMg = number("iron_mg"), magnesiumMg = number("magnesium_mg"),
                vitaminCMg = number("vitamin_c_mg"), vitaminDMicrograms = number("vitamin_d_ug"),
                vitaminB12Micrograms = number("vitamin_b12_ug")
            ).takeIf { it.isValid() } ?: FoodNutrientProfile()
        }.getOrDefault(FoodNutrientProfile())
    }

    private fun createProductsTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS $TABLE_PRODUCTS (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                calories REAL NOT NULL,
                protein REAL NOT NULL,
                fat REAL NOT NULL,
                carbohydrates REAL NOT NULL,
                favorite INTEGER NOT NULL DEFAULT 0,
                unit_weight_grams REAL,
                barcode TEXT,
                nutrition_basis TEXT NOT NULL DEFAULT 'GRAMS',
                density_grams_per_ml REAL,
                nutrient_profile_json TEXT,
                brand TEXT,
                stores TEXT
            )""".trimIndent()
        )
    }

    private fun createJournalTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS $TABLE_ENTRIES (
                id TEXT PRIMARY KEY NOT NULL,
                entry_date TEXT NOT NULL,
                meal TEXT NOT NULL,
                product_id TEXT NOT NULL,
                product_name TEXT NOT NULL,
                calories_per_100 REAL NOT NULL,
                protein_per_100 REAL NOT NULL,
                fat_per_100 REAL NOT NULL,
                carbohydrates_per_100 REAL NOT NULL,
                amount REAL NOT NULL CHECK(amount > 0),
                nutrition_basis TEXT NOT NULL DEFAULT 'GRAMS',
                density_grams_per_ml REAL,
                nutrient_profile_json TEXT
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entries_date ON $TABLE_ENTRIES(entry_date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entries_product_latest ON $TABLE_ENTRIES(product_id, entry_date)")
    }

    private fun createGoalsTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS $TABLE_GOALS (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                calories INTEGER NOT NULL,
                protein REAL NOT NULL,
                fat REAL NOT NULL,
                carbohydrates REAL NOT NULL
            )""".trimIndent()
        )
    }

    /**
     * Exact barcode lookup backed by idx_products_barcode. Avoids loading and ranking the
     * complete catalogue for the common scanner path.
     */
    fun findProductByBarcode(rawBarcode: String): FoodProduct? {
        val barcode = FoodBarcodeValidator.normalize(rawBarcode) ?: return null
        return readableDatabase.query(
            TABLE_PRODUCTS,
            arrayOf("id", "name", "calories", "protein", "fat", "carbohydrates",
                "unit_weight_grams", "barcode", "nutrition_basis", "density_grams_per_ml",
                "nutrient_profile_json", "brand", "stores"),
            "barcode = ?", arrayOf(barcode), null, null, null, "1"
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            FoodProduct(
                id = cursor.getString(0),
                name = cursor.getString(1),
                caloriesPer100 = cursor.getDouble(2),
                proteinPer100 = cursor.getDouble(3),
                fatPer100 = cursor.getDouble(4),
                carbohydratesPer100 = cursor.getDouble(5),
                unitWeightGrams = if (cursor.isNull(6)) null else cursor.getDouble(6),
                barcode = cursor.getString(7),
                nutritionBasis = runCatching { NutritionBasis.valueOf(cursor.getString(8)) }
                    .getOrDefault(NutritionBasis.GRAMS),
                densityGramsPerMl = if (cursor.isNull(9)) null else cursor.getDouble(9),
                nutrientProfile = decodeNutrientProfile(cursor.getString(10)),
                brand = cursor.getString(11),
                stores = cursor.getString(12)
            )
        }
    }

    fun getAllProducts(): List<FoodProduct> = readableDatabase.query(
        TABLE_PRODUCTS,
        arrayOf("id", "name", "calories", "protein", "fat", "carbohydrates", "unit_weight_grams", "barcode", "nutrition_basis", "density_grams_per_ml", "nutrient_profile_json", "brand", "stores"),
        null, null, null, null, "favorite DESC, name COLLATE NOCASE ASC"
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    FoodProduct(
                        id = cursor.getString(0),
                        name = cursor.getString(1),
                        caloriesPer100 = cursor.getDouble(2),
                        proteinPer100 = cursor.getDouble(3),
                        fatPer100 = cursor.getDouble(4),
                        carbohydratesPer100 = cursor.getDouble(5),
                        unitWeightGrams = if (cursor.isNull(6)) null else cursor.getDouble(6),
                        barcode = cursor.getString(7),
                        nutritionBasis = runCatching { NutritionBasis.valueOf(cursor.getString(8)) }.getOrDefault(NutritionBasis.GRAMS),
                        densityGramsPerMl = if (cursor.isNull(9)) null else cursor.getDouble(9),
                        nutrientProfile = decodeNutrientProfile(cursor.getString(10)),
                        brand = cursor.getString(11),
                        stores = cursor.getString(12)
                    )
                )
            }
        }
    }

    /**
     * Returns products most often added to the journal, with most recently used products
     * breaking ties. Products not yet used are shown only as a fallback for a new journal.
     */
    fun getSuggestedProducts(limit: Int = 12): List<FoodProduct> {
        val safeLimit = limit.coerceIn(1, 50)
        return readableDatabase.rawQuery(
            """
            SELECT p.id, p.name, p.calories, p.protein, p.fat, p.carbohydrates,
                   p.unit_weight_grams, p.barcode, p.nutrition_basis,
                   p.density_grams_per_ml, p.nutrient_profile_json, p.brand, p.stores
            FROM $TABLE_PRODUCTS AS p
            LEFT JOIN (
                SELECT product_id, COUNT(*) AS use_count, MAX(entry_date) AS last_used
                FROM $TABLE_ENTRIES
                WHERE entry_date >= date('now', '-30 days')
                GROUP BY product_id
            ) AS usage ON usage.product_id = p.id
            ORDER BY
                CASE WHEN usage.product_id IS NULL THEN 1 ELSE 0 END ASC,
                usage.use_count DESC,
                usage.last_used DESC,
                p.favorite DESC,
                p.name COLLATE NOCASE ASC
            LIMIT ?
            """.trimIndent(),
            arrayOf(safeLimit.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        FoodProduct(
                            id = cursor.getString(0),
                            name = cursor.getString(1),
                            caloriesPer100 = cursor.getDouble(2),
                            proteinPer100 = cursor.getDouble(3),
                            fatPer100 = cursor.getDouble(4),
                            carbohydratesPer100 = cursor.getDouble(5),
                            unitWeightGrams = if (cursor.isNull(6)) null else cursor.getDouble(6),
                            barcode = cursor.getString(7),
                            nutritionBasis = runCatching { NutritionBasis.valueOf(cursor.getString(8)) }
                                .getOrDefault(NutritionBasis.GRAMS),
                            densityGramsPerMl = if (cursor.isNull(9)) null else cursor.getDouble(9),
                            nutrientProfile = decodeNutrientProfile(cursor.getString(10)),
                            brand = cursor.getString(11),
                            stores = cursor.getString(12)
                        )
                    )
                }
            }
        }
    }

    /** Returns the most recently logged amount for a product, in its stored g/ml basis. */
    fun getLastUsedAmount(productId: String): Double? =
        readableDatabase.rawQuery(
            "SELECT amount FROM $TABLE_ENTRIES WHERE product_id = ? ORDER BY entry_date DESC, rowid DESC LIMIT 1",
            arrayOf(productId)
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getDouble(0).takeIf { it.isFinite() && it > 0.0 } else null
        }

    /**
     * Reads the latest logged amount for many products in one SQLite query.
     * The journal rowid breaks ties for entries recorded on the same date.
     */
    fun getLastUsedAmounts(productIds: Collection<String>): Map<String, Double> {
        val ids = productIds.filter { it.isNotBlank() }.distinct()
        if (ids.isEmpty()) return emptyMap()
        val result = linkedMapOf<String, Double>()
        // Stay below SQLite's bind-parameter limit without silently dropping later IDs.
        ids.chunked(900).forEach { batch ->
            val placeholders = batch.joinToString(",") { "?" }
            val sql = """
                SELECT entry.product_id, entry.amount
                FROM $TABLE_ENTRIES AS entry
                INNER JOIN (
                    SELECT product_id, MAX(entry_date) AS latest_date
                    FROM $TABLE_ENTRIES
                    WHERE product_id IN ($placeholders)
                    GROUP BY product_id
                ) AS latest ON latest.product_id = entry.product_id
                    AND latest.latest_date = entry.entry_date
                WHERE entry.rowid = (
                    SELECT MAX(same_day.rowid)
                    FROM $TABLE_ENTRIES AS same_day
                    WHERE same_day.product_id = entry.product_id
                        AND same_day.entry_date = entry.entry_date
                )
            """.trimIndent()
            readableDatabase.rawQuery(sql, batch.toTypedArray()).use { cursor ->
                while (cursor.moveToNext()) {
                    val amount = cursor.getDouble(1)
                    if (amount.isFinite() && amount > 0.0) result[cursor.getString(0)] = amount
                }
            }
        }
        return result
    }

    /** Searches normalized name tokens in any order, supports exact barcodes and optional unit filtering. */
    fun searchProducts(
        query: String,
        favoritesOnly: Boolean = false,
        sortMode: String = "NAME",
        basisFilter: String = "ALL"
    ): List<FoodProduct> {
        // A valid EAN/UPC is an exact identifier, not a text query. Use the indexed
        // barcode path before loading the catalogue; filtered searches retain normal ranking.
        if (!favoritesOnly && basisFilter == "ALL") {
            val barcode = FoodBarcodeValidator.normalize(query)
            if (barcode != null) return findProductByBarcode(barcode)?.let(::listOf) ?: emptyList()
        }
        val selectionParts = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (favoritesOnly) selectionParts += "favorite = 1"
        if (basisFilter == "GRAMS" || basisFilter == "MILLILITERS") {
            selectionParts += "nutrition_basis = ?"
            args += basisFilter
        }
        val selection = selectionParts.takeIf { it.isNotEmpty() }?.joinToString(" AND ")
        val products = readableDatabase.query(
            TABLE_PRODUCTS,
            arrayOf("id", "name", "calories", "protein", "fat", "carbohydrates", "unit_weight_grams", "barcode", "nutrition_basis", "density_grams_per_ml", "favorite", "nutrient_profile_json", "brand", "stores"),
            selection, args.toTypedArray().takeIf { args.isNotEmpty() }, null, null, null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val product = FoodProduct(
                        id = cursor.getString(0), name = cursor.getString(1),
                        caloriesPer100 = cursor.getDouble(2), proteinPer100 = cursor.getDouble(3),
                        fatPer100 = cursor.getDouble(4), carbohydratesPer100 = cursor.getDouble(5),
                        unitWeightGrams = if (cursor.isNull(6)) null else cursor.getDouble(6),
                        barcode = cursor.getString(7),
                        nutritionBasis = runCatching { NutritionBasis.valueOf(cursor.getString(8)) }.getOrDefault(NutritionBasis.GRAMS),
                        densityGramsPerMl = if (cursor.isNull(9)) null else cursor.getDouble(9),
                        nutrientProfile = decodeNutrientProfile(cursor.getString(11)),
                        brand = cursor.getString(12),
                        stores = cursor.getString(13)
                    )
                    val favorite = cursor.getInt(10) == 1
                    add(product to favorite)
                }
            }
        }
        val rankedProducts = if (query.isBlank()) {
            products.map { it.first }
        } else {
            FoodProductSearchRanking.rank(products.map { it.first }, query, maxResults = 500)
        }
        val rankById = rankedProducts.withIndex().associate { it.value.id to it.index }
        return products.filter { (product, _) -> product.id in rankById }
            .sortedWith(
                compareByDescending<Pair<FoodProduct, Boolean>> { it.second }
                    .thenBy { rankById[it.first.id] ?: Int.MAX_VALUE }
                    .thenBy {
                        when (sortMode) {
                            "CALORIES_ASC" -> it.first.caloriesPer100
                            "PROTEIN_DESC" -> -it.first.proteinPer100
                            else -> 0.0
                        }
                    }
                    .thenBy { it.first.name.lowercase(Locale.ROOT) }
            )
            .map { it.first }
    }
    /**
     * Imports a catalogue batch atomically. Matches by barcode first, then normalized name.
     * With updateExisting=true, matching rows are refreshed while their local IDs and favorites remain.
     */
    fun importProducts(products: List<FoodProduct>, updateExisting: Boolean = false): ProductBulkImportResult {
        if (products.isEmpty()) return ProductBulkImportResult(0, 0, 0)
        val db = writableDatabase
        var inserted = 0
        var duplicates = 0
        var updated = 0
        db.beginTransaction()
        try {
            data class ExistingProduct(
                val id: String,
                val name: String,
                val barcode: String?,
                val brand: String?,
                val stores: String?
            )
            val existing = mutableListOf<ExistingProduct>()
            db.query(
                TABLE_PRODUCTS, arrayOf("id", "name", "barcode", "brand", "stores"),
                null, null, null, null, null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    existing += ExistingProduct(
                        cursor.getString(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getString(4)
                    )
                }
            }
            val existingById = existing.associateBy { it.id }.toMutableMap()
            val byBarcode = existing.mapNotNull { row ->
                row.barcode?.takeIf { it.isNotBlank() }?.let { it to row.id }
            }.toMap().toMutableMap()
            // Without a barcode, a name is only an identity together with its brand and retailer.
            val byName = existing.mapNotNull { row ->
                FoodImportPolicy.nameIdentityKey(row.name, row.brand, row.stores)?.let { it to row.id }
            }.toMap().toMutableMap()

            val seenBatchKeys = mutableSetOf<String>()
            products.forEach { product ->
                val cleanName = product.name.trim()
                val normalizedName = normalizeProductName(cleanName)
                val barcode = product.barcode?.trim()?.takeIf { it.isNotBlank() }
                if (!FoodImportPolicy.isImportable(product)) {
                    duplicates++
                    return@forEach
                }
                val batchKey = FoodImportPolicy.batchKey(product)
                if (!seenBatchKeys.add(batchKey)) {
                    duplicates++
                    return@forEach
                }
                val nameIdentity = FoodImportPolicy.nameIdentityKey(cleanName, product.brand, product.stores)
                val matchedId = barcode?.let(byBarcode::get)
                    ?: nameIdentity?.let(byName::get)
                val values = ContentValues().apply {
                    put("name", cleanName)
                    put("calories", product.caloriesPer100)
                    put("protein", product.proteinPer100)
                    put("fat", product.fatPer100)
                    put("carbohydrates", product.carbohydratesPer100)
                    // Missing optional provider fields must not erase richer local catalogue data.
                    product.unitWeightGrams?.let { put("unit_weight_grams", it) }
                    barcode?.let { put("barcode", it) }
                    put("nutrition_basis", product.nutritionBasis.name)
                    product.densityGramsPerMl?.let { put("density_grams_per_ml", it) }
                    encodeNutrientProfile(product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
                    product.brand?.takeIf { it.isNotBlank() }?.let { put("brand", it) }
                    product.stores?.takeIf { it.isNotBlank() }?.let { put("stores", it) }
                }
                if (matchedId != null) {
                    if (!updateExisting) {
                        duplicates++
                    } else {
                        try {
                            if (db.update(TABLE_PRODUCTS, values, "id = ?", arrayOf(matchedId)) == 1) {
                                updated++
                                byName.entries.removeAll { it.value == matchedId }
                                byBarcode.entries.removeAll { it.value == matchedId }
                                val previous = existingById[matchedId]
                                val effectiveBarcode = barcode ?: previous?.barcode
                                val effectiveBrand = product.brand?.takeIf { it.isNotBlank() } ?: previous?.brand
                                val effectiveStores = product.stores?.takeIf { it.isNotBlank() } ?: previous?.stores
                                val updatedRow = ExistingProduct(matchedId, cleanName, effectiveBarcode, effectiveBrand, effectiveStores)
                                existingById[matchedId] = updatedRow
                                FoodImportPolicy.nameIdentityKey(cleanName, effectiveBrand, effectiveStores)
                                    ?.let { byName[it] = matchedId }
                                effectiveBarcode?.takeIf { it.isNotBlank() }?.let { byBarcode[it] = matchedId }
                            } else duplicates++
                        } catch (_: android.database.sqlite.SQLiteConstraintException) {
                            duplicates++
                        }
                    }
                } else {
                    values.put("id", product.id.ifBlank { UUID.randomUUID().toString() })
                    try {
                        if (db.insertWithOnConflict(TABLE_PRODUCTS, null, values, SQLiteDatabase.CONFLICT_IGNORE) == -1L) {
                            duplicates++
                        } else {
                            inserted++
                            val id = values.getAsString("id")
                            val insertedRow = ExistingProduct(id, cleanName, barcode, product.brand, product.stores)
                            existingById[id] = insertedRow
                            FoodImportPolicy.nameIdentityKey(cleanName, product.brand, product.stores)
                                ?.let { byName[it] = id }
                            barcode?.takeIf { it.isNotBlank() }?.let { byBarcode[it] = id }
                        }
                    } catch (_: android.database.sqlite.SQLiteException) {
                        duplicates++
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return ProductBulkImportResult(inserted, duplicates, updated)
    }

    private fun normalizeProductName(value: String): String =
        Normalizer.normalize(value.trim().lowercase(Locale.ROOT).replace('ł', 'l'), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    fun insertProduct(product: FoodProduct): Boolean {
        if (!FoodImportPolicy.isImportable(product)) return false
        val values = ContentValues().apply {
            put("id", product.id.ifBlank { UUID.randomUUID().toString() })
            put("name", product.name.trim())
            put("calories", product.caloriesPer100)
            put("protein", product.proteinPer100)
            put("fat", product.fatPer100)
            put("carbohydrates", product.carbohydratesPer100)
            if (product.unitWeightGrams == null) putNull("unit_weight_grams") else put("unit_weight_grams", product.unitWeightGrams)
            if (product.barcode == null) putNull("barcode") else put("barcode", product.barcode)
            put("nutrition_basis", product.nutritionBasis.name)
            if (product.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", product.densityGramsPerMl)
            encodeNutrientProfile(product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
            product.brand?.takeIf { it.isNotBlank() }?.let { put("brand", it) }
            product.stores?.takeIf { it.isNotBlank() }?.let { put("stores", it) }
        }
        return try {
            writableDatabase.insertWithOnConflict(
                TABLE_PRODUCTS, null, values, SQLiteDatabase.CONFLICT_IGNORE
            ) != -1L
        } catch (_: android.database.sqlite.SQLiteException) {
            false
        }
    }

    /** Updates catalogue values only; journal snapshots remain unchanged. */
    fun updateProduct(product: FoodProduct): Boolean {
        if (!FoodImportPolicy.isImportable(product)) return false
        val values = ContentValues().apply {
            put("name", product.name.trim())
            put("calories", product.caloriesPer100)
            put("protein", product.proteinPer100)
            put("fat", product.fatPer100)
            put("carbohydrates", product.carbohydratesPer100)
            if (product.unitWeightGrams == null) putNull("unit_weight_grams") else put("unit_weight_grams", product.unitWeightGrams)
            if (product.barcode == null) putNull("barcode") else put("barcode", product.barcode)
            put("nutrition_basis", product.nutritionBasis.name)
            if (product.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", product.densityGramsPerMl)
                    encodeNutrientProfile(product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
            val nutrientJson = encodeNutrientProfile(product.nutrientProfile)
            if (nutrientJson == null) putNull("nutrient_profile_json") else put("nutrient_profile_json", nutrientJson)
            product.brand?.takeIf { it.isNotBlank() }?.let { put("brand", it) }
            product.stores?.takeIf { it.isNotBlank() }?.let { put("stores", it) }
        }
        return try {
            writableDatabase.update(
                TABLE_PRODUCTS, values, "id = ?", arrayOf(product.id)
            ) == 1
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            false
        }
    }

    private fun createPortionsTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS $TABLE_PORTIONS (
                id TEXT PRIMARY KEY NOT NULL,
                product_id TEXT NOT NULL,
                name TEXT NOT NULL,
                amount REAL NOT NULL CHECK(amount > 0),
                UNIQUE(product_id, name)
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_portions_product ON $TABLE_PORTIONS(product_id)")
    }

    fun savePortion(productId: String, name: String, amount: Double): Boolean {
        val cleanProductId = productId.trim()
        val cleanName = name.filterNot(Char::isISOControl).trim().replace(Regex("\\s+"), " ")
        if (cleanProductId.isBlank() || cleanProductId.length > 128 ||
            cleanName.isBlank() || cleanName.length > 40 ||
            !amount.isFinite() || amount !in 0.1..10000.0
        ) return false
        val db = writableDatabase
        return try {
            val existingId = db.query(
                TABLE_PORTIONS, arrayOf("id"), "product_id = ? AND name = ?",
                arrayOf(cleanProductId, cleanName), null, null, null, "1"
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            if (existingId != null) {
                val update = ContentValues().apply { put("amount", amount) }
                db.update(TABLE_PORTIONS, update, "id = ?", arrayOf(existingId)) == 1
            } else {
                val values = ContentValues().apply {
                    put("id", UUID.randomUUID().toString())
                    put("product_id", cleanProductId)
                    put("name", cleanName)
                    put("amount", amount)
                }
                db.insertWithOnConflict(TABLE_PORTIONS, null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L
            }
        } catch (_: android.database.sqlite.SQLiteException) {
            false
        }
    }

    fun getPortions(productId: String): List<SavedFoodPortion> =
        readableDatabase.query(
            TABLE_PORTIONS, arrayOf("id", "product_id", "name", "amount"),
            "product_id = ?", arrayOf(productId), null, null, "name COLLATE NOCASE ASC", "30"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val amount = cursor.getDouble(3)
                    if (amount.isFinite() && amount in 0.1..10000.0) {
                        add(SavedFoodPortion(cursor.getString(0), cursor.getString(1), cursor.getString(2), amount))
                    }
                }
            }
        }

    fun deletePortion(portionId: String): Boolean {
        val cleanId = portionId.trim()
        if (cleanId.isBlank() || cleanId.length > 128) return false
        return writableDatabase.delete(TABLE_PORTIONS, "id = ?", arrayOf(cleanId)) == 1
    }

    /** Copies a complete day as new journal rows in one transaction; source rows are untouched. */
    fun copyEntriesToDate(sourceDate: String, targetDate: String): Int {
        val parsedSource = runCatching { LocalDate.parse(sourceDate) }.getOrNull() ?: return 0
        val parsedTarget = runCatching { LocalDate.parse(targetDate) }.getOrNull() ?: return 0
        if (parsedSource == parsedTarget) return 0
        val normalizedSource = parsedSource.toString()
        val normalizedTarget = parsedTarget.toString()
        val source = getEntriesForDate(normalizedSource)
        if (source.isEmpty()) return 0
        val alreadyPresent = getEntriesForDate(normalizedTarget)
            .groupingBy { Triple(it.product.id, it.meal.name, it.amountGrams) }
            .eachCount().toMutableMap()
        val db = writableDatabase
        var copied = 0
        db.beginTransaction()
        try {
            source.forEach { entry ->
                val key = Triple(entry.product.id, entry.meal.name, entry.amountGrams)
                val existingCount = alreadyPresent[key] ?: 0
                if (existingCount > 0) {
                    alreadyPresent[key] = existingCount - 1
                    return@forEach
                }
                val values = ContentValues().apply {
                    put("id", UUID.randomUUID().toString())
                    put("entry_date", normalizedTarget)
                    put("meal", entry.meal.name)
                    put("product_id", entry.product.id)
                    put("product_name", entry.product.name)
                    put("calories_per_100", entry.product.caloriesPer100)
                    put("protein_per_100", entry.product.proteinPer100)
                    put("fat_per_100", entry.product.fatPer100)
                    put("carbohydrates_per_100", entry.product.carbohydratesPer100)
                    put("amount", entry.amountGrams)
                    put("nutrition_basis", entry.product.nutritionBasis.name)
                    if (entry.product.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", entry.product.densityGramsPerMl)
                    encodeNutrientProfile(entry.product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
                }
                if (db.insertOrThrow(TABLE_ENTRIES, null, values) != -1L) copied++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return copied
    }


    private fun createMealTemplatesTables(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS $TABLE_MEAL_TEMPLATES (
            id TEXT PRIMARY KEY NOT NULL,
            name TEXT NOT NULL COLLATE NOCASE UNIQUE,
            meal TEXT NOT NULL
        )""".trimIndent())
        db.execSQL("""CREATE TABLE IF NOT EXISTS $TABLE_MEAL_TEMPLATE_ITEMS (
            id TEXT PRIMARY KEY NOT NULL,
            template_id TEXT NOT NULL,
            product_id TEXT NOT NULL,
            product_name TEXT NOT NULL,
            calories_per_100 REAL NOT NULL,
            protein_per_100 REAL NOT NULL,
            fat_per_100 REAL NOT NULL,
            carbohydrates_per_100 REAL NOT NULL,
            amount REAL NOT NULL CHECK(amount > 0),
            nutrition_basis TEXT NOT NULL DEFAULT 'GRAMS',
            density_grams_per_ml REAL,
            nutrient_profile_json TEXT
        )""".trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_meal_template_items_parent ON $TABLE_MEAL_TEMPLATE_ITEMS(template_id)")
    }

    fun saveMealTemplate(name: String, meal: MealType, entries: List<FoodEntry>): Boolean {
        val cleanName = name.filterNot(Char::isISOControl).trim().replace(Regex("\\s+"), " ")
        if (cleanName.isBlank() || cleanName.length > 60 || entries.isEmpty() || entries.size > 40 ||
            entries.any { !it.amountGrams.isFinite() || it.amountGrams !in 0.1..10000.0 }
        ) return false
        val db = writableDatabase
        val templateId = UUID.randomUUID().toString()
        db.beginTransaction()
        try {
            val header = ContentValues().apply { put("id", templateId); put("name", cleanName); put("meal", meal.name) }
            if (db.insertWithOnConflict(TABLE_MEAL_TEMPLATES, null, header, SQLiteDatabase.CONFLICT_IGNORE) == -1L) return false
            entries.forEach { entry ->
                val item = ContentValues().apply {
                    put("id", UUID.randomUUID().toString()); put("template_id", templateId)
                    put("product_id", entry.product.id); put("product_name", entry.product.name)
                    put("calories_per_100", entry.product.caloriesPer100); put("protein_per_100", entry.product.proteinPer100)
                    put("fat_per_100", entry.product.fatPer100); put("carbohydrates_per_100", entry.product.carbohydratesPer100)
                    put("amount", entry.amountGrams)
                    put("nutrition_basis", entry.product.nutritionBasis.name)
                    if (entry.product.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", entry.product.densityGramsPerMl)
                    encodeNutrientProfile(entry.product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
                }
                db.insertOrThrow(TABLE_MEAL_TEMPLATE_ITEMS, null, item)
            }
            db.setTransactionSuccessful()
            return true
        } finally { db.endTransaction() }
    }

    fun getMealTemplates(): List<SavedMealTemplate> {
        val grouped = linkedMapOf<String, Triple<String, String, MutableList<SavedMealTemplateItem>>>()
        readableDatabase.rawQuery(
            """SELECT t.id, t.name, t.meal, i.product_id, i.product_name,
                i.calories_per_100, i.protein_per_100, i.fat_per_100,
                i.carbohydrates_per_100, i.amount, i.nutrition_basis,
                i.density_grams_per_ml, i.nutrient_profile_json
                FROM $TABLE_MEAL_TEMPLATES t
                LEFT JOIN $TABLE_MEAL_TEMPLATE_ITEMS i ON i.template_id = t.id
                ORDER BY t.name COLLATE NOCASE ASC, i.rowid ASC""".trimIndent(),
            null
        ).use { rows ->
            while (rows.moveToNext()) {
                val id = rows.getString(0)
                val mealName = rows.getString(2)
                val target = grouped.getOrPut(id) {
                    Triple(rows.getString(1), mealName, mutableListOf())
                }.third
                if (!rows.isNull(3)) {
                    val product = FoodProduct(
                        id = rows.getString(3),
                        name = rows.getString(4),
                        caloriesPer100 = rows.getDouble(5),
                        proteinPer100 = rows.getDouble(6),
                        fatPer100 = rows.getDouble(7),
                        carbohydratesPer100 = rows.getDouble(8),
                        nutritionBasis = runCatching { NutritionBasis.valueOf(rows.getString(10)) }
                            .getOrDefault(NutritionBasis.GRAMS),
                        densityGramsPerMl = if (rows.isNull(11)) null else rows.getDouble(11),
                        nutrientProfile = decodeNutrientProfile(rows.getString(12))
                    )
                    target.add(SavedMealTemplateItem(product, rows.getDouble(9)))
                }
            }
        }
        return grouped.map { (id, data) ->
            val meal = runCatching { MealType.valueOf(data.second) }.getOrDefault(MealType.SNACK)
            SavedMealTemplate(id, data.first, meal, data.third)
        }
    }

    /**
     * Imports a batch in one SQLite transaction. Existing names are either preserved or replaced,
     * and no partially imported batch is committed if a row fails validation or insertion.
     */
    fun importMealTemplates(templates: List<SavedMealTemplate>, replaceExisting: Boolean): Pair<Int, Int> {
        if (templates.isEmpty()) return 0 to 0
        val db = writableDatabase
        var imported = 0
        var skipped = 0
        db.beginTransaction()
        try {
            templates.forEach { template ->
                require(template.name.isNotBlank() && template.name.length <= 100)
                require(template.items.isNotEmpty())
                val existingId = db.query(
                    TABLE_MEAL_TEMPLATES, arrayOf("id"), "name = ?",
                    arrayOf(template.name.trim()), null, null, null
                ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                if (existingId != null && !replaceExisting) {
                    skipped++
                } else {
                    if (existingId != null) {
                        db.delete(TABLE_MEAL_TEMPLATE_ITEMS, "template_id = ?", arrayOf(existingId))
                        db.delete(TABLE_MEAL_TEMPLATES, "id = ?", arrayOf(existingId))
                    }
                    val id = UUID.randomUUID().toString()
                    val header = ContentValues().apply {
                        put("id", id); put("name", template.name.trim()); put("meal", template.meal.name)
                    }
                    db.insertOrThrow(TABLE_MEAL_TEMPLATES, null, header)
                    template.items.forEach { item ->
                        val p = item.product
                        require(item.amountGrams.isFinite() && item.amountGrams in 0.01..100000.0)
                        val values = ContentValues().apply {
                            put("id", UUID.randomUUID().toString()); put("template_id", id)
                            put("product_id", p.id); put("product_name", p.name)
                            put("calories_per_100", p.caloriesPer100); put("protein_per_100", p.proteinPer100)
                            put("fat_per_100", p.fatPer100); put("carbohydrates_per_100", p.carbohydratesPer100)
                            put("amount", item.amountGrams); put("nutrition_basis", p.nutritionBasis.name)
                            if (p.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", p.densityGramsPerMl)
                            encodeNutrientProfile(p.nutrientProfile)?.let { put("nutrient_profile_json", it) }
                        }
                        db.insertOrThrow(TABLE_MEAL_TEMPLATE_ITEMS, null, values)
                    }
                    imported++
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return imported to skipped
    }

    fun deleteMealTemplate(templateId: String): Boolean {
        val cleanId = templateId.trim()
        if (cleanId.isBlank() || cleanId.length > 128) return false
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_MEAL_TEMPLATE_ITEMS, "template_id = ?", arrayOf(cleanId))
            val deleted = db.delete(TABLE_MEAL_TEMPLATES, "id = ?", arrayOf(cleanId)) == 1
            db.setTransactionSuccessful()
            return deleted
        } finally { db.endTransaction() }
    }

    /** Renames a saved meal template without touching its immutable nutrition items. */
    fun renameMealTemplate(templateId: String, newName: String): Boolean {
        val cleanId = templateId.trim()
        val cleanName = newName.filterNot(Char::isISOControl).trim().replace(Regex("\\s+"), " ")
        if (cleanId.isBlank() || cleanId.length > 128 || cleanName.isBlank() || cleanName.length > 60) return false
        return try {
            val values = ContentValues().apply { put("name", cleanName) }
            writableDatabase.update(
                TABLE_MEAL_TEMPLATES,
                values,
                "id = ?",
                arrayOf(cleanId)
            ) == 1
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            false
        }
    }

    fun applyMealTemplate(
        template: SavedMealTemplate,
        date: String,
        servings: Double = 1.0,
        targetMeal: MealType = template.meal
    ): Int {
        if (!JournalEntryInputValidator.isValidDate(date) ||
            template.items.isEmpty() || template.items.size > 40 ||
            !servings.isFinite() || servings !in 0.1..100.0
        ) return 0
        if (template.items.any { item ->
                val scaledAmount = item.amountGrams * servings
                !item.amountGrams.isFinite() || item.amountGrams <= 0.0 ||
                    !scaledAmount.isFinite() || !JournalEntryInputValidator.isValidAmount(scaledAmount)
            }) return 0
        val db = writableDatabase
        var inserted = 0
        db.beginTransaction()
        try {
            template.items.forEach { item ->
                val values = ContentValues().apply {
                    put("id", UUID.randomUUID().toString()); put("entry_date", date); put("meal", targetMeal.name)
                    put("product_id", item.product.id); put("product_name", item.product.name)
                    put("calories_per_100", item.product.caloriesPer100); put("protein_per_100", item.product.proteinPer100)
                    put("fat_per_100", item.product.fatPer100); put("carbohydrates_per_100", item.product.carbohydratesPer100)
                    put("amount", item.amountGrams * servings)
                    put("nutrition_basis", item.product.nutritionBasis.name)
                    if (item.product.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", item.product.densityGramsPerMl)
                    encodeNutrientProfile(item.product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
                }
                db.insertOrThrow(TABLE_ENTRIES, null, values)
                inserted++
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        return inserted
    }

    fun setFavorite(productId: String, favorite: Boolean): Boolean {
        val cleanId = productId.trim()
        if (cleanId.isBlank() || cleanId.length > 128) return false
        val values = ContentValues().apply { put("favorite", if (favorite) 1 else 0) }
        return writableDatabase.update(TABLE_PRODUCTS, values, "id = ?", arrayOf(cleanId)) == 1
    }

    fun isFavorite(productId: String): Boolean =
        readableDatabase.query(
            TABLE_PRODUCTS, arrayOf("favorite"), "id = ?", arrayOf(productId),
            null, null, null
        ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 1 }

    fun getFavoriteProductIds(): Set<String> =
        readableDatabase.query(
            TABLE_PRODUCTS, arrayOf("id"), "favorite = 1", null,
            null, null, null
        ).use { cursor ->
            buildSet {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }

    fun insertEntry(entry: FoodEntry, date: String): Boolean {
        if (!JournalEntryInputValidator.isValidEntry(entry.amountGrams, date)) return false
        val product = entry.product
        val values = ContentValues().apply {
            put("id", entry.id)
            put("entry_date", date)
            put("meal", entry.meal.name)
            put("product_id", product.id)
            put("product_name", product.name)
            put("calories_per_100", product.caloriesPer100)
            put("protein_per_100", product.proteinPer100)
            put("fat_per_100", product.fatPer100)
            put("carbohydrates_per_100", product.carbohydratesPer100)
            put("amount", entry.amountGrams)
            put("nutrition_basis", product.nutritionBasis.name)
            if (product.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", product.densityGramsPerMl)
                    encodeNutrientProfile(product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
        }
        return try {
            writableDatabase.insertWithOnConflict(
                TABLE_ENTRIES, null, values, SQLiteDatabase.CONFLICT_ABORT
            ) != -1L
        } catch (_: android.database.sqlite.SQLiteException) {
            false
        }
    }

    /** Saves every ingredient of a suggested dish as one transaction, or saves none of them. */
    fun insertEntriesAtomically(entries: List<FoodEntry>, date: String): Boolean {
        if (entries.isEmpty() || entries.size > 40 || !JournalEntryInputValidator.isValidDate(date) ||
            entries.any { !JournalEntryInputValidator.isValidAmount(it.amountGrams) }
        ) return false
        val db = writableDatabase
        return try {
            db.beginTransaction()
            try {
                entries.forEach { entry ->
                    val product = entry.product
                    val values = ContentValues().apply {
                        put("id", entry.id)
                        put("entry_date", date)
                        put("meal", entry.meal.name)
                        put("product_id", product.id)
                        put("product_name", product.name)
                        put("calories_per_100", product.caloriesPer100)
                        put("protein_per_100", product.proteinPer100)
                        put("fat_per_100", product.fatPer100)
                        put("carbohydrates_per_100", product.carbohydratesPer100)
                        put("amount", entry.amountGrams)
                        put("nutrition_basis", product.nutritionBasis.name)
                        if (product.densityGramsPerMl == null) putNull("density_grams_per_ml") else put("density_grams_per_ml", product.densityGramsPerMl)
                    encodeNutrientProfile(product.nutrientProfile)?.let { put("nutrient_profile_json", it) }
                    }
                    check(db.insertWithOnConflict(TABLE_ENTRIES, null, values, SQLiteDatabase.CONFLICT_ABORT) != -1L) {
                        "Nie udało się zapisać wszystkich składników dania."
                    }
                }
                db.setTransactionSuccessful()
                true
            } finally {
                db.endTransaction()
            }
        } catch (_: android.database.sqlite.SQLiteException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun getEntriesForDate(date: String): List<FoodEntry> {
        val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull() ?: return emptyList()
        if (parsedDate.toString() != date) return emptyList()
        return readableDatabase.query(
            TABLE_ENTRIES,
            arrayOf(
                "id", "meal", "product_id", "product_name", "calories_per_100",
                "protein_per_100", "fat_per_100", "carbohydrates_per_100", "amount", "nutrition_basis", "density_grams_per_ml",
                "nutrient_profile_json"
            ),
            "entry_date = ?", arrayOf(date), null, null, "rowid ASC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val amount = cursor.getDouble(8)
                    if (!JournalEntryInputValidator.isValidAmount(amount)) continue
                    val meal = runCatching { MealType.valueOf(cursor.getString(1)) }
                        .getOrDefault(MealType.SNACK)
                    val product = FoodProduct(
                        id = cursor.getString(2),
                        name = cursor.getString(3),
                        caloriesPer100 = cursor.getDouble(4),
                        proteinPer100 = cursor.getDouble(5),
                        fatPer100 = cursor.getDouble(6),
                        carbohydratesPer100 = cursor.getDouble(7),
                        nutritionBasis = runCatching { NutritionBasis.valueOf(cursor.getString(9)) }.getOrDefault(NutritionBasis.GRAMS),
                        densityGramsPerMl = if (cursor.isNull(10)) null else cursor.getDouble(10),
                        nutrientProfile = decodeNutrientProfile(cursor.getString(11))
                    )
                    add(FoodEntry(cursor.getString(0), product, amount, meal))
                }
            }
        }
    }

    fun updateEntryAmount(entryId: String, amount: Double): Boolean {
        val cleanId = entryId.trim()
        if (cleanId.isBlank() || cleanId.length > 128 ||
            !amount.isFinite() || !JournalEntryInputValidator.isValidAmount(amount)
        ) return false
        val values = ContentValues().apply { put("amount", amount) }
        return writableDatabase.update(TABLE_ENTRIES, values, "id = ?", arrayOf(cleanId)) == 1
    }

    fun deleteEntry(entryId: String): Boolean {
        val cleanId = entryId.trim()
        if (cleanId.isBlank() || cleanId.length > 128) return false
        return writableDatabase.delete(TABLE_ENTRIES, "id = ?", arrayOf(cleanId)) == 1
    }

    /** Loads journal snapshots for an inclusive ISO-8601 date range. */
    fun getEntriesBetweenDates(fromDate: String, throughDate: String): Map<String, List<FoodEntry>> {
        val from = runCatching { LocalDate.parse(fromDate) }.getOrNull()
            ?: throw IllegalArgumentException("Nieprawidłowa data początkowa.")
        val through = runCatching { LocalDate.parse(throughDate) }.getOrNull()
            ?: throw IllegalArgumentException("Nieprawidłowa data końcowa.")
        require(from.toString() == fromDate && through.toString() == throughDate) {
            "Daty muszą mieć format RRRR-MM-DD."
        }
        require(!through.isBefore(from)) { "Start date must not be after end date." }
        require(java.time.temporal.ChronoUnit.DAYS.between(from, through) <= 730) {
            "Zakres historii nie może przekraczać 2 lat."
        }
        val grouped = linkedMapOf<String, MutableList<FoodEntry>>()
        readableDatabase.query(
            TABLE_ENTRIES,
            arrayOf(
                "entry_date", "id", "meal", "product_id", "product_name",
                "calories_per_100", "protein_per_100", "fat_per_100",
                "carbohydrates_per_100", "amount", "nutrition_basis", "density_grams_per_ml", "nutrient_profile_json"
            ),
            "entry_date >= ? AND entry_date <= ?",
            arrayOf(fromDate, throughDate),
            null, null, "entry_date ASC, rowid ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val date = cursor.getString(0)
                val meal = runCatching { MealType.valueOf(cursor.getString(2)) }
                    .getOrDefault(MealType.SNACK)
                val product = FoodProduct(
                    id = cursor.getString(3),
                    name = cursor.getString(4),
                    caloriesPer100 = cursor.getDouble(5),
                    proteinPer100 = cursor.getDouble(6),
                    fatPer100 = cursor.getDouble(7),
                    carbohydratesPer100 = cursor.getDouble(8),
                    nutritionBasis = runCatching { NutritionBasis.valueOf(cursor.getString(10)) }.getOrDefault(NutritionBasis.GRAMS),
                    densityGramsPerMl = if (cursor.isNull(11)) null else cursor.getDouble(11),
                    nutrientProfile = decodeNutrientProfile(cursor.getString(12))
                )
                val entry = FoodEntry(cursor.getString(1), product, cursor.getDouble(9), meal)
                grouped.getOrPut(date) { mutableListOf() }.add(entry)
            }
        }
        return grouped
    }

    fun hasSavedDailyGoals(): Boolean = readableDatabase.query(
        TABLE_GOALS, arrayOf("id"), "id = 1", null, null, null, null
    ).use { it.moveToFirst() }

    fun getDailyGoals(): DailyGoals =
        readableDatabase.query(
            TABLE_GOALS,
            arrayOf("calories", "protein", "fat", "carbohydrates"),
            "id = 1", null, null, null, null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                DailyGoals(
                    caloriesKcal = cursor.getInt(0),
                    proteinGrams = cursor.getDouble(1),
                    fatGrams = cursor.getDouble(2),
                    carbohydratesGrams = cursor.getDouble(3)
                )
            } else DailyGoals()
        }

    fun saveDailyGoals(goals: DailyGoals) {
        require(goals.isValid())
        val values = ContentValues().apply {
            put("id", 1)
            put("calories", goals.caloriesKcal)
            put("protein", goals.proteinGrams)
            put("fat", goals.fatGrams)
            put("carbohydrates", goals.carbohydratesGrams)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_GOALS, null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    companion object {
        private const val DATABASE_NAME = "micha_krzycha_food.db"
        private const val DATABASE_VERSION = 18
        private const val TABLE_PRODUCTS = "food_products"
        private const val TABLE_ENTRIES = "food_entries"
        private const val TABLE_GOALS = "daily_goals"
        private const val TABLE_PORTIONS = "saved_portions"
        private const val TABLE_MEAL_TEMPLATES = "meal_templates"
        private const val TABLE_MEAL_TEMPLATE_ITEMS = "meal_template_items"
        private const val TABLE_USER_PROFILE = "user_profile"
        private const val TABLE_BODY_WEIGHT = "body_weight_entries"
        private const val TABLE_CREATINE_LOG = "creatine_supplement_log"
        // Legacy names are retained only so the v11 migration can drop old hydration tables.
        private const val TABLE_WATER_ENTRIES = "water_entries"
        private const val TABLE_WATER_GOAL = "water_goal"
    }
}
