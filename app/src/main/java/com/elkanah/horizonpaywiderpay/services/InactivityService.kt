package com.elkanah.horizonpaywiderpay.services

import android.app.Service
import android.content.Intent
import android.os.*
import android.util.Log
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.WPConvars
import java.util.*


class InactivityService : Service() {

    private lateinit var handlerThread: HandlerThread
    private lateinit var handler: Handler

    override fun onCreate() {
        super.onCreate()
        handlerThread = HandlerThread("InactivityThread")
        handlerThread.start()
        handler = Handler(handlerThread.looper)
    }

    private fun logoutUser() {
        // Perform logout action here
        val intent = Intent("logout")
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
        stopSelf()
    }
    private fun logoutUserOne() {
        val intent = Intent("logout_one")
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("MyService", "Service started")
        // Start the inactivity timer
        return try{
            handler.postDelayed(Runnable { logoutUserOne() }, 300000) // 30 seconds 30000 300000 (5 * 60000 = 300000)
            handler.postDelayed(Runnable {logoutUser()}, 360000) // 2 minutes 120000 360000 (6 * 60000 = 360000)
            //return super.onStartCommand(intent, flags, startId)
            START_STICKY
        }catch (ex:Exception){
            START_NOT_STICKY
        }
    }

    override fun onDestroy() {
        // Remove the inactivity timer
        super.onDestroy()
        try{
            handler.removeCallbacksAndMessages(null)
            handlerThread.quitSafely()
            val currentDate = Calendar.getInstance().time
            FlatFile.prefs.push(WPConvars.get_current_time, currentDate)
            Log.d("MyService", "Service stopped")
        }catch (ex:Exception){}
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

}