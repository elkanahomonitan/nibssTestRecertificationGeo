package com.elkanah.horizonpaywiderpay.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.CustomerAccountDetail
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.NameEnquiry
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.PeriodicParameter
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.TransactionOnline
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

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

    private val _transaction_history_online = MutableLiveData<List<TransactionOnline>?>()
    val ViewTransactionHistoryOnline: LiveData<List<TransactionOnline>?>
        get() = _transaction_history_online

    init {
        startDate.value = mproxy.getCurrentDate(); endDate.value = mproxy.getCurrentDate()
        emptyIndicator.value = true
    }

    fun getLatest() {
        getViewTransaction(startDate.value, endDate.value)
    }

    fun getOnlineTransaction() {
        endDate.value = startDate.value
        getViewOnlineTransaction(startDate.value!!, endDate.value!!)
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

    private fun getViewOnlineTransaction(startDate: String, endDate: String) {
        job = viewModelScope.launch {
            try {

                val reg = mproxy.getRegistrationOnly()
                if (reg != null){
                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.........", 1)
                    val request = PeriodicParameter(startDate, endDate)
                    //val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "")

                    val mresponse: List<TransactionOnline>? = mproxy.getOnlineTransactions(request, reg.api_token)
                    if (mresponse != null && mresponse.isNotEmpty()){

                        val sortedList = mresponse.sortedByDescending { transaction ->
                            try {
                                SimpleDateFormat("HH:mm:ss.SSSSSSS", Locale.getDefault()).parse(transaction.transacTime)?.time
                            } catch (e: Exception) {
                                // Return a default value in case parsing fails (e.g., Long.MAX_VALUE to push invalid dates to the end)
                                Long.MAX_VALUE
                            }
                        }

                        _transaction_history_online.value = sortedList //mresponse
                    }else {
                        //default transactions
                      /*  _transaction_history_online.value = listOf(
                            TransactionOnline(
                                transactionType = "Deposit",
                                transacTime = "08:30:00",
                                vchno = "0000000000001",
                                transactionAmount = 50.0,
                                narration = "Initial deposit"
                            ),
                            TransactionOnline(
                                transactionType = "Withdrawal",
                                transacTime = "14:45:00",
                                vchno = "0000000000002",
                                transactionAmount = -25.0,
                                narration = "ATM withdrawal"
                            ),
                            TransactionOnline(
                                transactionType = "Transfer",
                                transacTime = "19:00:00",
                                vchno = "0000000000003",
                                transactionAmount = 100.0,
                                narration = "Funds transfer"
                            )
                        )*/
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("No record found, please try again.")
                    }
                }


            }catch (e: NoConnectivityException){
                showerror(e.message)
            }catch (e:Exception){
                showerror(e.message)
            }
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.........", 0)
        }
    }

    fun  navigateDate(flag: Int){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoDate", flag)
    }

    private fun showerror(message: String?) {
        if(!message.isNullOrBlank()){
            viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
        }
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }
}