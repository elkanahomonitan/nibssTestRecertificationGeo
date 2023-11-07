package com.elkanah.horizonpayintellifin.viewmodels

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpayintellifin.etlutil.ETLPerform
import com.elkanah.horizonpayintellifin.etlutil.FlatFile
import com.elkanah.horizonpayintellifin.etlutil.NoConnectivityException
import com.elkanah.horizonpayintellifin.models.*
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class PosViewModel(private val mproxy: DashboardRepository): ViewModel() {
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    private var job: Job? = null
    val amountText = MutableLiveData<String?>()
    val trx_ref = MutableLiveData<String?>()
    val registration = MutableLiveData<Registration?>()
    val nextActivityName = MutableLiveData<String?>()
    val ussdModelToshowReceipt = MutableLiveData<POSTransactionResponse>()
    val chargesDisplay = MutableLiveData<String>()
    private var chargesAmount = MutableLiveData<Double?>()
    private var chargesCapAmount = MutableLiveData<Double?>()
    init {
        chargesDisplay.value = "0.00"
    }
    fun getChargesOftransactionType(){
        if (nextActivityName.value == "POS" || nextActivityName.value.isNullOrBlank()){
            getPOSValues()
        }else if (nextActivityName.value == "WEB")
            getWebValue()
        else if (nextActivityName.value == "USSD"){
            getUSSDValue()
        }
        else {
            chargesDisplay.value = "0.00"; chargesAmount.value = 0.0; chargesCapAmount.value =  0.0
        }
    }

    private fun getUSSDValue() {
        if (getRegistrationFile() == true) {
            if (registration.value?.posCharges?.isNaN() == false) {
                chargesDisplay.value = "0.00"; chargesAmount.value = registration.value?.posCharges; chargesCapAmount.value =  0.0
            } else {
                quitPOSActivity("POS charges has not been setup, please contact support@elkanahtech.com")
            }
        } else {  quitPOSActivity("Merchant profile cannot be null")   }
    }


    private fun getWebValue() {
        if (getRegistrationFile() == true) {
            if (registration.value?.webChanges?.isNaN() == false) {
                chargesDisplay.value = "0.00"; chargesAmount.value = registration.value?.webChanges; chargesCapAmount.value =  3000.00
            } else {
                quitPOSActivity("POS charges has not been setup, please contact support@elkanahtech.com")
            }
        } else {  quitPOSActivity("Merchant profile cannot be null")   }
    }

    private fun getPOSValues() {
        if (getRegistrationFile() == true) {
            if (registration.value?.posCharges?.isNaN() == false) {
                chargesDisplay.value = "0.00"; chargesAmount.value = registration.value?.posCharges; chargesCapAmount.value =  registration.value?.posCapAmount
            } else {
                quitPOSActivity("POS charges has not been setup, please contact support@elkanahtech.com")
            }
        } else {  quitPOSActivity("Merchant profile cannot be null")   }
    }

    fun onTextChanged(text: CharSequence, start: Int, before: Int, count: Int) {
        if (text.isNullOrBlank()){
            chargesDisplay.value = "0.00"
        } else {
            CalculateCahrges(text.toString())
        }
    }

    private fun CalculateCahrges(toString: String) {
        val result = applyPercentageWithCap(toString.toDouble(), chargesAmount.value!!, chargesCapAmount.value)
        chargesDisplay.value = ETLPerform.approximateTwoDecimal(result)
    }
    private fun applyPercentageWithCap(value: Double, percentage: Double, capAmount: Double? = null): Double {
        var newValue = value * (percentage / 100)
        if (capAmount != null && capAmount > 0) {
            newValue = java.lang.Double.min(newValue, capAmount)
        }
        return newValue
    }


    private fun quitPOSActivity(msg: String) {
        _viewModelEvent.value = VMEvent.ERRORTEXTVIEW(
            "quitPos",
            msg
        )
    }

    private fun getRegistrationFile(): Boolean {
        val jsonRegistration:String = FlatFile.prefs.pull(WPConvars.widerpay_user_profile, "")
        if (!jsonRegistration.isNullOrBlank()){
            registration.value = Gson().fromJson(jsonRegistration, Registration::class.java)
            return true
        }
        return false
    }

    fun getTransactionRef(): String? {
        val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss:SSSS")
        val currentDateAndTime: String = simpleDateFormat.format(Date())
        return  currentDateAndTime.replace(":", "").replace("-", "").replace(" ", "")
    }
    fun  btnOne(mFlag:Int? = 0){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("BtnOne", mFlag)
    }
    fun goClick(){
        try{
            if (amountText.value != null && amountText.value.toString().toDoubleOrNull() != null &&  amountText.value.toString().toDoubleOrNull()!! >= 1)  {
                if(getRegistrationFile() && registration.value?.accountLevel!! <= 1 && amountText.value.toString().toDouble() > 20000.00) { _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(
                    registration.value?.accountLevel!!.toString(), 15) ; return}
                val flag = nextActivityName.value; if(flag.isNullOrEmpty()){ nextActivityName.value = "POS"}
                if (nextActivityName.value.equals("WEB")){
                    //logThisToRoomAndAPIBeforeProceed()
                }else{
                    _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(nextActivityName.value!!, 14)
                }

            }else {
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Enter valid amount")
            }
        }catch (ex:Exception){}
    }


    private fun showerror(message: String?) {
        viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }
    fun mobileFlutterresponse(message: String?, i: Int) {
        when(i){
            1 -> reactToSuccessfulTransaction(message) //Successful transaction
            2 -> reactToErrorTransaction(message)   //Error Transaction
            else -> reactToCancelTransaction(message) // Cancel Transaction
        }
    }

    private fun reactToCancelTransaction(message: String?) {
        _viewModelEvent.value = VMEvent.TOASTDIALOG("Transaction was cancel")
        job = viewModelScope.launch {
            //mproxy.UpdateHistoryByweb(trx_ref.value, "08", "CANCEL")
        }
    }

    private fun reactToErrorTransaction(message: String?) {
        val mresponse: FlutterResponse? = Gson().fromJson(message!!, FlutterResponse::class.java)
        if (mresponse != null){
            mresponse.data?.vbvrespmessage.let {  _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()) }
            if (mresponse.data != null){
                job =   viewModelScope.launch {
                    //val mm = mproxy.UpdateHistoryByweb(trx_ref.value, mresponse.data.vbvrespcode!!, mresponse.data.vbvrespmessage!!)
                    //ussdModelToshowReceipt.value =  UssdResponseGetRef(mresponse.data.vbvrespcode, mresponse.data.vbvrespmessage, mresponse.data.amount, mresponse.data.vbvrespmessage, mresponse.data.txRef, mresponse.data.narration, mresponse.data.id, null, mresponse.data.createdAt, mresponse.data.createdAt)
                    _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("ShowReceiptErroe", 14)
                }
            }
        }else {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Unable to deseriliased the response")
        }
    }
    private fun reactToSuccessfulTransaction(message: String?) {
        val vmresponse: FlutterResponse? = Gson().fromJson(message!!, FlutterResponse::class.java)
        job = viewModelScope.launch {
            try {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait....", 1)
                val request = ParameterID(vmresponse?.data?.id, trx_ref.value); var msg:String? = null
                /*
                val mresponse: JsonResponse? = mproxy.requeryCardTransactionbyRefID(request, registration.value?.api_token)
                if (mresponse != null){
                    msg = mresponse.msg;
                    //val mm = mproxy.UpdateHistoryBywebAndRemoteRef(trx_ref.value, vmresponse?.data?.id, mresponse?.code!!, msg!!)
                    //ussdModelToshowReceipt.value =  UssdResponseGetRef(mresponse.code, mresponse.msg, vmresponse?.data?.amount, mresponse.msg, trx_ref.value, vmresponse?.data?.narration, vmresponse?.data?.id, null, vmresponse?.data?.createdAt, vmresponse?.data?.createdAt)
                    _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("ShowReceiptErroe", 14)

                }else {
                    msg.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()) }
                }

                 */

                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait....", 0)
            }catch (e: NoConnectivityException){
                showerror(e.message)
            }catch (e:Exception){
                showerror(e.message)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }
}