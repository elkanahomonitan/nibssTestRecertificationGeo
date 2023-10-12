package com.elkanah.horizonpaynewvone.viewmodels

import android.content.Context
import android.os.Bundle
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaynewvone.callbackinterface.EmvCallbackInterface
import com.elkanah.horizonpaynewvone.etlutil.ETLPerform
import com.elkanah.horizonpaynewvone.etlutil.FlatFile
import com.elkanah.horizonpaynewvone.models.*
import com.elkanah.horizonpaynewvone.repository.DashboardRepository
import com.elkanah.horizonpaynewvone.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaynewvone.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.horizonpay.smartpossdk.data.SysConst.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SelectAccountViewModel(private val mproxy: DashboardRepository): ViewModel()  {

    private val amount = MutableLiveData<Double?>()
    val bankName = MutableLiveData<String?>()
    val amountText = MutableLiveData<String?>()
    val posSerialNo = MutableLiveData<String?>()
    val deviceInfoHelper = MutableLiveData<Bundle?>()
    val modelToshowReceipt = MutableLiveData<POSTransactionResponse>()
    private val _observerModelReceipt = SingleLiveEvent<POSTransactionResponse?>()
    val oberservationModel: SingleLiveEvent<POSTransactionResponse?>
        get() = _observerModelReceipt
    private var job: Job? = null
    private val accountType = MutableLiveData<String>()
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    init {
        accountType.value = "00"
    }

    private val _connectionLiveData = MutableLiveData<String>()
    val connectionLiveData: LiveData<String> = _connectionLiveData

    fun setConnectionMessage(message: String) {
        _connectionLiveData.postValue(message)
    }



    fun getConnectionMessage(): String? {
        return connectionLiveData.value
    }

    fun getSelectValue(selectValue :String){
        accountType.value = selectValue
    }
    private fun preparedInizialedmodel(): EmvCardData? {
        val student = StudentData("", "", "", "", "", "", "", "",ETLPerform.getTrx())
        val emv = EmvCardData(""); emv.studentdata = student; emv.realamount = amountText.value.toString().replace("₦", "").replace(".", "").replace(",", "")
        emv.bluetoothmacAddress = posSerialNo.value
        return emv
    }
    fun  startPOSTransaction(){
       try {
           if(mproxy.isNumericOrDoubleGreaterThanZero(amount.value.toString())){
               val emvData = preparedInizialedmodel()
               if (emvData != null) {
                   mproxy.startPOSTransaction(_viewModelEvent, emvData, object: EmvCallbackInterface{
                       override fun emvReceivedSucccessful(emvData: EmvCardData?) {
                           if (emvData != null){
                               emvData.studentdata?.client_trans_id = ETLPerform.getTrx(); emvData.accType = accountType.value;  emvData.transactiontype = "00"
                               emvData.studentdata?.macAddress = posSerialNo.value
                               job = viewModelScope.launch {
                                   withContext(Dispatchers.Main) {
                                       _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Transaction online processing", 1)    // Perform UI-related operations here
                                   }

                                   try {
                                       val mresposne = mproxy.submitPOSRequest(emvData)
                                       if (mresposne != null){
                                           withContext(Dispatchers.Main) {
                                              // _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, mresposne.responseDescription)
                                               _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE(222, mresposne)
                                           }
                                       }else {
                                           withContext(Dispatchers.Main) {
                                               _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, "Unable to received response")
                                           }
                                       }
                                   }catch (e : Exception){
                                       withContext(Dispatchers.Main) {
                                           e.message.let { _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, it.toString()) }
                                       }
                                   }
                                   withContext(Dispatchers.Main) {
                                       _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Transaction online processing", 0)
                                   }

                               }
                           }
                       }

                       override fun emvReceivedFail(responseCode: Int?, responseDescription: String?) {

                       }

                       override fun emvBluetoothConnectedsuccessFul(posID: String?) {
                           // _viewModelEvent.value = VMEvent.TOASTDIALOG("Card detetec")
                       }

                       override fun emvconfigxmlLoadedSuccessfully(isSuccess: Boolean) {

                       }

                   })
               }
               /*job =  viewModelScope.launch {


                       val emvData = preparedInizialedmodel()
                       if (emvData != null) {
                           withContext(Dispatchers.Main) {
                               mproxy.startPOSTransaction(_viewModelEvent, emvData, object: EmvCallbackInterface{
                                   override fun emvReceivedSucccessful(emvData: EmvCardData?) {
                                       //_viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)
                                       var mm = emvData?.studentdata?.client_id
                                   }

                                   override fun emvReceivedFail(responseCode: Int?, responseDescription: String?) {

                                   }

                                   override fun emvBluetoothConnectedsuccessFul(posID: String?) {
                                      // _viewModelEvent.value = VMEvent.TOASTDIALOG("Card detetec")
                                   }

                                   override fun emvconfigxmlLoadedSuccessfully(isSuccess: Boolean) {

                                   }

                               })
                           }

                       }



                 }*/
               /*_viewModelEvent.value = VMEvent.TOASTDIALOG("Insert card")
               _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please insert card", 1)*/
               //_viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, e.message)
           }else{
               _viewModelEvent.value = VMEvent.TOASTDIALOG("Amount is not valid")
           }
       }catch (ex:Exception){
           _viewModelEvent.value = VMEvent.TOASTDIALOG("Please check network connection.")
       }
    }




    fun setAmount(vamountText: String?){
        try {
            amount.value = vamountText?.toDoubleOrNull()
            val mamount = String.format("%.2f", amount.value)
            amount.value.let { amountText.value = "₦${mamount}" }
            job = viewModelScope.launch {
                val result = withContext(Dispatchers.IO) {
                    mproxy.initializePosDevice()
                }
                val isEMVsupport = result.isSupport.toString()
                deviceInfoHelper.value = result.devInfo
                posSerialNo.value = deviceInfoHelper.value?.getString(DeviceInfo.DEVICE_SN)
                var message = "isDeviceSupport : ${isEMVsupport} and Device serial no ${posSerialNo.value}"
               // _viewModelEvent.value = VMEvent.TOASTDIALOG(message)
             }
        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.TOASTDIALOG(e.message!!)
        }

    }

    fun goToSettings(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("settings", 1)
    }
    fun closeApp(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("close", 2)
    }
    fun reconnectSocket(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("reconnect", 3)
    }
    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }

}