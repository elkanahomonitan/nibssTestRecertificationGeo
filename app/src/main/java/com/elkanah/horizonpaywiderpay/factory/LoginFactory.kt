package com.elkanah.horizonpaywiderpay.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.repository.LoginRepository
import com.elkanah.horizonpaywiderpay.viewmodels.LoginViewModel

class LoginFactory constructor(private val repository: LoginRepository): ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            LoginViewModel(this.repository) as T
        } else {
            throw IllegalArgumentException("ViewModel Not Found")
        }
    }
}