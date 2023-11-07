package com.elkanah.horizonpayintellifin.services

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.elkanah.horizonpayintellifin.models.*
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory

@Database(entities = [Registration::class, Banks_entity::class, Transaction_History::class, CustomerAccountDetail::class, VasBillerGroup::class, VasBillerFromGroup::class, VasProductFromBiller::class, VasCustomerBase::class], exportSchema = true, version = 3)
abstract class WiderpayLocalDB: RoomDatabase() {

    abstract val widerpayDAO: WiderpayDAO

    companion object {
        @Volatile
        private var INSTANCE: WiderpayLocalDB? = null
        fun getInstance(context: Context): WiderpayLocalDB {
            synchronized(this) {
                val password:String = ""//BuildConfig.API_KEY
                val supportFactory = SupportFactory(SQLiteDatabase.getBytes(password.toCharArray()))
                var instance = INSTANCE
                if (instance == null) {
                    instance = Room.databaseBuilder(
                        context.applicationContext,
                        WiderpayLocalDB::class.java,
                        "widerpay_v5.db"  // note always put .db without that it will not run
                    ).openHelperFactory(supportFactory)
                        .fallbackToDestructiveMigration() // Added by D for Room cannot verify integrity issue also increase version
                        .build()
                }
                return instance
            }
        }
    }
}