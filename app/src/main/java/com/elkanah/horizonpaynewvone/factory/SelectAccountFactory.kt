package com.elkanah.horizonpaynewvone.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaynewvone.repository.DashboardRepository
import com.elkanah.horizonpaynewvone.viewmodels.SelectAccountViewModel

class SelectAccountFactory constructor(private val repository: DashboardRepository): ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return if (modelClass.isAssignableFrom(SelectAccountViewModel::class.java)) {
            SelectAccountViewModel(this.repository) as T
        } else {
            throw IllegalArgumentException("ViewModel Not Found")
        }
    }
}