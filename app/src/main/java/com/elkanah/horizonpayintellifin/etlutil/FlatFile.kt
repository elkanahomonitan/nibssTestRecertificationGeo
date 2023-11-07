package com.elkanah.horizonpayintellifin.etlutil

import android.app.Application
import android.content.Context
import com.cioccarellia.ksprefs.KsPrefs
import com.cioccarellia.ksprefs.config.EncryptionType
import com.cioccarellia.ksprefs.config.model.AutoSavePolicy
import com.cioccarellia.ksprefs.config.model.CommitStrategy
import com.cioccarellia.ksprefs.config.model.KeySize

class FlatFile : Application() {
    companion object {
        lateinit var appContext: Context
        //private val aes = EncryptionType.AesEcb(BuildConfig.API_KEY, KeySize.SIZE_256_BITS)
        private val aes = EncryptionType.AesEcb("", KeySize.SIZE_256_BITS)
        val prefs by lazy { KsPrefs(appContext)
        {
            // Configuration Parameters Lambda
            encryptionType = aes
            autoSave = AutoSavePolicy.AUTOMATIC
            mode = MODE_PRIVATE
            commitStrategy = CommitStrategy.COMMIT
        }
        }
    }

    override fun onCreate() {
        super.onCreate()
        appContext = this
    }
}