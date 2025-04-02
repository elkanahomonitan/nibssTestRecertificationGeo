package com.elkanah.horizonpaywiderpay.screenplash

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.elkanah.horizonpaywiderpay.LoginActivity
import com.elkanah.horizonpaywiderpay.R
import com.google.firebase.FirebaseApp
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