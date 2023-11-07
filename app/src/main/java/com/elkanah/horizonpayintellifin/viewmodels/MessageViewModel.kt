package com.elkanah.horizonpayintellifin.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class MessageViewModel : ViewModel() {
    private val _messageLiveData = MutableLiveData<String>()
    val messageLiveData: LiveData<String> = _messageLiveData

    fun setMessage(message: String) {
        _messageLiveData.postValue(message)
    }

    fun getMessage(): String? {
        return messageLiveData.value
    }

}