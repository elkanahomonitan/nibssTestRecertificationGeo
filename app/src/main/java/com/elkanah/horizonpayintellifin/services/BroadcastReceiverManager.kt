package com.elkanah.horizonpayintellifin.services

object BroadcastReceiverManager {
    private var isReceiverRegistered = false
    private var isReceiverSettings = false
    private var isProcessing = false

    fun isReceiverRegistered(): Boolean {
        return isReceiverRegistered
    }

    fun setReceiverRegistered(registered: Boolean) {
        isReceiverRegistered = registered
    }
    fun isReceiverSettings(): Boolean {
        return isReceiverSettings
    }

    fun setReceiverSettings(registered: Boolean) {
        isReceiverSettings = registered
    }
    fun isProcessing(): Boolean {
        return isProcessing
    }

    fun setIsProcessing(registered: Boolean) {
        isProcessing = registered
    }
}
