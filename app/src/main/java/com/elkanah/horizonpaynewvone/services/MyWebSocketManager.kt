package com.mecofinder.socketapp

import android.content.Context
import org.java_websocket.handshake.ServerHandshake
import java.net.URI

object WebSocketManager {
    private var webSocketClient: MyWebSocketClient? = null

    fun initializeWebSocket(uri: URI, context: Context, messageListener: (String) -> Unit) {
        if (webSocketClient == null) {
            webSocketClient = MyWebSocketClient(uri, context, messageListener)
            webSocketClient?.connect()
        }
    }

    fun sendMessage(message: String) {
        webSocketClient?.sendMessage(message)
    }

    fun disconnectWebSocket() {
        webSocketClient?.close()
        webSocketClient = null
    }

    // Define an onOpen callback
    fun onOpen(handshakedata: ServerHandshake?) {
        // Handle WebSocket connection opened
    }

    fun isWebSocketConnected(): Boolean {
        return webSocketClient?.isOpen == true
    }

    fun connectWebSocket() {
        webSocketClient?.connect()
    }

    fun reconnectWebSocket() {
        // Reconnect the WebSocket if it's not connected
        if (webSocketClient != null && !webSocketClient!!.isOpen) {
            webSocketClient?.reconnect()
        }
    }



}