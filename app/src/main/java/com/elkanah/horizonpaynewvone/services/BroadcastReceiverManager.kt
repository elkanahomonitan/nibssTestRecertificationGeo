package com.elkanah.horizonpaynewvone.services

object BroadcastReceiverManager {
    private var isReceiverRegistered = false

    fun isReceiverRegistered(): Boolean {
        return isReceiverRegistered
    }

    fun setReceiverRegistered(registered: Boolean) {
        isReceiverRegistered = registered
    }
}
