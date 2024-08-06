package com.elkanah.horizonpaywiderpay.etlutil

import android.app.Application
import android.content.ContentValues.TAG
import android.content.Context
import android.os.IBinder
import android.os.RemoteException
import android.util.Log
import com.cioccarellia.ksprefs.KsPrefs
import com.cioccarellia.ksprefs.config.EncryptionType
import com.cioccarellia.ksprefs.config.model.AutoSavePolicy
import com.cioccarellia.ksprefs.config.model.CommitStrategy
import com.cioccarellia.ksprefs.config.model.KeySize
import com.elkanah.horizonpaywiderpay.BuildConfig
import com.elkanah.horizonpaywiderpay.DeviceHelper
import com.elkanah.horizonpaywiderpay.MyApplication
import com.horizonpay.smartpossdk.PosAidlDeviceServiceUtil
import com.horizonpay.smartpossdk.aidl.IAidlDevice


class FlatFile : Application() {
    companion object {
        // Initialize appContext with a nullable type and provide a default context if needed
        private var _appContext: Context? = null
        val appContext: Context
            get() = _appContext ?: throw UninitializedPropertyAccessException("App context has not been initialized")

        // Initialize prefs lazily to ensure appContext is properly initialized
        val prefs by lazy {
            KsPrefs(appContext) {
                // Configuration Parameters Lambda
                encryptionType = EncryptionType.AesEcb(BuildConfig.API_KEY, KeySize.SIZE_256_BITS)
                autoSave = AutoSavePolicy.AUTOMATIC
                mode = MODE_PRIVATE
                commitStrategy = CommitStrategy.COMMIT
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        // Set the application context
        _appContext = this
    }

}

