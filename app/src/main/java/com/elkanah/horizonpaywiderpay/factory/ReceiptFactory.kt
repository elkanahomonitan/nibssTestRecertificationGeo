package com.elkanah.horizonpaywiderpay.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.ReceiptViewModel

class ReceiptFactory constructor(private val repository: DashboardRepository): ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return if (modelClass.isAssignableFrom(ReceiptViewModel::class.java)) {
            ReceiptViewModel(this.repository) as T
        } else {
            throw IllegalArgumentException("ViewModel Not Found")
        }
    }
}