package com.elkanah.horizonpaywiderpay.viewmodels

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.RemoteException
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.DeviceHelper
import com.elkanah.horizonpaywiderpay.UpdateInfo
import com.elkanah.horizonpaywiderpay.adapters.currencyFormatter
import com.elkanah.horizonpaywiderpay.callbackinterface.EmvCallbackInterface
import com.elkanah.horizonpaywiderpay.etlutil.Counter
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.services.WiderpayService
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.horizonpay.smartpossdk.data.SysConst.DeviceInfo
import kotlinx.coroutines.*
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

class SelectAccountViewModel(private val mproxy: DashboardRepository): ViewModel()  {

    private val amount = MutableLiveData<Double?>()
    private val paymentref = MutableLiveData<String?>()

    val bankName = MutableLiveData<String?>()
    val accountBalanceTitle = MutableLiveData<String?>().apply { value = "Account Balance" }
    val amountText = MutableLiveData<String?>()
    val posSerialNo = MutableLiveData<String?>()
    val deviceInfoHelper = MutableLiveData<Bundle?>()
    val modelToshowReceipt = MutableLiveData<POSTransactionResponse>()
    val unwantedControlCardPaymentFlag = MutableLiveData<Boolean>()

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
    val totCountApproved = MutableLiveData<String?>()
    val totCountFailed = MutableLiveData<String?>()
    var merchantName = MutableLiveData<String?>()
    private var isButtonClicked = false
    var isMerchantViewVisible: Boolean = false
    val virtualAccountData = MutableLiveData<virtual_account>()
    val btnHideAndseekEnable = MutableLiveData<Boolean?>()
    val balanceAmount = MutableLiveData<String?>()
    val bonus = MutableLiveData<String?>()
    val balance = MutableLiveData<Balance?>()
    private val registration = MutableLiveData<Registration?>()
    private val determineRefreshClick = MutableLiveData<Boolean>()
    val btnRefreshEnable = MutableLiveData<Boolean>()
    val customerFullname = MutableLiveData<String?>()
    val levelFlag = MutableLiveData<Int?>()
    val showStatus = MutableLiveData<Boolean?>()
    val ussdModelToshowReceipt = MutableLiveData<UssdResponseGetRef>()
    val unwantedControlVasWithToken = MutableLiveData<Boolean>()
    val unwantedControlPosTransactionFlag = MutableLiveData<Boolean>()
    val beneficiaryDescp = MutableLiveData<String?>()
    private val localAppVersion:Int = mproxy.getAppVersionCode()
    val welcomeText = MutableLiveData<String?>()

    private val _list_of_board_messages = MutableLiveData<List<BoardMessage>?>()
    val ListOfBoardMessages: LiveData<List<BoardMessage>?>
        get() = _list_of_board_messages


    var enable_pin_status = false;
    var versionCode = "V15"

    init {
        accountType.value = "00" ;  processorType.value = "00"
        accountType.value = "00"; profileButtonLabel.value = "Save"; welcomeText.value = "Welcome back!"
        bonus.value = "₦0.00" ; btnRefreshEnable.value = true; determineRefreshClick.value = false; showStatus.value = false
        unwantedControlCardPaymentFlag.value = true; unwantedControlPosTransactionFlag.value = true ;
        beneficiaryDescp.value = "Beneficiary Name:";
        checkHideOrShowDB()
        DefaulBackgroundLoading()
        //getBalanceDetail();
        getVirtualAccount()
        checkVasAndLoadIfNotExist()

        setupProfile.value = SetupProfiled("", "", "", "","", "", "","",0)
        radioButtonDefault.value = RadioCheckProcessor(true)
        emptyIndicator.value = true; getViewTransaction(); getMerchantInfoFromFlatFile(); getViewTransactionTotal()
        //duplicateTransaction()
        CheckAppVersion(); CheckNoticeBoard()
        deleteOldRecordsOnceADay()

        val resp =  FlatFile.prefs.pull(WPConvars.enable_pin_status, false)
        if (resp){
            enable_pin_status = resp
        }


    }

    private val _connectionLiveData = MutableLiveData<String>()
    val connectionLiveData: LiveData<String> = _connectionLiveData

    fun setConnectionMessage(message: String) {
        _connectionLiveData.postValue(message)
    }
    /*
    fun setupProfileM()
    {
    //yes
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
    private fun checkHideOrShowDB(){
        try {
            btnHideAndseekEnable.value = FlatFile.prefs.pull(WPConvars.hidebalance_key_id, false)
            if (btnHideAndseekEnable.value == false){
                balanceAmount.value = "*****"
                bonus.value = "*****"
                hideText()
            }else {
                val decimalFormat = DecimalFormat("0.00")
                //balanceAmount.value = "₦" + (balance.value?.Balance?.let { decimalFormat.format(it) } ?: "0.00")
                //bonus.value = "₦" + (balance.value?.Bonus?.let { decimalFormat.format(it) } ?: "0.00")
                getViewTransactionTotal()

                //bonus.value = "₦0.00"
            }
        }catch (e:Exception){
            val mm = e.message
        }
    }
    fun hideOrshow(){
        try {
            if  (btnHideAndseekEnable.value == false) {
                //balanceAmount.value = "₦${String.format("%.2f", balance.value?.Balance ?: 0.00)}"
                //bonus.value = "₦${String.format("%.2f", balance.value?.Bonus ?: 0.00)}"

                getViewTransactionTotal()

                //bonus.value = "₦0.00"
                btnHideAndseekEnable.value = true

            }else{
                balanceAmount.value = "*****"
                bonus.value = "*****"
                hideText()
                btnHideAndseekEnable.value = false
            }
            FlatFile.prefs.push(WPConvars.hidebalance_key_id, btnHideAndseekEnable.value!!)
        }catch (e:Exception){
            val mm = e.message
        }
    }
    fun copyToClipboard(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(ussdModelToshowReceipt.value?.authCode, 2)
    }
    private  fun  checkVasAndLoadIfNotExist(){
        job = viewModelScope.launch {
            try {
                val vasBillerGroup = mproxy.getDefaultGroupDeller()
                if (vasBillerGroup == null){
                    if (registration.value != null){
                        val mresponse: List<BillerGroupsModel>? = mproxy.getBillerGroupsFromServer(registration?.value?.api_token)
                        if (mresponse != null){
                            val mresult1 = mresponse?.map { VasBillerGroup(it.id, it.name) }
                            mproxy.LogVasBillerGroup(mresult1!!)
                        }
                    }
                }
            }catch (e:Exception)
            {

            }
        }
    }
    fun storeTransferNotification(request: Transaction_History) {
        job = viewModelScope.launch {
            try {
                var resp = mproxy.logTransactionHistory(request)
                if(resp){
                    //
                }
            }catch (e: NoConnectivityException){
                showerror(e.message)
            }catch (e:Exception){
                showerror(e.message)
            }
        }
    }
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
    fun refreshButtonclick() {
        determineRefreshClick.value = true; btnRefreshEnable.value = false
        //getBalanceDetail()
    }
    private fun DefaulBackgroundLoading() {
        job =  viewModelScope.launch {
            try {
                LoadRegistrationFromFlatFile()
                if (registration.value != null) {
                    val msurname = registration?.value?.csurname ?: ""
                    val mothername = registration?.value?.cothername ?: ""
                    customerFullname.value = "$msurname $mothername"
                    levelFlag.value = registration?.value?.accountLevel
                    customerPhonenumber.value = registration?.value!!.cus_ID
                    FlatFile.prefs.push(WPConvars.merchant_name, customerFullname.value.toString())
                    var fullText = "Welcome back! ${customerFullname.value}"
                    welcomeText.value = if (fullText.length > 30) {
                        "${fullText!!.substring(0, 27)}..." // Truncate and add "..."
                    } else {
                        fullText
                    }

                    //check pin/reset
                    var pinData = FlatFile.prefs.pull(WPConvars.biometric_flag_pay_pin, "")
                    var pinDataUser = FlatFile.prefs.pull(WPConvars.biometric_flag_pay_pin_user, "")
                    if(!pinData.isNullOrBlank()){
                        if(pinDataUser.isNullOrBlank() || (!pinDataUser.isNullOrBlank() && !pinDataUser.equals(registration?.value?.cus_ID.toString())  )){
                            //reset
                            FlatFile.prefs.push(WPConvars.biometric_flag_pay_pin, "")
                            FlatFile.prefs.push(WPConvars.biometric_flag_pay_pin_user, "")
                            FlatFile.prefs.push(WPConvars.biometric_flag_pay, false)
                        }

                    }
                }else {
                    val mresponse = mproxy.getRegistrationOnly()
                    if (mresponse != null) {
                        val msurname = mresponse.csurname ?: ""
                        val mothername = mresponse.cothername ?: ""
                        customerFullname.value = "$msurname $mothername"
                        levelFlag.value = mresponse.accountLevel
                        customerPhonenumber.value = mresponse.cus_ID
                        FlatFile.prefs.push(WPConvars.merchant_name, customerFullname.value.toString())
                    }
                    LoadRegistrationFromFlatFile()
                }
                //getBalanceDetail()
            } catch (e:Exception){
                val mm = e.message
            }
        }
    }
    private fun CheckAppVersion() {
        viewModelScope.launch {
            try {
                val reg = mproxy.getRegistrationOnly()
                if (reg != null){
                    val phone = PhoneOnly(reg.cphoneno)
                    val mresponse:UpdateInfo? = mproxy.getAppVersion(phone, reg.api_token)
                    if (mresponse != null && mresponse.versionCode != null && mresponse.versionType != null){
                        val appVersionString = mresponse.versionCode
                        val appVersionTypeString = mresponse.versionType


                                FlatFile.prefs.push(WPConvars.update_force_flag, appVersionTypeString)
                                FlatFile.prefs.push(WPConvars.update_version_flag, appVersionString)
                                if (localAppVersion < appVersionString){
                                   //_viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(appVersionTypeString.toString(), 17)
                                }


                    }
                }
            }catch (e:Exception){

            }
        }
    }

    private fun CheckNoticeBoard() {
        viewModelScope.launch {
            try {
                val reg = mproxy.getRegistrationOnly()
                if (reg != null){
                    val phone = PhoneOnly(reg.cphoneno)
                    val mresponse:MessageBoard? = mproxy.getNoticeBoard(phone, reg.api_token)
                    if (mresponse != null && mresponse.status == 1 && !mresponse.messages.isNullOrEmpty()){
                        val activeMessages = mresponse.messages.filter { it.status == 1 }

                        // If there are active messages, update the UI
                        if (activeMessages.isNotEmpty()) {
                            withContext(Dispatchers.Main) {
                                //updateNoticeBoard(activeMessages)
                                _list_of_board_messages.value = activeMessages
                            }
                        }

                        val msgString = Gson().toJson( mresponse.messages)
                        //_viewModelEvent.value = VMEvent.ALERTDIALOG(msgString,0)
                        FlatFile.prefs.push(WPConvars.notice_board, mresponse)



                    }
                }
            }catch (e:Exception){

            }
        }
    }
    private fun LoadRegistrationFromFlatFile()
    {
        val jsonString = FlatFile.prefs.pull(WPConvars.widerpay_user_profile, "")
        if (!jsonString.isNullOrBlank()){
            registration.value = Gson().fromJson(jsonString, Registration::class.java)
        }
    }
     fun getBalanceDetail(cpin:String = ""){
        job = viewModelScope.launch {
            try {
                //if (determineRefreshClick.value == true)
                    viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 1)
                val mresponse = mproxy.getBalance(cpin)
                if (mresponse != null && mresponse.code.equals("00")){
                    val mresult = Gson()?.fromJson(mresponse.jsonMessage, Balance::class.java)
                    if (mresult != null){
                        balance.value = mresult;
                        if (btnHideAndseekEnable.value == true){
                            balanceAmount.value = "₦" + String.format("%.2f", balance?.value?.Balance)
                            bonus.value = "₦" + String.format("%.2f", balance?.value?.Bonus)

                        }

                        var balanceMain = "₦" + String.format("%.2f", balance?.value?.Balance)
                        if(balance?.value?.Balance != null){balanceMain =  "₦" + mproxy.currencyFormatter(balance?.value?.Balance!!)!!
                        }
                        FlatFile.prefs.push(WPConvars.balance_flag, balance.value?.Balance.toString())
                        FlatFile.prefs.push(WPConvars.bonus_flag, balance?.value?.Bonus.toString())
                        _viewModelEvent.value = VMEvent.ALERTDIALOG(balanceMain,0)
                    }else {
                        if (btnHideAndseekEnable.value == true)  balanceAmount.value = "₦0.00"
                    }
                }else{
                    //mresponse?.msg.let { viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()) }
                    _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse?.msg.toString())
                }
                btnRefreshEnable.value = true // Enable Refresh button
            }catch (e: NoConnectivityException){
                showerror(e.message)
            }catch (e:Exception){
                showerror(e.message)
            }
            //if (determineRefreshClick.value == true)
                viewModelEvent.value = VMEvent.PROGRESSDIALOG("Disable Progressbar", 0)
            btnRefreshEnable.value = true
        }
    }
    fun verifyPinWithBalance(cpin:String = "", flag:Int){
        job = viewModelScope.launch {
            try {
                //if (determineRefreshClick.value == true)
                viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 1)
                var pinStatus = false
                val acCODE =  FlatFile.prefs.pull(WPConvars.accessCode, "")
                if(acCODE.isNotEmpty() && (acCODE == cpin)){
                    pinStatus = true
                    _viewModelEvent.value = VMEvent.ALERTDIALOG("success",flag)
                }else{
                    val mresponse = mproxy.getBalance(cpin)
                    if (mresponse != null && mresponse.code.equals("00")){
                        FlatFile.prefs.push(WPConvars.accessCode, cpin)
                        _viewModelEvent.value = VMEvent.ALERTDIALOG("success",flag)
                    }else{
                        _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse?.msg.toString())
                    }
                    //btnRefreshEnable.value = true // Enable Refresh button
                }


            }catch (e: NoConnectivityException){
                showerror(e.message)
            }catch (e:Exception){
                showerror(e.message)
            }
            //if (determineRefreshClick.value == true)
            viewModelEvent.value = VMEvent.PROGRESSDIALOG("Disable Progressbar", 0)
            //btnRefreshEnable.value = true
        }
    }
    private fun getVirtualAccount(){
        viewModelScope.launch {
            try {
                val jsonString =  FlatFile.prefs.pull(WPConvars.virtual_account_responseJsonData, "")
                if (!jsonString.isNullOrBlank()){
                    virtualAccountData.value = Gson().fromJson(jsonString, virtual_account::class.java)
                    //if(virtualAccountData.value?.mphone != registration.value?.cus_ID){
                        CreateVirtualAccount()
                    //}
                }else{
                    CreateVirtualAccount()
                }
            }catch (ex:Exception){
                var err = ex.message
            }
        }

    }
    private fun CreateVirtualAccount() {
        viewModelScope.launch {
            try {
                val reg = mproxy.getRegistrationOnly()
                if (reg != null){
                    val phone = PhoneOnly(reg.cus_ID)
                    val mresponse:JsonResponse? = mproxy.createVirtualAccountSub(phone, reg.api_token)
                    if (mresponse != null && mresponse.code?.contains("00") == true){
                        val responseString = mresponse.jsonMessage
                        if (!responseString.toString().isNullOrBlank()){
                            var virtualAcct = Gson().fromJson(responseString, virtual_account::class.java)
                            if (virtualAcct != null){
                                virtualAcct.mphone = reg.cus_ID!!
                                virtualAccountData.value = virtualAcct
                                FlatFile.prefs.push(WPConvars.virtual_account_responseJsonData,Gson().toJson(virtualAcct) )
                            }
                        }
                        //
                    }
                }
            }catch (e:Exception){
                e.message
            }
        }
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
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Dup Done") //what is the meaning of this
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

                            var mamount = mresponse.totamount?.let { currencyFormatter(it) } ?: ""
                            if(!mamount!!.contains(".")){mamount = "$mamount.00"}

                            if (btnHideAndseekEnable.value == false){
                               hideText()
                            }else{
                                totCount.value = mresponse.totCount
                                totCountApproved.value = mresponse.totCountApproved
                                totCountFailed.value = mresponse.totCountFailed
                                totAmount.value = mamount?.let { "NGN $it" } ?: ""
                            }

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
                  _viewModelEvent.value = VMEvent.TOASTDIALOG("Interswitch parameters injected successfully.") //akKA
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
        val mflagStatus:Boolean = mproxy.injectMasterkeyAndEpin();
        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(0, "Terminal downloaded parameters successfully.")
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
                                        //getDefaultProcessorID() yes tes YES NERGED
                                        emvData?.studentdata?.client_id = posSerialNo.value
                                        val logHistory = LogTransaction(emvData)
                                        if (logHistory != null){
                                            //Log for reversal
                                            appendToSharedPref(emvData!!)
                                        if(setupProfile.value?.requery != null){
                                            val purchaseRequest:EmvCardData = getPurchaseRequest(emvData)
                                            var (code, msg, mresult) = mproxy.processPurchase(emvData)
                                            if (code == "00" ){
                                                mresposne = prepPOSResponse(emvData, mresult)
                                               // mresposne?.amount = mresposne?.amount?.takeIf { it.isNotBlank() }?.toDouble()?.div(100)?.toString() ?: "0"
                                                withContext(Dispatchers.Main) {

                                                    if(emvData.terminalID.isNullOrBlank()){emvData.terminalID = mresult?.terminalId}
                                                    if(mresposne?.terminalId.isNullOrBlank()){mresposne?.terminalId = mresult?.terminalId}
                                                    emvData.RRN = mresult?.transRef;
                                                    val mresult2 =  saveHistoryLog(emvData, mresposne!!)
                                                    mresposne?.transRef = emvData.studentdata?.client_trans_id
                                                    _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE(222, mresposne!!)
                                                }


                                            }
                                            else
                                            {
                                                mresposne = prepPOSResponse(emvData, mresult!!)
                                                //mresposne?.amount = mresposne?.amount?.takeIf { it.isNotBlank() }?.toDouble()?.div(100)?.toString() ?: "0"
                                                if (code == "P01"){
                                                        withContext(Dispatchers.Main){  _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Transaction timed out after 45 seconds. Please wait,while  re-requery.", 1) } //Transaction timed out after 80 seconds. Please wait, then re-requery the transaction to obtain the final transaction status.
                                                        val requeryRequest = queryParameter(purchaseRequest?.studentdata?.client_trans_id)
                                                        val (codereq, msgreq, mresultreq) =  mproxy.RequeryTransaction(requeryRequest)

                                                        msg = msgreq
                                                        if (codereq == "00"){
                                                            mresposne = prepPOSResponse(emvData, mresultreq)
                                                            // mresposne?.amount = mresposne?.amount?.takeIf { it.isNotBlank() }?.toDouble()?.div(100)?.toString() ?: "0"
                                                            withContext(Dispatchers.Main) {
                                                                if(emvData.terminalID.isNullOrBlank()){emvData.terminalID = mresult?.terminalId}
                                                                if(mresposne?.terminalId.isNullOrBlank()){mresposne?.terminalId = mresult?.terminalId}
                                                                emvData.RRN = mresult?.transRef;
                                                                val mresult2 =  saveHistoryLog(emvData, mresposne!!)
                                                                mresposne?.transRef = emvData.studentdata?.client_trans_id
                                                                _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE(222, mresposne!!)
                                                            }

                                                        }else{
                                                            mresposne?.responseCode = "99"; mresposne?.responseDescription = "No response from server"

                                                        }

                                                    withContext(Dispatchers.Main) {
                                                        val mresult2 =  saveHistoryLog(emvData, mresposne!!)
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
                // Amoount is Zero go Get Card Balance
                val emvData = preparedInizialedmodel()
                if (emvData != null) {
                    mproxy.startPOSTransaction(_viewModelEvent, emvData, object: EmvCallbackInterface{
                        override fun emvReceivedSucccessful(emvData: EmvCardData?) {
                            if (emvData != null){
                                emvData.accType = accountType.value;  emvData.transactiontype = "00"
                                emvData.studentdata?.macAddress = posSerialNo.value

                                job = viewModelScope.launch {
                                    withContext(Dispatchers.Main) {
                                        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Getting card balance...", 1)    // Perform UI-related operations here
                                    }

                                    try {
                                        //getDefaultProcessorID()
                                        emvData?.studentdata?.client_id = posSerialNo.value
                                        //val logHistory = LogTransaction(emvData)
                                       // if (logHistory != null){
                                            //if(setupProfile.value?.requery != null){
                                                val purchaseRequest:EmvCardData = getPurchaseRequest(emvData)
                                                var (code, msg, mresult) = mproxy.processPurchase(emvData)
                                                if (code == "00" ){
                                                    mresposne = prepPOSResponse(emvData, mresult)
                                                    // mresposne?.amount = mresposne?.amount?.takeIf { it.isNotBlank() }?.toDouble()?.div(100)?.toString() ?: "0"
                                                    withContext(Dispatchers.Main) {

                                                        if(emvData.terminalID.isNullOrBlank()){emvData.terminalID = mresult?.terminalId}
                                                        if(mresposne?.terminalId.isNullOrBlank()){mresposne?.terminalId = mresult?.terminalId}
                                                        emvData.RRN = mresult?.transRef;
                                                        //val mresult2 =  saveHistoryLog(emvData, mresposne!!)
                                                        mresposne?.transRef = emvData.studentdata?.client_trans_id
                                                        if (mresult?.responseCode.equals("00")){
                                                            _viewModelEvent.value = VMEvent.PROCESSDONEDIALOG(mresult?.totalApprovedAmount.toString(), mresposne?.pan.toString())
                                                        }else{
                                                            accountBalanceTitle?.value = "Balance Response"
                                                            _viewModelEvent.value = VMEvent.PROCESSDONEDIALOG(mresult?.responseDescription!!, mresposne?.pan.toString())
                                                        }

                                                    }


                                                }
                                                else
                                                {
                                                    mresposne = prepPOSResponse(emvData, mresult!!)
                                                    //mresposne?.amount = mresposne?.amount?.takeIf { it.isNotBlank() }?.toDouble()?.div(100)?.toString() ?: "0"
                                                    if (code == "P01"){
                                                        withContext(Dispatchers.Main) {
                                                            _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, msg)
                                                        }
                                                    }
                                                    else
                                                    {
                                                        withContext(Dispatchers.Main) {
                                                            _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, msg)
                                                        }
                                                    }


                                                }
                                           /* }else{
                                                withContext(Dispatchers.Main) {
                                                    _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(222, "Please make sure you setup requery endpoint")
                                                }
                                            }*/

                                       // }else{
                                            //Log history cannot be null
                                       // }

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

                //_viewModelEvent.value = VMEvent.TOASTDIALOG("Amount is not valid")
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
    private fun prepPOSResponse(emvData: EmvCardData, res: POSTransactionResponse?): POSTransactionResponse? {
        var mresponse: POSTransactionResponse = POSTransactionResponse(res?.responseCode, res?.responseDescription, "PURCHASE", emvData.aid, emvData.cardExpiryDate, emvData.cardHolderName, emvData.cardName)
        try {
            mresponse.ac = emvData?.ac; mresponse.authcode = res?.authcode; mresponse.amount = res?.amount; mresponse.merchantName = res?.merchantName
            mresponse.batchno = "0"; mresponse.merchantid = res?.merchantid; mresponse.pan = emvData.pan?.let { maskPan(it) }; mresponse.rrn = res?.transRef;
            mresponse.stan = res?.stan; mresponse.sequenceno = emvData.cardSequenceNo; mresponse.terminalId = mresponse.terminalId; mresponse.transRef = res?.transRef; mresponse.tsi = emvData.tsi
            mresponse.tvr = emvData.tvr;
            mresponse.accountType = mapCodeToString(accountType.value!!)  //getDescription of the Account Type
            val (formattedDate, formattedTime, combinedDateTime) = getCurrentDateTime()
            mresponse.transDate = res?.transDate ?: formattedDate
            mresponse.transTime = res?.transTime ?: formattedTime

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

    private fun getPurchaseRequest(emvData: EmvCardData): EmvCardData {
        var mresponse: EmvCardData = emvData
        //val vrrn = "${mproxy.extractCharactersAndPad( mproxy.getCurrentUnixTime11Digits().toString(), 9)}${Counter.generateCount()}"
        try {
            val jsonString:String = mproxy.sharedPreferencesManager.getString(WPConvars.download_nus_key, "")
            if (!jsonString.isNullOrBlank()){
                val nus:NusDownloadParameter? = Gson().fromJson(jsonString, NusDownloadParameter::class.java)
                if (nus != null){
                    mresponse.terminalID = nus.terminalid; mresponse.realamount = formatDoubleToTwoDigitString(amount.value!!);
                    mresponse.cardAcceptorNameLoc = nus.merchant_address; mresponse.cardAcceptorNameLoc = nus.merchantid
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
            //set time if null
            val (formattedDate, formattedTime, combinedDateTime) = getCurrentDateTime()
            history.transDate = history?.transDate ?: formattedDate
            history.transTime = history?.transTime ?: formattedTime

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
        if(isPinAccessSelected(MenuOptions.END_OF_DAY)) {viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigatePrint", 2)}
        else{_viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("2_137", 2)}
    }
    fun  navigateQr(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateQr", 3)
    }
    fun  navigateSettings(){
        //viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateSettings", 4)
        if(isPinAccessSelected(MenuOptions.SETTINGS)) {viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateSettings", 4)}
        else{_viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("4_137", 4)}
    }
    fun transHistory(){
        if(isPinAccessSelected(MenuOptions.OFFLINE_TRANSACTION_HISTORY)) {viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("transHistory", 5)}
        else{_viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("5_137", 5)}
    }

    fun  navigateClearData(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateClearData", 8)
    }
    fun  navigateCheckUpdate(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoUpdate", 9)
    }
    fun  navigateToTransfer(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoTransferActivity", 10)
    }
    fun  navigateToTransferWiderpay(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoTransferWiderpayActivity", 14)
    }
    fun  navigateToAccountBalance(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateToAccountBalance", 15)
    }
    fun  navigateToCardBalance(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateToCardBalance", 16)
    }
    fun copyAccountNumber(){
        //mproxy.copyToClipboard(this,"Account Number Copied", virtualAccountData.value?.account_number!!)
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(virtualAccountData.value?.account_number!!, 11)
    }

    fun navigateToLogout(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateToLogout", 12)
    }

    fun  navigateToBills(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateToBills", 13)
    }
    fun  transHistoryOnline(){
        if(isPinAccessSelected(MenuOptions.ONLINE_TRANSACTION_HISTORY)) {
            viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("transHistoryOnline", 18)
        }else{
            viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("18_137", 18)
        }

    }
    fun  navigateToEnablePinAccess(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("navigateToEnablePinAccess", 10)
    }

    private fun isPinAccessSelectedOOLd(option: String): Boolean {
        val existingDataJson = FlatFile.prefs.pull(WPConvars.pin_menu_access_values, "")

        return if (existingDataJson.isNullOrEmpty()) {
            false // Return false if no data is found
        } else {
            try {
                val savedList: List<String> = Gson().fromJson(existingDataJson, object : TypeToken<List<String>>() {}.type) ?: emptyList()
                savedList.contains(option)
            } catch (e: Exception) {
                false // Return false if JSON parsing fails
            }
        }
    }


    private fun isPinAccessSelected(option: MenuOptions): Boolean {
        val existingDataJson = FlatFile.prefs.pull(WPConvars.pin_menu_access_values, "")

        return if (existingDataJson.isNullOrEmpty()) {
            false // No saved data, return false
        } else {
            try {
                val savedList: List<String> = Gson().fromJson(existingDataJson, object : TypeToken<List<String>>() {}.type) ?: emptyList()
                savedList.contains(option.name) // Compare using enum name
            } catch (e: Exception) {
                false // Return false if JSON parsing fails
            }
        }
    }


    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }



    private fun showerror(message: String?) {
        if(!message.isNullOrBlank()){

            viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
        }
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }

    private fun hideText(){
        totAmount.value = "*****"
        totCount.value = "*****"
        totCountApproved.value = "*****"
        totCountFailed.value = "*****"
    }

    fun appendToSharedPref(emvModel: EmvCardData) {
        // Retrieve the existing data
        val prefsKey = WPConvars.log_for_reversal
        val existingDataJson = FlatFile.prefs.pull(prefsKey, "")

        // Convert the JSON string to a mutable list
        val listType = object : TypeToken<MutableList<EmvCardData>>() {}.type
        val existingList: MutableList<EmvCardData> = if (!existingDataJson.isNullOrEmpty()) {
            Gson().fromJson(existingDataJson, listType)
        } else {
            mutableListOf()
        }

        // Add the new data
        existingList.add(emvModel)

        // Convert the updated list back to JSON and save it in SharedPreferences
        val updatedDataJson = Gson().toJson(existingList)
        FlatFile.prefs.push(prefsKey, updatedDataJson)
    }

    fun deleteOldRecordsOnceADay() {
        try {
            val lastExecutionKey = "last_execution_date"
            val prefs = FlatFile.prefs
            val prefsKey = WPConvars.log_for_reversal

            // Get the current date in yyyyMMdd format
            val dateFormatter = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            val currentDate = dateFormatter.format(Date())

            // Check the last execution date
            val lastExecutionDate = FlatFile.prefs.pull(lastExecutionKey, "")

            if (lastExecutionDate.isNotEmpty() && lastExecutionDate == currentDate) {
                // The function has already been called today
                return
            }

            // Proceed to delete old records
            val existingDataJson = FlatFile.prefs.pull(prefsKey, "")
            if (existingDataJson.isNotEmpty()) {
                val listType = object : TypeToken<List<EmvCardData>>() {}.type
                val dataList: List<EmvCardData> = Gson().fromJson(existingDataJson, listType)

                // Get the threshold date (3 days ago)
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_YEAR, -3)
                val threeDaysAgo = calendar.time

                // Filter out old records
                val updatedList = dataList.filter { record ->
                    val dateStr = record.studentdata?.client_trans_id?.take(8)
                    val recordDate = try {
                        dateFormatter.parse(dateStr ?: "")
                    } catch (e: Exception) {
                        null
                    }
                    recordDate?.after(threeDaysAgo) ?: false
                }

                // Save updated records
                val updatedJson = Gson().toJson(updatedList)
                FlatFile.prefs.push(prefsKey, updatedJson)
            }

            // Update the last execution date
            FlatFile.prefs.push(lastExecutionKey, currentDate)
        }catch (ex:Exception){}
    }

}