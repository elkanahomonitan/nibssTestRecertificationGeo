package com.elkanah.horizonpaywiderpay.viewmodels

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.POSParameterRequery
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.ParameterID
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.TransactionOnline
import com.elkanah.horizonpaywiderpay.models.UssdResponseGetRef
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
    val unwantedControlPosTransactionFlag = MutableLiveData<Boolean>()
    val unwantedControlVasWithToken = MutableLiveData<Boolean>()
    val showStatus = MutableLiveData<Boolean?>()
    private val _observerModelReceipt = SingleLiveEvent<POSTransactionResponse?>()
    val oberservationModel: SingleLiveEvent<POSTransactionResponse?>
        get() = _observerModelReceipt
    private val registration = MutableLiveData<Registration?>()
    var ussdModelToshowReceipt = MutableLiveData<UssdResponseGetRef>()
    private val _observerUssdModelReceipt = SingleLiveEvent<UssdResponseGetRef?>()
    val oberservationUssdModel: SingleLiveEvent<UssdResponseGetRef?>
        get() = _observerUssdModelReceipt

    val modelToshowOnlineReceipt = MutableLiveData<TransactionOnline>()
    private val _observerModelOnlineReceipt = SingleLiveEvent<TransactionOnline?>()
    val oberservationOnlineModel: SingleLiveEvent<TransactionOnline?>
        get() = _observerModelOnlineReceipt







    init {
        unwantedControlCardPaymentFlag.value = true; unwantedControlPosTransactionFlag.value = true ; showStatus.value = false
        unwantedControlVasWithToken.value = false;
    }


    fun requertByRefOrRefAndID(){
        if (modelToshowReceipt.value != null){
            if (modelToshowReceipt.value?.authcode == "1"){
                //ussdRequeryTransaction()
            } else if ((modelToshowReceipt.value?.authcode == "3" || modelToshowReceipt.value?.authcode.isNullOrBlank()) && modelToshowReceipt.value?.narration != "POS Transaction"){
                transferRequeryProcess()
            } else if (modelToshowReceipt.value?.narration == "POS Transaction"){
                POSRequeryProcess()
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

    private fun POSRequeryProcess() {
        job = viewModelScope.launch {
            try {
                var formattedDate = modelToshowReceipt.value!!.transDate //ETLPerform.getCurrentDate()
                if (formattedDate.isNullOrBlank() && !modelToshowReceipt.value!!.transRef.isNullOrBlank()){
                     formattedDate = mproxy.formatDateString(modelToshowReceipt?.value!!.transRef!!)!!
                }
                    //formattedDate = "2024-08-27"
                var reff = modelToshowReceipt?.value!!.transRef //"20240827104754619"

                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 1)
                val request = POSParameterRequery(formattedDate!!, reff!!)
                val mresponse:POSTransactionResponse? = mproxy.requeryPOSTransaction(request)
                if (mresponse != null && !mresponse.responseDescription.toString().contains("Connection reset")){
                    ussdModelToshowReceipt.value?.responseCode = mresponse.responseCode; ussdModelToshowReceipt.value?.responsemessage = mresponse.responseDescription; ussdModelToshowReceipt.value?.cardType = mresponse.cardType; ussdModelToshowReceipt.value?.pan = mresponse.pan; ussdModelToshowReceipt.value?.rrn = mresponse.transRef
                    ussdModelToshowReceipt.value?.authCode = mresponse.authcode; ussdModelToshowReceipt.value?.stan = mresponse.stan; ussdModelToshowReceipt.value?.MerchantName = mresponse.merchantName; ussdModelToshowReceipt.value?.terminalId = mresponse.terminalId; ussdModelToshowReceipt.value?.customer_name = mresponse.cardHolderName; ussdModelToshowReceipt.value?.transacDate = mresponse.transDate; ussdModelToshowReceipt.value?.aid = mresponse.aid; ussdModelToshowReceipt.value?.transTime = mresponse.transTime
                    _observerUssdModelReceipt.value = ussdModelToshowReceipt.value ;

                    val vupdatelocal = saveHistoryLog(modelToshowReceipt.value!!.transRef!!, mresponse)
                }else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Empty response from remote server")
                }

                if(mresponse != null && mresponse.responseCode == "505"){
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Empty response from remote server")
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

    private suspend fun saveHistoryLog(vlocal_reference: String, posRes: POSTransactionResponse): Boolean {
        var mresponse:Boolean = false
        var his = mproxy.getTransactionHistoryByLocalref(vlocal_reference) ;
        try {
            his?.aid = posRes.aid; his?.responseCode = posRes.responseCode; his?.responseMessage = posRes.responseDescription; his?.cardHolderName = posRes.cardHolderName
            his?.cardType = posRes.cardType; his?.terminalId = posRes.terminalId; his?.transTime = posRes.transTime; his?.transDate = posRes.transDate; his?.customerName = posRes.merchantName
            his?.authCode = posRes.authcode; his?.stan = posRes.stan; his?.pan = posRes.pan; his?.remote_reference = posRes.transRef; his?.amount = if (!posRes.amount.toString().isNullOrBlank() && !posRes.amount.toString().contains("null")) { posRes.amount?.toDoubleOrNull() } else { 0.00}
            _viewModelEvent.value = his?.let {
                VMEvent.SHOW_RECEIPT(it)
            }
            _observerModelReceipt.value  = posRes?.let { it }
            val mresult = his?.let { mproxy.logTransactionHistory(it) }
        }catch (e:Exception){
            mresponse = false
        }
        return  mresponse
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
    fun requestReversal(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITYREVERSAL(modelToshowReceipt.value!!, 2)
    }








}