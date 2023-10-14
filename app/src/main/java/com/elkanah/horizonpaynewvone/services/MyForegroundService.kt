package com.mecofinder.socketapp

import android.app.*
import android.content.*
import android.net.ConnectivityManager
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaynewvone.R
import com.elkanah.horizonpaynewvone.etlutil.FlatFile
import com.elkanah.horizonpaynewvone.models.WPConvars
import com.elkanah.horizonpaynewvone.repository.DashboardRepository
import com.elkanah.horizonpaynewvone.viewmodels.viewModelEvent.VMEvent
import com.horizonpay.smartpossdk.data.SysConst
import kotlinx.coroutines.*
import java.lang.Runnable
import java.net.URI

class MyForegroundService : Service() {

    private lateinit var webSocketClient: MyWebSocketClient

    private var isWebSocketConnected = false
    private lateinit var serverUri : URI
    private lateinit var handler: Handler
    private lateinit var reconnectRunnable: Runnable

    private lateinit var wakeLock: PowerManager.WakeLock

    private var job: Job? = null
    private lateinit var mproxy: DashboardRepository



    private val networkChangeListener = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val connectivityManager = context?.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val networkInfo = connectivityManager.activeNetworkInfo
            val isConnected = networkInfo != null && networkInfo.isConnected

            if (isConnected && !isWebSocketConnected) {
                // Network is available, and WebSocket is not connected, so attempt reconnection
                connectWebSocket()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        mproxy = DashboardRepository(this)
        val context = applicationContext
        val serverUriString = context.getString(R.string.server_url)
        serverUri = URI(serverUriString)

        // Register the network connectivity listener
        val filter = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)
        registerReceiver(networkChangeListener, filter)

        // Perform any initialization here.
        //connectWebSocket()

        // Acquire a WakeLock to prevent the device from sleeping
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyForegroundService:WakeLock")
        wakeLock.acquire()


        val handlerThread = HandlerThread("ReconnectThread")
        handlerThread.start()
        handler = Handler(handlerThread.looper)
        reconnectRunnable = object : Runnable {
            override fun run() {
                val sharedPref = applicationContext.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
                val retrievedValue = sharedPref.getBoolean(WPConvars.socket_status_status, false)
                if(!retrievedValue){
                    isWebSocketConnected = false
                    println("getWebSocketStatus is $retrievedValue")
                }

                if (!isWebSocketConnected) {
                    connectWebSocket()
                }

                val (isConnected, connectionType) = isNetworkConnected()
                if (isConnected) {
                    // Network is connected, and connectionType contains the type (e.g., "Wi-Fi", "Mobile Data", "Unknown")
                    println("Network is $connectionType and Socket $isWebSocketConnected")
                    mproxy.sharedPreferencesManager.saveString(WPConvars.network_status, "Connected")
                    mproxy.sharedPreferencesManager.saveString(WPConvars.network_type, connectionType)
                } else {
                    // Network is not connected
                    println("Network is not connected and Socket $isWebSocketConnected")
                    isWebSocketConnected = false
                    mproxy.sharedPreferencesManager.saveString(WPConvars.network_status, "Not-Connected")
                    mproxy.sharedPreferencesManager.saveString(WPConvars.network_type, "")
                }


                // Schedule the runnable to run again after 30 seconds
                handler.postDelayed(this, 30000) // 30 seconds
            }
        }
        handler.post(reconnectRunnable)

        /*
        if (!isWebSocketConnected) {
            webSocketClient = MyWebSocketClient(serverUri, this) { message ->
                val sharedPref = applicationContext.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
                val editor = sharedPref.edit()
                editor.putString("amount", message)
                editor.apply()

            }
            // Set the connection flag to true when the WebSocket is connected
            webSocketClient.connect()
            isWebSocketConnected = true
        }
         */
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = createNotification()
        startForeground(FOREGROUND_SERVICE_ID , notification)
        getDeviceSerial()

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        webSocketClient.close()
        unregisterReceiver(networkChangeListener)
        // Remove the reconnectRunnable callbacks when the service is destroyed
        handler.removeCallbacks(reconnectRunnable)
    }

    private fun createNotification(): Notification {
        val channelId = "CoralpayServiceChannel"
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Coralpay Service")
            .setContentText("Running...")
            .setSmallIcon(R.drawable.widerpay_app_icon)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        // Create a Notification Channel if your Android version is Oreo or higher.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = "Coralpay Service Channel"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(channelId, channelName, importance)

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }

        return notificationBuilder.build()
    }

    companion object {
        private const val FOREGROUND_SERVICE_ID = 1
    }

    private fun connectWebSocket() {
        if (!isWebSocketConnected) {
            webSocketClient = MyWebSocketClient(serverUri, this) { message ->
                val sharedPref = applicationContext.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
                val editor = sharedPref.edit()
                editor.putString(WPConvars.previous_amount, message)
                editor.apply()
                isWebSocketConnected = true
            }
            // Set the connection flag to true when the WebSocket is connected
            webSocketClient.connect()


            val webSocketManager = WebSocketManager.getInstance()
            webSocketManager.setWebSocketClient(webSocketClient)

        }

        println("connectWebSocket()...")
    }

    private fun isNetworkConnected(): Pair<Boolean, String> {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkInfo = connectivityManager.activeNetworkInfo
        if (networkInfo != null && networkInfo.isConnected) {
            val connectionType = when (networkInfo.type) {
                ConnectivityManager.TYPE_WIFI -> "Wi-Fi"
                ConnectivityManager.TYPE_MOBILE -> "Mobile Data"
                else -> "Unknown"
            }
            return Pair(true, connectionType)
        }
        return Pair(false, "")
    }

    private fun getDeviceSerial() {

        CoroutineScope(Dispatchers.IO).launch {
            val result = withContext(Dispatchers.IO) {
                mproxy.initializePosDevice()
            }
            var dSerial = result.devInfo.getString(SysConst.DeviceInfo.DEVICE_SN)
            if(!dSerial.isNullOrBlank()){
                val sharedPref = applicationContext.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
                val editor = sharedPref.edit()
                editor.putString(WPConvars.device_serial, dSerial)
                editor.apply()
            }

        }


    }


}