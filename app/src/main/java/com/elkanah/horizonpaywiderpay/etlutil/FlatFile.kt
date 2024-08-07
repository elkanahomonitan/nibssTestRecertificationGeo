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
        private var _appContext: Context? = null
        val appContext: Context
            get() = _appContext ?: throw UninitializedPropertyAccessException("App context has not been initialized")

        val prefs by lazy {
            KsPrefs(appContext) {
                encryptionType = EncryptionType.AesEcb(BuildConfig.API_KEY, KeySize.SIZE_256_BITS)
                autoSave = AutoSavePolicy.AUTOMATIC
                mode = Context.MODE_PRIVATE
                commitStrategy = CommitStrategy.COMMIT
            }
        }

        // Ensure this method is public
        @JvmStatic
        fun initialize(app: Application) {
            if (_appContext == null) {
                _appContext = app.applicationContext
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        initialize(this)
    }
}

