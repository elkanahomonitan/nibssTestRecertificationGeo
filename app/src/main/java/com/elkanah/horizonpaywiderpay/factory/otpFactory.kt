package com.elkanah.horizonpaywiderpay.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.repository.VerifyPhoneRepository
import com.elkanah.horizonpaywiderpay.viewmodels.OtpViewModel

class otpFactory constructor(private val repository: VerifyPhoneRepository): ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return if (modelClass.isAssignableFrom(OtpViewModel::class.java)) {
            OtpViewModel(this.repository) as T
        } else {
            throw IllegalArgumentException("ViewModel Not Found")
        }
    }
}