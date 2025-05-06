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
        Stores::class,
        InventoryProductCategory::class,
        InventoryProducts::class,
        Sales::class,
        SalesItem::class
    ],
    version = 9,
    exportSchema = true
)
abstract class WiderpayLocalDB : RoomDatabase() {

    abstract val widerpayDAO: WiderpayDAO

    companion object {
        @Volatile
        private var INSTANCE: WiderpayLocalDB? = null

        fun getInstance(context: Context): WiderpayLocalDB {
            synchronized(this) {
                val password = "" // BuildConfig.API_KEY
                val supportFactory = SupportFactory(SQLiteDatabase.getBytes(password.toCharArray()))
                return INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WiderpayLocalDB::class.java,
                    "widerpay_v6.db"
                ).openHelperFactory(supportFactory)
                    .addMigrations(MIGRATION_8_9)
                    .build().also { INSTANCE = it }
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {

                // Add missing column to InventoryProducts if not already there
                //database.execSQL("ALTER TABLE InventoryProducts ADD COLUMN productQuantity INTEGER NOT NULL DEFAULT 0")

                // Add storeID column to InventoryProducts
                database.execSQL("ALTER TABLE InventoryProducts ADD COLUMN storeID TEXT NOT NULL DEFAULT ''")

                // Add storeID column to InventoryProductCategory
                database.execSQL("ALTER TABLE InventoryProductCategory ADD COLUMN storeID TEXT NOT NULL DEFAULT ''")

                // Add storeID column to Sales
                database.execSQL("ALTER TABLE Sales ADD COLUMN storeID TEXT NOT NULL DEFAULT ''")

                // Create new Stores table
                database.execSQL("""
            CREATE TABLE IF NOT EXISTS Stores (
                storeID TEXT PRIMARY KEY NOT NULL,
                storeName TEXT NOT NULL,
                storeLocation TEXT NOT NULL,
                ownerID TEXT NOT NULL
            )
        """)

                // Create Sales table (if not exists, already included)
                database.execSQL("""
            CREATE TABLE IF NOT EXISTS Sales (
                saleID TEXT PRIMARY KEY NOT NULL,
                customerID TEXT NOT NULL,
                saleDate INTEGER NOT NULL,
                paymentMethod TEXT NOT NULL,
                paymentStatus TEXT NOT NULL,
                paymentResponse TEXT,
                totalAmount REAL NOT NULL,
                discount REAL NOT NULL,
                vat REAL NOT NULL,
                amountPaid REAL NOT NULL,
                changeGiven REAL NOT NULL,
                saleNote TEXT,
                storeID TEXT NOT NULL DEFAULT ''
            )
        """)

                // Create SalesItem table (if not exists, already included)
                database.execSQL("""
            CREATE TABLE IF NOT EXISTS SalesItem (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                saleID TEXT NOT NULL,
                productID TEXT NOT NULL,
                productName TEXT NOT NULL,
                productPrice REAL NOT NULL,
                quantity INTEGER NOT NULL,
                totalAmount REAL NOT NULL,
                productImage TEXT,
                FOREIGN KEY(saleID) REFERENCES Sales(saleID) ON DELETE CASCADE
            )
        """)
            }
        }

    }
}