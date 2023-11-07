package com.elkanah.horizonpayintellifin.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.viewmodels.PosViewModel

class PosFactory constructor(private val repository: DashboardRepository): ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return if (modelClass.isAssignableFrom(PosViewModel::class.java)) {
            PosViewModel(this.repository) as T
        } else {
            throw IllegalArgumentException("ViewModel Not Found")
        }
    }
}