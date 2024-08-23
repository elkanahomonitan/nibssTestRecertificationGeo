package com.elkanah.horizonpaywiderpay.screenplash

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import com.elkanah.horizonpaywiderpay.HomeActivity
import com.elkanah.horizonpaywiderpay.LoginActivity
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.WPConvars
import kotlinx.coroutines.*

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        CoroutineScope(Dispatchers.IO).launch {
            delay(1500)
            withContext(Dispatchers.Main) {

                    startActivity(Intent(this@SplashActivity, LoginActivity::class.java))
                    finish()
            }
        }

        if (supportActionBar != null) {
            supportActionBar!!.hide()
        }


    }
}