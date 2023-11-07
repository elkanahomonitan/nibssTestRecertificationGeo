package com.elkanah.horizonpayintellifin.services

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.java_websocket.handshake.ServerHandshake
import java.net.URI

class WebSocketManager private constructor() {
    private var webSocketClient: MyWebSocketClient? = null

    fun setWebSocketClient(client: MyWebSocketClient) {
        webSocketClient = client
    }

    fun sendMessage(message: String) {
        webSocketClient?.sendMessage(message)
    }

    fun disconnectWebSocket() {
        webSocketClient?.close()
        webSocketClient = null
    }

    // Other WebSocketManager methods as needed

    companion object {
        private var instance: WebSocketManager? = null

        fun getInstance(): WebSocketManager {
            if (instance == null) {
                instance = WebSocketManager()
            }
            return instance!!
        }
    }


    fun initializeWebSocket(uri: URI, context: Context, messageListener: (String) -> Unit) {
        if (webSocketClient == null) {
            webSocketClient = MyWebSocketClient(uri, context, messageListener)
            webSocketClient?.connect()
        }
    }

    fun onOpen(handshakedata: ServerHandshake?) {
        // Handle WebSocket connection opened
    }

    fun isWebSocketConnected(): Boolean {
        return webSocketClient?.isOpen == true
    }

    fun reconnectWebSocket() {
        // Reconnect the WebSocket if it's not connected
        if (webSocketClient != null && !webSocketClient!!.isOpen) {
            webSocketClient?.reconnect()
        }
    }
    private fun runOnUiThread(action: () -> Unit) {
        Handler(Looper.getMainLooper()).post(action)
    }
}
