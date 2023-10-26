package com.elkanah.horizonpaynewvone.services

object BroadcastReceiverManager {
    private var isReceiverRegistered = false
    private var isReceiverSettings = false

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
}
