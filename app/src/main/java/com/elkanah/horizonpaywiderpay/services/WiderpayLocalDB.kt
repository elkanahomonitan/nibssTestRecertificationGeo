package com.elkanah.horizonpaywiderpay.services

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.elkanah.horizonpaywiderpay.models.*
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory

@Database(
    entities = [
        Registration::class, Banks_entity::class, Transaction_History::class,
        CustomerAccountDetail::class, VasBillerGroup::class, VasBillerFromGroup::class,
        VasProductFromBiller::class, VasCustomerBase::class,
        InventoryProductCategory::class,
        InventoryProducts::class
    ],
    exportSchema = true,
    version = 6 // ✅ Correct versioning
)
abstract class WiderpayLocalDB : RoomDatabase() {

    abstract val widerpayDAO: WiderpayDAO

    companion object {
        @Volatile
        private var INSTANCE: WiderpayLocalDB? = null

        fun getInstance(context: Context): WiderpayLocalDB {
            synchronized(this) {
                val password: String = "" // BuildConfig.API_KEY
                val supportFactory = SupportFactory(SQLiteDatabase.getBytes(password.toCharArray()))
                var instance = INSTANCE
                if (instance == null) {
                    instance = Room.databaseBuilder(
                        context.applicationContext,
                        WiderpayLocalDB::class.java,
                        "widerpay_v6.db" // ✅ Change DB file if debugging
                    ).openHelperFactory(supportFactory)
                        .addMigrations(MIGRATION_5_6) // ✅ Ensure migration is included
                        .build()
                }
                return instance
            }
        }

        // ✅ Migration from version 5 → 6 (fix InventoryProducts)
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // 1. Create InventoryProductCategory if not exists
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS InventoryProductCategory (
                        productCategoryID INTEGER PRIMARY KEY NOT NULL,
                        customerId TEXT NOT NULL,
                        categoryName TEXT NOT NULL
                    )
                """)

                // 2. Recreate InventoryProducts with proper schema
                database.execSQL("DROP TABLE IF EXISTS InventoryProducts")

                database.execSQL("""
                    CREATE TABLE InventoryProducts (
                        productID INTEGER PRIMARY KEY NOT NULL,
                        productRef TEXT NOT NULL,
                        productCategoryID INTEGER NOT NULL,
                        customerID TEXT NOT NULL,
                        productName TEXT NOT NULL,
                        productCostPrice REAL NOT NULL,
                        productSellingPrice REAL NOT NULL,
                        productLowQuantity INTEGER NOT NULL,
                        productImage TEXT,
                        productStatus INTEGER NOT NULL,
                        productDateAdded INTEGER NOT NULL,
                        productDateModified INTEGER NOT NULL,
                        FOREIGN KEY(productCategoryID) 
                            REFERENCES InventoryProductCategory(productCategoryID) 
                            ON DELETE CASCADE
                    )
                """)
            }
        }
    }
}