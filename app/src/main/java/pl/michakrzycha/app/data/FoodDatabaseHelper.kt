package pl.michakrzycha.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

/**
 * Local SQLite catalogue. No account, network access or external service is required.
 * Product nutrition is stored per 100 g / 100 ml.
 */
class FoodDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE $TABLE_PRODUCTS (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                calories REAL NOT NULL,
                protein REAL NOT NULL,
                fat REAL NOT NULL,
                carbohydrates REAL NOT NULL,
                favorite INTEGER NOT NULL DEFAULT 0
            )""".trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema changes must use explicit migrations to preserve user data.
    }

    fun getAllProducts(): List<FoodProduct> = readableDatabase.query(
        TABLE_PRODUCTS,
        arrayOf("id", "name", "calories", "protein", "fat", "carbohydrates"),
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
                        carbohydratesPer100 = cursor.getDouble(5)
                    )
                )
            }
        }
    }

    fun insertProduct(product: FoodProduct): Boolean {
        val values = ContentValues().apply {
            put("id", product.id.ifBlank { UUID.randomUUID().toString() })
            put("name", product.name.trim())
            put("calories", product.caloriesPer100)
            put("protein", product.proteinPer100)
            put("fat", product.fatPer100)
            put("carbohydrates", product.carbohydratesPer100)
        }
        return writableDatabase.insertWithOnConflict(
            TABLE_PRODUCTS, null, values, SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    fun setFavorite(productId: String, favorite: Boolean) {
        val values = ContentValues().apply { put("favorite", if (favorite) 1 else 0) }
        writableDatabase.update(TABLE_PRODUCTS, values, "id = ?", arrayOf(productId))
    }

    fun isFavorite(productId: String): Boolean =
        readableDatabase.query(
            TABLE_PRODUCTS, arrayOf("favorite"), "id = ?", arrayOf(productId),
            null, null, null
        ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 1 }

    companion object {
        private const val DATABASE_NAME = "micha_krzycha_food.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_PRODUCTS = "food_products"
    }
}
