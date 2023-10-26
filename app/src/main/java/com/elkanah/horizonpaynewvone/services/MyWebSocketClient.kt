package com.elkanah.horizonpaynewvone.services

import android.app.ActivityManager
import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.core.content.ContextCompat.getSystemService
import androidx.core.content.ContextCompat.registerReceiver
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.airbnb.lottie.LottieCompositionFactory.fromJson
import com.elkanah.horizonpaynewvone.models.MessageData
import com.elkanah.horizonpaynewvone.models.WPConvars
import com.elkanah.horizonpaynewvone.models.WebSocketMessage
import com.elkanah.horizonpaynewvone.services.BroadcastReceiverManager
import com.elkanah.horizonpaynewvone.viewmodels.MessageViewModel
import com.google.gson.Gson
import org.java_websocket.WebSocket
import org.java_websocket.client.WebSocketClient
import org.java_websocket.enums.ReadyState
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.handshake.ServerHandshake
import java.net.URI
import java.util.*

class MyWebSocketClient(
    private val serverUri: URI,
    private val context: Context,
    private val messageListener: (String) -> Unit
) : WebSocketClient(serverUri) {

    private val pingTimer = Timer()

    private var webSocketClient: MyWebSocketClient? = null // Declare webSocketClient here
    val sharedPrefC = context.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
    val editor = sharedPrefC.edit()

    var reconnectingStatus = false

    override fun onOpen(handshakedata: ServerHandshake?) {
        startPingTimer()
        // Handle WebSocket connection opened
        val deviceSN = sharedPrefC.getString(WPConvars.device_serial,"")
        if(!deviceSN.isNullOrBlank()){
            val sharedPref = context.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
            val retrievedValue = sharedPref.getString(WPConvars.previous_amount, "0")
            val msgData = MessageData("Ping", "0",deviceSN, "")
            val jsonMsgData= Gson().toJson(msgData)
            val webSocketMessage = WebSocketMessage("join", deviceSN, jsonMsgData)
            val jsonMessage = Gson().toJson(webSocketMessage)
            sendMessage(jsonMessage)
            //println("onOpen(handshakedata: ServerHandshake?) NetworkOpen...A")
        }
        //println("onOpen(handshakedata: ServerHandshake?) NetworkOpen...B")


        editor.putBoolean(WPConvars.socket_status_status, true)
        editor.apply()
        //println("connectedWebSocket().")

      /*
        val editorC = sharedPrefC.edit()
        editorC.putBoolean(WPConvars.socket_status_status, false)
        editorC.apply()
       */
    }

    override fun onClose(code: Int, reason: String?, remote: Boolean) {
        reconnectingStatus = false
        // Handle WebSocket connection closed
        stopPingTimer()
        //println("WebSocket onClose: $reason")
        val editorC = sharedPrefC.edit()
        editorC.putBoolean(WPConvars.socket_status_status, false)
        editorC.apply()
        if (!remote) {
            reconnectAfterDelay(5000)
        }

    }

    override fun onMessage(message: String?) {
        // Handle received messages
        messageListener.invoke(message ?: "")


        val messageData = Gson()?.fromJson(message, MessageData::class.java)
        val amtValue = messageData!!.amount
        val paymentRef = messageData!!.paymentRef
        val serialValue = messageData.terminalSerial
        val accountType = messageData.accountType


        if(!amtValue.isNullOrBlank() && amtValue != "Ping" && accountType.isNullOrEmpty()){
            val sharedPref = context.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
            val editor = sharedPref.edit()
            editor.putString(WPConvars.previous_amount, amtValue)
            editor.putString(WPConvars.payment_ref, paymentRef)
            editor.apply()

            // Set the received message in the ViewModel
            val application = context.applicationContext as Application
            val viewModel = ViewModelProvider.AndroidViewModelFactory.getInstance(application)
                .create(MessageViewModel::class.java)
            viewModel.setMessage(amtValue ?: "")
            broadCastMessage(amtValue!!)
        }


    }

    override fun onError(ex: Exception?) {
        reconnectingStatus = false
        // Handle WebSocket error
        //println("WebSocket onError: ${ex?.message}")
        broadCastMessage("WebSocket error: ${ex?.message}")
    }
    fun broadCastMessage(message:String){
        // Broadcast the received message
        val intent = Intent("com.yourapp.MESSAGE_RECEIVED")
        intent.putExtra("amount", message)
        context.sendBroadcast(intent)
        val intentS = Intent("com.settings.MESSAGE_RECEIVED")
        intentS.putExtra("amount", message)
        context.sendBroadcast(intentS)
    }
    fun sendMessage(message: String) {
        try{
            if (readyState == ReadyState.OPEN) {
                val socketStatus = sharedPrefC.getBoolean(WPConvars.socket_status_status, false)
                if(socketStatus && message.contains("Ping")){
                  var f = ""
                }else{
                    send(message)
                }
            } else {
            Log.e("MyWebSocketClient", "WebSocket is not connected. Message not sent.")
            }
           }
        catch (ex:Exception){Log.e("MyWebSocketClient", "WebSocket is not connected. Message not sent.")}
    }

    private fun startPingTimer() {
  try{
      val pingTask = object : TimerTask() {
          override fun run() {

              val deviceSN = sharedPrefC.getString(WPConvars.device_serial,"")
              if(!deviceSN.isNullOrBlank()){
                  // Send a ping message periodically to keep the connection alive
                  val msgData = MessageData("0", "0",deviceSN, "")
                  val jsonMsgData= Gson().toJson(msgData)
                  val webSocketMessage = WebSocketMessage("ping", deviceSN, "Ping")
                  val jsonMessage = Gson().toJson(webSocketMessage)
                  //sendMessage(jsonMessage)
              }

          }
      }

      // Schedule the ping task to run every N seconds (adjust the interval as needed)
      pingTimer.schedule(pingTask, 0, 30000) // 30 seconds
  }catch (ex:Exception){
      //println("Network send error...")
  }
    }

    private fun stopPingTimer() {
        pingTimer.cancel()
        pingTimer.purge()
    }

    private fun reconnectAfterDelay(delayMillis: Long) {
   if(!reconnectingStatus){
       reconnectingStatus = true
       Timer().schedule(object : TimerTask() {
           override fun run() {
               //println("Reconnecting...")
               webSocketClient?.close() // Close the existing connection

               // Create and connect a new WebSocketClient instance
               webSocketClient = MyWebSocketClient(serverUri, context, messageListener)
               webSocketClient?.connect()
           }
       }, delayMillis)
   }
    }
}