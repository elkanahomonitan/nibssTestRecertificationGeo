package com.elkanah.horizonpaywiderpay.viewmodels

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.ParameterID
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ReceiptViewModel(private val mproxy: DashboardRepository): ViewModel() {
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    private var job: Job? = null

    val modelToshowReceipt = MutableLiveData<POSTransactionResponse>()
    val unwantedControlCardPaymentFlag = MutableLiveData<Boolean>()
    val unwantedControlVasWithToken = MutableLiveData<Boolean>()
    val showStatus = MutableLiveData<Boolean?>()
    private val _observerModelReceipt = SingleLiveEvent<POSTransactionResponse?>()
    val oberservationModel: SingleLiveEvent<POSTransactionResponse?>
        get() = _observerModelReceipt
    private val registration = MutableLiveData<Registration?>()






    init {
        unwantedControlCardPaymentFlag.value = true; showStatus.value = false
        unwantedControlVasWithToken.value = false;
    }


    fun requertByRefOrRefAndID(){
        if (modelToshowReceipt.value != null){
            if (modelToshowReceipt.value?.authcode == "1"){
                //ussdRequeryTransaction()
            } else if (modelToshowReceipt.value?.authcode == "3" || modelToshowReceipt.value?.authcode.isNullOrBlank()){
                transferRequeryProcess()
            } else if (modelToshowReceipt.value?.authcode == "4"){
                //POSRequeryProcess()
            }
            else{
                //webTransactionRequery()
            }
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("receipt model cannot be null")
        }
    }

    private fun transferRequeryProcess() {
        job = viewModelScope.launch {
            try {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 1)
                val request = ParameterID(modelToshowReceipt.value?.transRef, "")
                val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "");
                jsonString.let {  registration.value = Gson().fromJson(it, Registration::class.java) }
                if (registration.value != null){
                    val mresponse: JsonResponse? = mproxy.requeryNIPTransferRefIDOnly(request, registration.value?.api_token.toString())
                    if (mresponse != null){
                        modelToshowReceipt.value?.responseCode = mresponse.code; modelToshowReceipt.value?.responseDescription = mresponse.msg
                        _observerModelReceipt.value = modelToshowReceipt.value
                        val vupdatelocal = mproxy.updateHistoryByTransactionRef(modelToshowReceipt.value?.transRef, mresponse.code, mresponse.msg)
                    }else {
                        _viewModelEvent.value = VMEvent.TOASTDIALOG("Empty response from remote server")
                    }
                }else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Registration model cannot be null")
                }

            }
            catch (e: NoConnectivityException){
                e.let { showerror(it.message) }
            }catch (e:Exception){
                e.let { showerror(it.message) }
            }
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 0)
        }
    }

    private fun showerror(message: String?) {
        if(!message.isNullOrBlank()){
            viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
        }
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }

    fun copyToClipboard(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(modelToshowReceipt.value?.authcode, 2)
    }








}