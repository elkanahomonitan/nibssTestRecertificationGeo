package com.elkanah.horizonpaywiderpay.viewmodels

import android.os.Bundle
import android.os.RemoteException
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.DeviceHelper
import com.elkanah.horizonpaywiderpay.adapters.currencyFormatter
import com.elkanah.horizonpaywiderpay.callbackinterface.EmvCallbackInterface
import com.elkanah.horizonpaywiderpay.etlutil.Counter
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.horizonpay.smartpossdk.data.SysConst.DeviceInfo
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

class SelectAccountViewModel(private val mproxy: DashboardRepository): ViewModel()  {

    private val amount = MutableLiveData<Double?>()
    private val paymentref = MutableLiveData<String?>()
    val bankName = MutableLiveData<String?>()
    val amountText = MutableLiveData<String?>()
    val posSerialNo = MutableLiveData<String?>()
    val deviceInfoHelper = MutableLiveData<Bundle?>()
    val modelToshowReceipt = MutableLiveData<POSTransactionResponse>()

    val setupProfile = MutableLiveData<SetupProfiled?>()
    val profileButtonLabel = MutableLiveData<String>()
    val radioButtonDefault = MutableLiveData<RadioCheckProcessor>()
    val pri_nusDownloadParameter = MutableLiveData<NusDownloadParameter?>()

    private val _observerModelReceipt = SingleLiveEvent<POSTransactionResponse?>()
    val oberservationModel: SingleLiveEvent<POSTransactionResponse?>
        get() = _observerModelReceipt
    private var job: Job? = null
    private val accountType = MutableLiveData<String>()
    private val processorType = MutableLiveData<String>()
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent

    private val _transaction_history = MutableLiveData<List<POSTransactionResponse>?>()
    val ViewTransactionHistory: LiveData<List<POSTransactionResponse>?>
        get() = _transaction_history

    private val _transaction_history_eod = MutableLiveData<List<POSTransactionResponse>?>()
    val ViewTransactionHistoryEOD: LiveData<List<POSTransactionResponse>?>
        get() = _transaction_history_eod

    private val _transaction_history_one = MutableLiveData<POSTransactionResponse?>()
    val ViewTransactionHistoryOne: LiveData<POSTransactionResponse?>
        get() = _transaction_history_one
    private val _transaction_history_total = MutableLiveData<TransactionTotal?>()
    val ViewTransactionHistoryTotal: LiveData<TransactionTotal?>
        get() = _transaction_history_total
    val emptyIndicator = MutableLiveData<Boolean?>()
    val customerPhonenumber = MutableLiveData<String?>()
    val merchantInfo = MutableLiveData<NusDownloadParameter?>()
    val totAmount = MutableLiveData<String?>()
    val totCount = MutableLiveData<String?>()
    var merchantName = MutableLiveData<String?>()
    private var isButtonClicked = false
    var isMerchantViewVisible: Boolean = false
    val virtualAccountData = MutableLiveData<virtual_account>()
    val btnHideAndseekEnable = MutableLiveData<Boolean?>()
    val balanceAmount = MutableLiveData<String?>()
    val bonus = MutableLiveData<String?>()
    val balance = MutableLiveData<Balance?>()
    var versionCode = "V1"

    init {
        accountType.value = "00" ;  processorType.value = "00"
        accountType.value = "00"; profileButtonLabel.value = "Save"
        setupProfile.value = SetupProfiled("", "", "", "","", "", "","",0)
        radioButtonDefault.value = RadioCheckProcessor(true)
        emptyIndicator.value = true; getViewTransaction(); getMerchantInfoFromFlatFile(); getViewTransactionTotal()
        //duplicateTransaction()
    }

    private val _connectionLiveData = MutableLiveData<String>()
    val connectionLiveData: LiveData<String> = _connectionLiveData

    fun setConnectionMessage(message: String) {
        _connectionLiveData.postValue(message)
    }
    /*
    fun setupProfileM()
    {
        if (setupProfile?.value != null && !setupProfile.value?.nus.isNullOrBlank() && !setupProfile.value?.povas.isNullOrBlank() && !setupProfile.value?.interswitch.isNullOrBlank() && !setupProfile.value?.terminalId.isNullOrBlank()){
            val msave:Boolean = mproxy.saveSetupProfile(setupProfile.value)
            if (msave){
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Profile setup save successfully");
            }
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Profile is null");
        }
    }

     */

    fun getLatest() {
        getViewTransaction()
    }
    suspend fun getLast():POSTransactionResponse? {
       val resp = getViewLastTransaction()
        return resp
    }
    suspend fun getEOD(date_val: String):List<POSTransactionResponse>? {
         val resp = getViewTransactionEOD(date_val)
        return resp
    }
    fun getTotal() {
        getViewTransactionTotal()
    }
    fun clearTransaction() {
        clearAllTransaction()
    }


    private fun getViewTransaction(){
        viewModelScope.launch {
            try {
                val mresponse = mproxy.getViewTransactionHistoryLimitedFivethy()
                //val mresponse = mproxy.getViewTransactionHistoryEOD()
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
    private fun duplicateTransaction(){
        viewModelScope.launch {
            try {
                val mresponse = mproxy.duplicateTransactionHistory(3,1)
                //val mresponse = mproxy.getViewTransactionHistoryEOD()
                if (mresponse){
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Dup Done")
                }else{_viewModelEvent.value = VMEvent.TOASTDIALOG("Transaction history with ID  not found.")}
            } catch (e:Exception){
                e.message.let {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
            }
        }
    }


    private fun getViewTransactionEOD_OLD(date_val:String):List<POSTransactionResponse>? {
        var mresponse: List<POSTransactionResponse>? = null
        viewModelScope.launch {

            try {
                 mresponse = mproxy.getViewTransactionHistoryEOD(date_val)
                if (mresponse != null){
                    _transaction_history_eod.value = mresponse

                }

            } catch (e:Exception){
                e.message.let {
                    //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
            }

        }
        return mresponse
    }

    private suspend fun getViewTransactionEOD(date_val: String): List<POSTransactionResponse>? {
        return withContext(Dispatchers.IO) {
            try {
                val mresponse = mproxy.getViewTransactionHistoryEOD(date_val)
                if (mresponse != null) {
                    _transaction_history_eod.postValue(mresponse)
                }
                mresponse
            } catch (e: Exception) {
                e.message?.let {
                    //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
                null
            }
        }
    }

    private fun getViewTransactionTotal(){
                viewModelScope.launch {
                    try {

                        val mresponse = mproxy.getViewTransactionHistoryTotal()
                        if (mresponse != null){

                            _transaction_history_total.value = mresponse
                            totCount.value = mresponse.totCount
                            var mamount = mresponse.totamount?.let { currencyFormatter(it) } ?: ""
                            if(!mamount!!.contains(".")){mamount = "$mamount.00"}

                            totAmount.value = mamount?.let { "NGN $it" } ?: ""

                }
            } catch (e:Exception){
                e.message.let {
                    //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
            }
        }


    }

    private suspend fun getViewLastTransaction_Old(){
        viewModelScope.launch {
            try {
                val mresponse = mproxy.getViewLastTransactionHistoryLimitedOne()
                if (mresponse != null){
                    _transaction_history_one.value = mresponse
                }
            } catch (e:Exception){
                e.message.let {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
            }
            _transaction_history_one.value = null
        }
    }

    private suspend fun getViewLastTransaction(): POSTransactionResponse? {
        return withContext(Dispatchers.IO) {
            try {
                val mresponse = mproxy.getViewLastTransactionHistoryLimitedOne()
                if (mresponse != null) {
                    _transaction_history_one.postValue(mresponse)
                }
                mresponse
            } catch (e: Exception) {
                e.message?.let {
                    //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
                null
            }
        }
    }
    private fun getMerchantInfoFromFlatFile()
    {
        val jsonString =  mproxy.sharedPreferencesManager.getString(WPConvars.download_nus_key)
        if (!jsonString.isNullOrBlank()){
            merchantInfo.value = Gson().fromJson(jsonString, NusDownloadParameter::class.java)

            val setupProfileA = Gson().fromJson(jsonString, NusDownloadParameter::class.java)
            val jsonStringS = mproxy.sharedPreferencesManager.getString(WPConvars.intellifin_profile_setup_key, "")
            if(!jsonStringS.isNullOrBlank()){
                val setupProfile = Gson().fromJson(jsonStringS, SetupProfiled::class.java)
                merchantName.value = setupProfile?.merchantLocation.takeIf { it?.isNotBlank() == true } ?: setupProfileA?.merchant_address.orEmpty()
            }
        }

        val mresponse: SetupProfiled? = mproxy.retrievedProfileSetup()
        if (mresponse != null){
            //setupProfile.value = mresponse
            //profileButtonLabel.value = "Update"
            merchantName.value = mresponse?.merchantLocation.takeIf { it?.isNotBlank() == true } ?: ""

        }
    }
    private fun clearAllTransaction(){
        viewModelScope.launch {
            try {
                val mresponse = mproxy.deleteAllTransactionHistory()
                if (mresponse != null){
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Transactions Deleted.")
                }
            } catch (e:Exception){
                e.message.let {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
                }
            }
        }
    }
    fun setupProfileM() {
        when {
            setupProfile == null -> _viewModelEvent.value = VMEvent.TOASTDIALOG("Profile is null")
            setupProfile.value?.nus.isNullOrBlank() && !isMerchantViewVisible -> _viewModelEvent.value = VMEvent.TOASTDIALOG("NIBSS NUNS is null or empty")
            setupProfile.value?.povas.isNullOrBlank() && !isMerchantViewVisible -> _viewModelEvent.value = VMEvent.TOASTDIALOG("NIBSS POVAS is null or empty")
            setupProfile.value?.interswitch.isNullOrBlank() && !isMerchantViewVisible -> _viewModelEvent.value = VMEvent.TOASTDIALOG("Interswitch is null or empty")
            setupProfile.value?.journal.isNullOrBlank() && !isMerchantViewVisible -> _viewModelEvent.value = VMEvent.TOASTDIALOG("Journal URL is null or empty")
            setupProfile.value?.terminalId.isNullOrBlank() && isMerchantViewVisible -> _viewModelEvent.value = VMEvent.TOASTDIALOG("Terminal ID is null or empty")
            else -> {
                val msave: Boolean = mproxy.saveSetupProfile(setupProfile.value)
                if (msave) {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Profile setup saved successfully")
                    _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Profile setup saved successfully", 2)
                }
            }
        }
    }

    fun displayDefaultProcessor() {
             setupProfile.value = mproxy.retrievedProfileSetup()
            if (setupProfile.value?.nus != null){
                setupProfile.value?.defaultprocessor.let { updateValues(it!!) }
                getPosserialNo()
            }else{
                _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Finish the activity", 1)
            }

    }

    private fun getPosserialNo() {
        job = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                mproxy.initializePosDevice()
            }
            val isEMVsupport = result.isSupport.toString()

            deviceInfoHelper.value = result.devInfo
            posSerialNo.value = deviceInfoHelper.value?.getString(DeviceInfo.DEVICE_SN)
            if (isEMVsupport == "true") {

            }
        }
    }
    private fun getDeviceInfo() {
        try {
            val devInfo = DeviceHelper.getSysHandle().deviceInfo
            val vendor = devInfo.getString(DeviceInfo.DEVICE_VENDOR)
            val model = devInfo.getString(DeviceInfo.DEVICE_MODEL)
            val os_ver = devInfo.getString(DeviceInfo.DEVICE_OS_VER)
            val sn = devInfo.getString(DeviceInfo.DEVICE_SN)
            val sdk_version = devInfo.getString(DeviceInfo.DEVICE_SDK_VER)
            val firmware = devInfo.getString(DeviceInfo.DEVICE_FIRMWARE_VER)
            val hl = devInfo.getString(DeviceInfo.DEVICE_HL_VERSION)

        } catch (e: RemoteException) {}
    }

    fun updateSelectedProcessor(processorID: Int){
        if (setupProfile.value?.nus != null){
            setupProfile.value?.defaultprocessor = processorID
            mproxy.saveSetupProfile(setupProfile.value)
            if (processorID == 2){
              val mresult =  mproxy.injectMasterkeyAndEpin()
              if (mresult){
                  _viewModelEvent.value = VMEvent.TOASTDIALOG("Interswitch parameters injected successfully.")
              }
            }else{
                inkjectMasterKey()
            }
        }else{
            _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Finish the activity", 1)
        }
    }
    fun updateValues(selectedValue: Int) {
        when (selectedValue) {
            0 -> {
                radioButtonDefault.value?.nus = true
                radioButtonDefault.value?.povas = false
                radioButtonDefault.value?.interswitch = false
            }
            1 -> {
                radioButtonDefault.value?.nus = false
                radioButtonDefault.value?.povas = true
                radioButtonDefault.value?.interswitch = false
            }
            2 -> {
                radioButtonDefault.value?.nus = false
                radioButtonDefault.value?.povas = false
                radioButtonDefault.value?.interswitch = true
            }
            else -> {
                radioButtonDefault.value?.nus = true
                radioButtonDefault.value?.povas = false
                radioButtonDefault.value?.interswitch = false
            }
        }
    }
    fun inkjectMasterKey(){
        val jsonString = mproxy.sharedPreferencesManager.getString(WPConvars.download_nus_key, "")
        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
        if (!posSerialNo.value.isNullOrEmpty()){
            val nusDownloadParameter:NusDownloadParameter? = Gson().fromJson(jsonString, NusDownloadParameter::class.java)
            if (nusDownloadParameter != null){
                val mflag:Boolean = mproxy.injectMasterkeyAndEpin(nusDownloadParameter)
                if (mflag) _viewModelEvent.value = VMEvent.TOASTDIALOG("Inject Device successfully")
                else _viewModelEvent.value = VMEvent.TOASTDIALOG("Device Injection Fail")
            }
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Device has not been initialised")
        }
        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 0)
    }
    fun callHome(){
        val jsonString = mproxy.sharedPreferencesManager.getString(WPConvars.download_nus_key, "")
        if (!posSerialNo.value.isNullOrEmpty()){
            val nusDownloadParameter:NusDownloadParameter? = Gson().fromJson(jsonString, NusDownloadParameter::class.java)
            val request:CallHomeRequest = CallHomeRequest(nusDownloadParameter?.terminalid, posSerialNo.value )
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait..", 1)
            job = viewModelScope.launch {
                try {
                    var (code, msg, callhomeResponse) = mproxy.callhomeSubmit(request)
                    if (code == "00"){
                        if (callhomeResponse != null){
                            _viewModelEvent.value = VMEvent.TOASTDIALOG(callhomeResponse.description!!)
                        }else { _viewModelEvent.value = VMEvent.TOASTDIALOG(msg) }
                    }else {
                        _viewModelEvent.value = VMEvent.TOASTDIALOG(msg)
                    }

                }catch (e:Exception){
                    e.printStackTrace()
                }
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)

            }
        }
    }
    fun downloadParameter(){
        if (setupProfile.value?.terminalId != null){
            if (!posSerialNo.value.isNullOrEmpty()){
              val payload =   DownloadParameterModel(setupProfile.value?.terminalId, posSerialNo.value)
                downloadParameterOnline(payload, setupProfile.value?.defaultprocessor)
            }else{
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Unable to get POS Serial No");
            }
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Terminal ID cannot be null")
        }
    }
    private fun downloadParameterOnline(payload: DownloadParameterModel, defaultprocessor: Int?) {
           _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
            job = viewModelScope.launch {
                val (code, msg, nusDownloadParameter) = mproxy.processDownloadNusParameter(payload, defaultprocessor)
                if (code == "00"){
                    if (nusDownloadParameter?.response == "00"){
                        //save nus and povas
                        val jsonStringDownloadParameter:String = Gson().toJson(nusDownloadParameter)
                       if (defaultprocessor == ProcessorType.NIBSS_POSVAS.value)  mproxy.sharedPreferencesManager.saveString(WPConvars.download_pos_key, jsonStringDownloadParameter)
                       else mproxy.sharedPreferencesManager.saveString(WPConvars.download_nus_key, jsonStringDownloadParameter)
                        val mflagStatus:Boolean = mproxy.injectMasterkeyAndEpin(nusDownloadParameter);
                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(0, nusDownloadParameter?.description)

                    }else{
                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(0, nusDownloadParameter?.description)
                    }
                }else{
                    _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(0, msg)
                }
            }

    }

    fun iniDisplay() {
        val mresponse: SetupProfiled? = mproxy.retrievedProfileSetup()
        if (mresponse != null){
            setupProfile.value = mresponse
            profileButtonLabel.value = "Update"
        }else{
            setupProfile.value = SetupProfiled("http://nibssepms.intellifin.com.ng/nibss/api/transaction_nus", "http://nibssepms.intellifin.com.ng/nibss/api/transaction_povas", "http://104.130.26.206/interswitch/api/transaction", "http://104.130.26.206:2020/api/e_journal/addTransactions", "", "", "http://104.130.26.206:8080//nibss/api/requery")
        }
    }


    fun getConnectionMessage(): String? {
        return connectionLiveData.value
    }

    fun getSelectValue(selectValue :String){
        accountType.value = selectValue
    }
    fun getProcessorValue(selectValue :String){
        processorType.value = selectValue
    }
    //yes
    private fun preparedInizialedmodel(): EmvCardData? {
        val student = StudentData("", "", "", "", "", "", "", "",ETLPerform.getTrx())
        val emv = EmvCardData(""); emv.studentdata = student; emv.realamount = amountText.value.toString().replace("₦", "").replace(".", "").replace(",", "")
        emv.bluetoothmacAddress = posSerialNo.value
        return emv
    }
    fun  startPOSTransaction(){
        if (!isButtonClicked) {
            isButtonClicked = true
        }
        var mresposne: POSTransactionResponse? = null
        try {
            if(mproxy.isNumericOrDoubleGreaterThanZero(amount.value.toString())){
                val emvData = preparedInizialedmodel()
                if (emvData != null) {
                    mproxy.startPOSTransaction(_viewModelEvent, emvData, object: EmvCallbackInterface{
                        override fun emvReceivedSucccessful(emvData: EmvCardData?) {
                            if (emvData != null){
                                emvData.accType = accountType.value;  emvData.transactiontype = "00"
                                emvData.studentdata?.macAddress = posSerialNo.value

                                job = viewModelScope.launch {
                                    withContext(Dispatchers.Main) {
                                        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Transaction online processing", 1)    // Perform UI-related operations here
                                    }

                                    try {
                                        getDefaultProcessorID()
                                        emvData?.studentdata?.client_id = posSerialNo.value
                                        val logHistory = LogTransaction(emvData)
                                        if (logHistory != null){
                                        if(setupProfile.value?.requery != null){
                                            val purchaseRequest:IntellifinPurchaseRequest = getPurchaseRequest(emvData)
                                            var (code, msg, mresult) = mproxy.processNibbsPurchase(purchaseRequest, setupProfile.value?.defaultprocessor)
                                            if (code == "00" ){
                                                mresposne = prepPOSResponse(emvData, purchaseRequest, mresult!!)
                                                mresposne?.amount = mresposne?.amount?.takeIf { it.isNotBlank() }?.toDouble()?.div(100)?.toString() ?: "0"
                                                GlobalScope.launch {
                                                    mresposne?.let { notifyingIntellifinWebhook(it)}
                                                }
                                                withContext(Dispatchers.Main) {
                                                    emvData.RRN = purchaseRequest.rrn; mresposne!!.rrn = purchaseRequest.rrn
                                                    val mresult2 =  saveHistoryLog(emvData, mresposne!!)
                                                    mresposne?.transRef = emvData.studentdata?.client_trans_id
                                                    _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE(222, mresposne!!)
                                                }


                                            }
                                            else
                                            {
                                                mresposne = prepPOSResponse(emvData, purchaseRequest, mresult!!)
                                                mresposne?.amount = mresposne?.amount?.takeIf { it.isNotBlank() }?.toDouble()?.div(100)?.toString() ?: "0"
                                                if (code == "P01"){

                                                    if (setupProfile.value?.defaultprocessor == 1 || setupProfile.value?.defaultprocessor == 0){
                                                        withContext(Dispatchers.Main){  _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Transaction timed out after 80 seconds. Please wait,while  re-requery.", 1) } //Transaction timed out after 80 seconds. Please wait, then re-requery the transaction to obtain the final transaction status.
                                                        val requeryRequest = NibssRequeryRequest(purchaseRequest.rrn)
                                                        val (codereq, msgreq, mresultreq) =  mproxy.requeryNibssTransaction(requeryRequest);
                                                        msg = msgreq
                                                        if (codereq == "00"){
                                                            mresposne?.responseCode = mresultreq?.actual_response_code; mresposne?.responseDescription = mresultreq?.description
                                                            mresposne?.rrn = purchaseRequest.rrn
                                                        }else{
                                                            mresposne?.responseCode = "99"; mresposne?.responseDescription = "No response from server"
                                                          /*  GlobalScope.launch {
                                                                val (codev, msgv, mresultv) = mproxy.processNibbsPurchase(purchaseRequest, setupProfile.value?.defaultprocessor, 4)
                                                            }*/
                                                        }
                                                    }else {
                                                        mresposne?.responseCode = "99"; mresposne?.responseDescription = "No response from server"
                                                        /*GlobalScope.launch {
                                                            val (codev, msgv, mresultv) = mproxy.processNibbsPurchase(purchaseRequest, setupProfile.value?.defaultprocessor, 4)
                                                        }*/
                                                    }
                                                    withContext(Dispatchers.Main) {
                                                        val mresult2 =  saveHistoryLog(emvData, mresposne!!, purchaseRequest)
                                                        mresposne?.transRef = emvData.studentdata?.client_trans_id
                                                        //mresposne?.transRef = mresposne?.rrn
                                                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE(222, mresposne!!)
                                                    }

                                                }
                                                else
                                                {
                                                    withContext(Dispatchers.Main) {
                                                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, msg)
                                                    }
                                                }


                                            }
                                        }else{
                                            withContext(Dispatchers.Main) {
                                                _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, "Please make sure you setup requery endpoint")
                                            }
                                        }

                                        }else{
                                                //Log history cannot be null
                                        }

                                    }catch (e : Exception){
                                        withContext(Dispatchers.Main) {
                                            e.message.let { _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, it.toString()) }
                                        }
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

            }else{
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Amount is not valid")
            }
        }catch (ex:Exception){
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Please check network connection.")
        }
        isButtonClicked = false
    }

    private suspend fun notifyingIntellifinWebhook(vres:POSTransactionResponse) {
        val request: IntellifinWebHookNotification = getPrepOfJournal(vres)
        try {
           val (code, msg, mresponse) = mproxy.NotifyIntellifinJournal(request)
            if (mresponse != null && code == "00"){
                //_viewModelEvent.value = VMEvent.TOASTDIALOG("Notification sent successfully");
            }
        }catch (e: Exception){
            e.printStackTrace()
        }
    }

  private  fun extractDateComponentsManually(dateString: String): Triple<String, String, String>? {
       try {
           val components = dateString.split("-")
           if (components.size == 3) {
               val year = components[0].substring(2) // Extract last two characters
               val month = String.format("%02d", components[1].toInt()) // Format month with leading zero
               val day = String.format("%02d", components[2].toInt()) // Format day with leading zero
               return Triple(year, month, day)
           }
       }catch (e:Exception){
           e.printStackTrace()
       }
      return null
    }
   private fun getFormatedDated(mdate: String): String{
        val dateComponents = extractDateComponentsManually(mdate)
        return if (dateComponents != null) {
            val (year, month, day) = dateComponents
            "${year}/${month}/${day}"
        } else {
            ""
        }

    }

    private fun getPrepOfJournal(vres: POSTransactionResponse): IntellifinWebHookNotification {
        val mdateFormat = vres.transDate?.let { getFormatedDated(it) }
        return  IntellifinWebHookNotification(
            vres.merchantName ?: "", vres.terminalId ?: "", "${mdateFormat} ${vres.transTime}", "PURCHASE", vres.responseDescription ?: "", vres.cardType ?: "", vres.aid ?: "",
            vres.pan ?: "", vres.expireDate ?: "", vres.merchantid ?: "", vres.rrn ?: "", vres.authcode ?: "", vres.accountType ?: "", vres.amount ?: "", "0.00", vres.amount ?: "", vres.responseDescription ?: "", vres.customerPhoneNo ?: ""
        )
    }

    private fun getDefaultProcessorID() {
         try {
                val mresult = mproxy.sharedPreferencesManager.getString(WPConvars.intellifin_profile_setup_key, "")
                if (!mresult.isNullOrBlank()){
                    setupProfile.value = Gson().fromJson(mresult, SetupProfiled::class.java)
                }
            }catch (e:Exception){
                e.printStackTrace()
            }

    }

    fun mapCodeToString(code: String): String {
        return when (code) {
            "00" -> "Default"
            "10" -> "Saving"
            "20" -> "Current"
            "30" -> "Credit"
            else -> "Default"
        }
    }
    private fun prepPOSResponse(emvData: EmvCardData, req: IntellifinPurchaseRequest, res: IntellifinNibssResponse): POSTransactionResponse {
        var mresponse: POSTransactionResponse = POSTransactionResponse(res.response, res.response, "PURCHASE", emvData.aid, emvData.cardExpiryDate, emvData.cardHolderName, emvData.cardName)
        try {
            mresponse.ac = emvData.ac; mresponse.authcode = res.authid; mresponse.amount = req.amount; mresponse.merchantName = req.merchant_address
            mresponse.batchno = "0"; mresponse.merchantid = req.merchantid; mresponse.pan = emvData.pan?.let { maskPan(it) }; mresponse.rrn = res.rrn;
            mresponse.stan = res.stan; mresponse.sequenceno = emvData.cardSequenceNo; mresponse.terminalId = req.terminalid; mresponse.transRef = res.rrn; mresponse.tsi = emvData.tsi
            mresponse.tvr = emvData.tvr; mresponse.responseDescription = res.description
            mresponse.accountType = mapCodeToString(accountType.value!!)  //getDescription of the Account Type
            val (formattedDate, formattedTime, combinedDateTime) = getCurrentDateTime()
            mresponse.transDate = formattedDate; mresponse.transTime = formattedTime
        }catch (e:Exception){
            e.printStackTrace()
        }

        return  mresponse
    }

    fun maskPan(pan: String): String {
        // Assuming PAN length is at least 6 characters
        val maskedPan = StringBuilder(pan.substring(0, 6))
        for (i in 6 until pan.length - 4) {
            maskedPan.append('*')
        }
        maskedPan.append(pan.substring(pan.length - 4))
        return maskedPan.toString()
    }
    fun getCurrentDateTime(): Triple<String, String, String> {
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val currentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        return Triple(currentDate, currentTime, "$currentDate $currentTime")
    }

    private fun getPurchaseRequest(emvData: EmvCardData): IntellifinPurchaseRequest {
        var mresponse: IntellifinPurchaseRequest = IntellifinPurchaseRequest("")
        val vrrn = "${mproxy.extractCharactersAndPad( mproxy.getCurrentUnixTime11Digits().toString(), 9)}${Counter.generateCount()}"
        try {
            val jsonString:String = mproxy.sharedPreferencesManager.getString(WPConvars.download_nus_key, "")
            if (!jsonString.isNullOrBlank()){
                val nus:NusDownloadParameter? = Gson().fromJson(jsonString, NusDownloadParameter::class.java)
                if (nus != null){
                    mresponse.terminalid = nus.terminalid; mresponse.amount = formatDoubleToTwoDigitString(amount.value!!); mresponse.iccdata = emvData.iccData
                    mresponse.currency_code = nus.currency_code; mresponse.merchant_address = nus.merchant_address; mresponse.merchantid = nus.merchantid
                    mresponse.merchant_category_code = nus.merchant_category_code; mresponse.panseqno = emvData.cardSequenceNo; mresponse.pinblock = emvData.pindata
                    mresponse.track2 = emvData.track2; mresponse.transtype; mresponse.rrn = vrrn
                }
            }

        }catch (e:Exception){
            e.printStackTrace()
        }
        return  mresponse;
    }
    fun formatDoubleToTwoDigitString(value: Double): String {
        val shiftedValue = (value * 100).toLong()
        return shiftedValue.toString()
    }


    private suspend fun saveHistoryLog(emvModel: EmvCardData?, posRes: POSTransactionResponse): Boolean {
        var mresponse:Boolean = false
        var his = emvModel?.studentdata?.client_trans_id?.let { mproxy.getTransactionHistoryByLocalref(it) };
        try {
            his?.aid = posRes.aid; his?.responseCode = posRes.responseCode; his?.responseMessage = posRes.responseDescription; his?.cardHolderName = posRes.cardHolderName
            his?.transactionType = posRes.transactionType; his?.expireDate = posRes.expireDate; his?.accountType = posRes.accountType; his?.cardType = posRes.cardType; his?.terminalId = posRes.terminalId; his?.transTime = posRes.transTime; his?.transDate = posRes.transDate; his?.customerName = posRes.merchantName
            his?.rrn = posRes.rrn; his?.authCode = posRes.authcode; his?.stan = posRes.stan; his?.pan = posRes.pan; his?.remote_reference = posRes.rrn;
            his?.amount = if (!posRes.amount.toString().isNullOrBlank() && !posRes.amount.toString().contains("null")) { posRes.amount?.toDoubleOrNull() } else { amount.value }

            _viewModelEvent.value = his?.let { VMEvent.SHOW_RECEIPT(it) }
            val mresult = his?.let { mproxy.logTransactionHistory(it) }
        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, e.message)
        }
        return  mresponse
    }
    private suspend fun saveHistoryLog(emvModel: EmvCardData?, posRes: POSTransactionResponse, request: IntellifinPurchaseRequest ): Boolean {
        var mresponse:Boolean = false
        var his = emvModel?.studentdata?.client_trans_id?.let { mproxy.getTransactionHistoryByLocalref(it) };
        try {
            if (posRes?.responseCode == "99" || posRes?.responseCode == "P01" ||  posRes?.responseCode?.isNullOrBlank() == true){
                val (formattedDate, formattedTime, combinedDateTime) = getCurrentDateTime()
                his?.aid = emvModel?.aid; his?.responseCode = "99"; his?.responseMessage = "No response"; his?.cardHolderName = emvModel?.cardHolderName;
                his?.transactionType = request?.transtype; his?.expireDate = emvModel?.cardExpiryDate; his?.accountType = "00"; his?.cardType = posRes.cardType; his?.terminalId = request.terminalid; his?.transDate = formattedDate; his?.transTime = formattedTime; his?.customerName = posRes.merchantName
                his?.rrn = request.rrn; his?.authCode = posRes.authcode; his?.stan = posRes?.stan; his?.pan = posRes.pan; his?.remote_reference = posRes.rrn;
                his?.amount = if (!posRes.amount.toString().isNullOrBlank() && !posRes.amount.toString().contains("null")) { posRes.amount?.toDoubleOrNull() } else { amount.value }
            }else {
                his?.aid = posRes.aid; his?.responseCode = posRes.responseCode; his?.responseMessage = posRes.responseDescription; his?.cardHolderName = posRes.cardHolderName
                his?.transactionType = posRes.transactionType; his?.expireDate = posRes.expireDate; his?.accountType = posRes.accountType; his?.cardType = posRes.cardType; his?.terminalId = posRes.terminalId; his?.transTime = posRes.transTime; his?.transDate = posRes.transDate; his?.customerName = posRes.merchantName
                his?.rrn = posRes.rrn; his?.authCode = posRes.authcode; his?.stan = posRes.stan; his?.pan = posRes.pan; his?.remote_reference = posRes.rrn;
                his?.amount = if (!posRes.amount.toString().isNullOrBlank() && !posRes.amount.toString().contains("null")) { posRes.amount?.toDoubleOrNull() } else { amount.value }

            }

            _viewModelEvent.value = his?.let { VMEvent.SHOW_RECEIPT(it) }
            val mresult = his?.let { mproxy.logTransactionHistory(it) }
        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, e.message)
        }
        return  mresponse
    }

    private suspend fun LogTransaction(emvModel: EmvCardData?): Transaction_History? {
        var mresponse:Transaction_History? = null;
        try {
            val history = Transaction_History(0, emvModel?.studentdata?.client_trans_id, emvModel?.studentdata?.macAddress, 4, emvModel?.studentdata?.client_trans_id, amount.value?.toDouble(), "POS Transaction", "", "P01"
                , "Pending...")
            val mresult = mproxy.logTransactionHistory(history)
            if (mresult == true) mresponse = history
        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, e.message)
        }
        return mresponse
    }

    fun setAmount(vamountText: String?, paymentRef: String?){
        try {
            amount.value = vamountText?.toDoubleOrNull()
            paymentref.value = paymentRef
            //amount.value = 2.00
            //paymentref.value = "23823823"


            //val mamount = String.format("%.2f", amount.value)

            var mamount = currencyFormatter(amount.value!!.toDouble())
            if(!mamount!!.contains(".")){mamount = "$mamount.00"}

            amount.value.let { amountText.value = "₦${mamount}" }
            job = viewModelScope.launch {
                val result = withContext(Dispatchers.IO) {
                    mproxy.initializePosDevice()
                }
                val isEMVsupport = result.isSupport.toString()

                deviceInfoHelper.value = result.devInfo
                posSerialNo.value = deviceInfoHelper.value?.getString(DeviceInfo.DEVICE_SN)
                if (isEMVsupport == "true"){

                    val hasPOSInjected = mproxy.sharedPreferencesManager.getString(WPConvars.key_api_key)
                    if (hasPOSInjected.isNullOrBlank()){
                        val mresposne:Boolean = mproxy.injectPOSWithAIDAndCaps(false)
                        if (mresposne){
                            mproxy.sharedPreferencesManager.saveString(WPConvars.key_api_key, "true")
                            //_viewModelEvent.value = VMEvent.TOASTDIALOG("POS has injected successfully")
                        }
                    }else { //val mresposne:Boolean = mproxy.injectPOSWithAIDAndCaps(true)
                     }
                }
                var message = "isDeviceSupport : ${isEMVsupport} and Device serial no ${posSerialNo.value}"
               // _viewModelEvent.value = VMEvent.TOASTDIALOG(message)
             }
        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.TOASTDIALOG(e.message!!)
        }

    }

    suspend fun logPrintFailed(request: List<POSTransactionResponse>, errorCode:Int, printType:String){
        if (!request.isEmpty()){

                withContext(Dispatchers.Main){  _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Logging print failure.", 1) } //Transaction timed out after 80 seconds. Please wait, then re-requery the transaction to obtain the final transaction status.
                val (codereq, msgreq, mresultreq) =  mproxy.logFailedPrinting(request, errorCode, printType);

                if (codereq == "00"){

                }else{

                }

            withContext(Dispatchers.Main) {
                _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE(222, POSTransactionResponse()!!)
            }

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
    fun transactionHistory(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("transactions", 4)
    }
    fun  navigateProfile(goTO:String?){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(goTO, 5)
    }
    fun  navigateDownload(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoDownload", 6)
    }
    fun  navigateInfo(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoInfo", 7)
    }
    fun  navigatePurchase(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigatePurchase", 1)
    }
    fun  navigatePrint(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigatePrint", 2)
    }
    fun  navigateQr(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateQr", 3)
    }
    fun  navigateSettings(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateSettings", 4)
    }
    fun transHistory(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("transHistory", 5)
    }

    fun  navigateClearData(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateClearData", 8)
    }
    fun  navigateCheckUpdate(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoUpdate", 9)
    }
    fun copyAccountNumber(){
        mproxy.copyToClipboard("Account Number Copied", virtualAccountData.value?.account_number!!)
    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }

    fun hideOrshow(){
        try {
            if  (btnHideAndseekEnable.value == false) {
                balanceAmount.value = "₦${String.format("%.2f", balance.value?.Balance ?: 0.00)}"
                bonus.value = "₦${String.format("%.2f", balance.value?.Bonus ?: 0.00)}"


                //bonus.value = "₦0.00"
                btnHideAndseekEnable.value = true

            }else{
                balanceAmount.value = "*****"
                bonus.value = "*****"
                btnHideAndseekEnable.value = false
            }
            FlatFile.prefs.push(WPConvars.hidebalance_key_id, btnHideAndseekEnable.value!!)
        }catch (e:Exception){
            val mm = e.message
        }
    }



}