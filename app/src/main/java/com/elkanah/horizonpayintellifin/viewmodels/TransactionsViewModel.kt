package com.elkanah.horizonpayintellifin.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpayintellifin.models.POSTransactionResponse
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class TransactionsViewModel(private val mproxy: DashboardRepository): ViewModel() {
    val emptyIndicator = MutableLiveData<Boolean?>()
    val customerPhonenumber = MutableLiveData<String?>()
    private val _transaction_history = MutableLiveData<List<POSTransactionResponse>?>()
    val ViewTransactionHistory: LiveData<List<POSTransactionResponse>?>
        get() = _transaction_history
    var job: Job? = null
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    val startDate = MutableLiveData<String?>()
    val endDate = MutableLiveData<String?>()
    init {
        emptyIndicator.value = true
    }

    fun getLatest() {
        getViewTransaction(startDate.value, endDate.value)
    }



    private fun getViewTransaction(startDate:String?, endDate:String?){
        viewModelScope.launch {
            try {
                var mresponse = mproxy.getViewTransactionHistoryLimitedFivethy()
                if(!startDate.isNullOrBlank() && !endDate.isNullOrBlank()){
                    mresponse = mproxy.getViewTransactionHistoryByDate(startDate,endDate)
                }
                if (mresponse != null){
                    _transaction_history.value = mresponse
                    emptyIndicator.value = mresponse.isEmpty()
                }

            } catch (e:Exception){
                e.message.let {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
            }
        }
    }

    fun  navigateDate(flag: Int){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoDate", flag)
    }
}