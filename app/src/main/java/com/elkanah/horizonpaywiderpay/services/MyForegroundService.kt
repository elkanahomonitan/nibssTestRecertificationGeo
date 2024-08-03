package com.elkanah.horizonpaywiderpay.services

import android.app.*
import android.content.*
import android.net.ConnectivityManager
import android.os.*
import androidx.core.app.NotificationCompat
import com.elkanah.horizonpaywiderpay.CheckUpdateActivity
import com.elkanah.horizonpaywiderpay.HomeActivity
import com.elkanah.horizonpaywiderpay.PurchaseActivity
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.SettingsActivity
import com.elkanah.horizonpaywiderpay.TransactionHistoryActivity
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.horizonpay.smartpossdk.data.SysConst
import kotlinx.coroutines.*
import org.json.JSONException
import org.json.JSONObject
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

    private lateinit var sharedPref : SharedPreferences

    private val messageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.yourapp.MESSAGE_RECEIVED") {
                ///mediaPlayer = MediaPlayer.create(context, R.raw.click_sound)

                // Launch the activity when a message is received
                val extraMessage = intent.getStringExtra("amount")
                ///updateUIWithMessage(extraMessage!!)

                val packageName = context?.packageName
                val activityManager = context?.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

                /*
                // Check if the target activity is already in the foreground
                val tasks = activityManager.appTasks
                for (task in tasks) {
                    val taskInfo = task.taskInfo
                    if (taskInfo.baseActivity?.packageName == packageName &&
                        taskInfo.baseActivity?.className == PurchaseActivity::class.java.name
                    ) {
                        // The target activity is already running, do nothing
                        //updateUIWithMessage(extraMessage ?: "0")
                        return
                    }
                }

                 */

                val targetActivityClass = if (extraMessage == "1") {
                    TransactionHistoryActivity::class.java
                }else if(extraMessage == "123456789"){
                    CheckUpdateActivity::class.java
                } else if(extraMessage == "137137137"){
                    SettingsActivity::class.java
                }else {
                    PurchaseActivity::class.java
                }

                // If not in the foreground, start the target activity
                val intent = Intent(context, targetActivityClass)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK

                // Put the message as an extra in the intent
                intent.putExtra("amount", extraMessage ?: "0")
                if(mproxy.isNumericOrDouble(extraMessage!!) && !BroadcastReceiverManager.isProcessing()){
                    context?.startActivity(intent)
                }else{
                    if(!extraMessage.isNullOrBlank() && isValidJson(extraMessage)){
                        val targetActivityClass = HomeActivity::class.java
                        val intent = Intent(context, targetActivityClass)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
                        intent.putExtra("amount", extraMessage ?: "0")
                        context?.startActivity(intent)
                    }
                }

            }
        }
    }

    private val networkChangeListener = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val connectivityManager = context?.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val networkInfo = connectivityManager.activeNetworkInfo
            val isConnected = networkInfo != null && networkInfo.isConnected

            val intentS = Intent("com.settings.MESSAGE_RECEIVED")
            intentS.putExtra("amount", "$isConnected")
            context.sendBroadcast(intentS)

            //println("networkChangeListener is $isConnected")
            mproxy.sharedPreferencesManager.saveBoolean(WPConvars.network_status, isConnected)

            val retrievedValue = sharedPref.getBoolean(WPConvars.socket_status_status, false)
            if (isConnected && !retrievedValue) {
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

        sharedPref = applicationContext.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)

        val editor = sharedPref.edit()
        editor.putBoolean(WPConvars.socket_status_status, false)
        editor.apply()

        // Register the network connectivity listener
        val filter = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)
        registerReceiver(networkChangeListener, filter)

        if (!BroadcastReceiverManager.isReceiverRegistered()) {
            val intentFilter = IntentFilter("com.yourapp.MESSAGE_RECEIVED")
            registerReceiver(messageReceiver, intentFilter)
            BroadcastReceiverManager.setReceiverRegistered(true)
        }

        // Perform any initialization here.
        //connectWebSocket()

        /*
        // Acquire a WakeLock to prevent the device from sleeping
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyForegroundService:WakeLock")
        wakeLock.acquire()

         */


        val handlerThread = HandlerThread("ReconnectThread")
        handlerThread.start()
        handler = Handler(handlerThread.looper)
        reconnectRunnable = object : Runnable {
            override fun run() {
                val retrievedValue = sharedPref.getBoolean(WPConvars.socket_status_status, false)
                if(!retrievedValue){
                    //isWebSocketConnected = false
                    //println("getWebSocketStatus is $retrievedValue")
                    connectWebSocket()
                }

                val (isConnected, connectionType) = isNetworkConnected()
                if (isConnected) {
                    // Network is connected, and connectionType contains the type (e.g., "Wi-Fi", "Mobile Data", "Unknown")
                    //println("Network is $connectionType and Socket $retrievedValue")
                    mproxy.sharedPreferencesManager.saveBoolean(WPConvars.network_status, isConnected)
                    mproxy.sharedPreferencesManager.saveString(WPConvars.network_type, connectionType)
                } else {
                    // Network is not connected
                    //println("Network is not connected and Socket $retrievedValue")
                    //isWebSocketConnected = false
                    mproxy.sharedPreferencesManager.saveBoolean(WPConvars.network_status, false)
                    mproxy.sharedPreferencesManager.saveString(WPConvars.network_type, "")
                }


                // Schedule the runnable to run again after 30 seconds
                handler.postDelayed(this, 30000) // 30 seconds
            }
        }
        handler.post(reconnectRunnable)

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
        ///println("onDestroy() ForegroundService")
        webSocketClient.close()
        unregisterReceiver(networkChangeListener)
        // Remove the reconnectRunnable callbacks when the service is destroyed
        handler.removeCallbacks(reconnectRunnable)
        BroadcastReceiverManager.setReceiverRegistered(false)
    }

    private fun createNotification(): Notification {
        val channelId = "WiderpayServiceChannel"
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Widerpay Service")
            .setContentText("Running...")
            .setSmallIcon(R.drawable.widerpay_app_icon)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        // Create a Notification Channel if your Android version is Oreo or higher.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = "Widerpay Service Channel"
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
        val retrievedValue = sharedPref.getBoolean(WPConvars.socket_status_status, false)
        val editor = sharedPref.edit()
        if (!retrievedValue) {
            webSocketClient = MyWebSocketClient(serverUri, this) { message ->
                editor.putString(WPConvars.previous_amount, message)
                editor.apply()
            }
            //isWebSocketConnected = true
            //editor.putBoolean(WPConvars.socket_status_status, true)
            //println("connectedWebSocket().")
            // Set the connection flag to true when the WebSocket is connected
            webSocketClient.connect()

            val webSocketManager = WebSocketManager.getInstance()
            webSocketManager.setWebSocketClient(webSocketClient)
            isWebSocketConnected = true
            //println("connectWebSocket()...")
        }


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
                val editor = sharedPref.edit()
                editor.putString(WPConvars.device_serial, dSerial)
                editor.apply()
            }

        }


    }


    fun isValidJson(jsonString: String): Boolean {
        return try {
            JsonParser.parseString(jsonString)
            true
        } catch (e: JsonSyntaxException) {
            false
        }
    }



}