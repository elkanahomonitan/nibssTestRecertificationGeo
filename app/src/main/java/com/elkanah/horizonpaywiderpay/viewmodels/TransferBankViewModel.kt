package com.elkanah.horizonpaywiderpay.viewmodels

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.models.CustomerAccountDetail
import com.elkanah.horizonpaywiderpay.models.Payment_Method
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.TransferType
import com.elkanah.horizonpaywiderpay.models.UserAccount
import com.elkanah.horizonpaywiderpay.models.UssdResponseGetRef
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.nio.charset.Charset

class TransferBankViewModel(private val mproxy: DashboardRepository) : ViewModel() {
    val amountText = MutableLiveData<String?>()
    val bankName = MutableLiveData<String?>()
    val beneficiaryName = MutableLiveData<String?>()
    val havecompletedBtnVisible = MutableLiveData<Boolean>()
    val p_accountNo = MutableLiveData<String>()
    val p_accountName = MutableLiveData<String>()
    val p_transferCharges = MutableLiveData<String>()
    val p_remark = MutableLiveData<String>()
    val p_PIN = MutableLiveData<String>()
    val p_saveBeneficiary = MutableLiveData<Boolean>()
    val ussdResponseGetRef = MutableLiveData<UssdResponseGetRef?>()
    val posResponse = MutableLiveData<POSTransactionResponse?>()
    val p_transferType = MutableLiveData<TransferType?>()
    private val finishCounting = MutableLiveData<Boolean>()
    val unwantedControlTransferFlag = MutableLiveData<Boolean>()
    val unwantedControlWiderpayAccountTransferFlag = MutableLiveData<Boolean>()
    val unwantedControlAmountFlag = MutableLiveData<Boolean>()
    val unwantedControlButtonFlag = MutableLiveData<Boolean>()
    val amountErrorText = MutableLiveData<String>()
    val walletBalance = MutableLiveData<String>()
    val totAmount = MutableLiveData<Double>()
    val sortCodeType = MutableLiveData<String>()
    val transferFlag = MutableLiveData<Boolean>()
    val paymentMethod = MutableLiveData<Payment_Method?>()
    val transactionSource = MutableLiveData<String>()
    val btnFingerPrint = MutableLiveData<Boolean>()
    val userDetail = MutableLiveData<UserAccount>()
    val timeOutFlag = MutableLiveData<Boolean>()
    val showPinView = MutableLiveData<Boolean>()
    val reversalRequestFlag = MutableLiveData<Boolean>()
    val CustomerPhoneno = MutableLiveData<String>()
    val posData = MutableLiveData<POSTransactionResponse>()
    val storedEmvCardData = MutableLiveData<EmvCardData>()
    val storedRef = MutableLiveData<String>()


    private var requeryFlag = MutableLiveData<Boolean>()
    private var registration = MutableLiveData<Registration?>()


    val bankSelected = MutableLiveData<Banks_entity?>()
    val beneficiarySelected = MutableLiveData<CustomerAccountDetail?>()

    private  val _banksList = MutableLiveData<List<Banks_entity>?>()
    val banksList: LiveData<List<Banks_entity>?>
        get() = _banksList

    private  val _beneficiariesList = MutableLiveData<List<CustomerAccountDetail>?>()
    val beneficiariesList: LiveData<List<CustomerAccountDetail>?>
        get() = _beneficiariesList

    private val _transactionResponseStatus = SingleLiveEvent<UssdResponseGetRef?>()
    val transactionResponseStatus : SingleLiveEvent<UssdResponseGetRef?>
        get() = _transactionResponseStatus

    private val amount = MutableLiveData<Double?>()
    var job: Job? = null
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    init {
        getBanks();
        sortCodeType.value?.let { sortCode ->
            getBeneficiaries(sortCode)
        }
        finishCounting.value = true; requeryFlag.value = false; havecompletedBtnVisible.value = false; p_saveBeneficiary.value = false ; unwantedControlTransferFlag.value = false; unwantedControlWiderpayAccountTransferFlag.value = false ; unwantedControlAmountFlag.value = false ; unwantedControlButtonFlag.value = false
        walletBalance.value = mproxy.getWalletBalance(); p_transferType.value = TransferType.NIP_TRANSFER; reversalRequestFlag.value = false
        btnFingerPrint.value = false; userDetail.value = UserAccount("", "");
        when(FlatFile.prefs.pull(WPConvars.biometric_flag_pay, false)){
            true -> showPinView.value = false
            else -> showPinView.value = true
        }
    }
    fun setWiderpayAccountDefault(){
        p_transferType.value = TransferType.WIPERPAY_ACCOUNT
        val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "")
        jsonString.let {  registration.value = Gson().fromJson(it, Registration::class.java) }
        setDefaultValueForWiderpayAccountToAccount()
    }
    fun accountNoOnTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        if (s.toString().length == 10) {
            p_accountNo.value = s.toString()
            validateAccountNo(p_accountNo.value)
        }
    }
    fun widerpayAccountOnTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        if (s.toString().length == 11) {
            p_accountNo.value = s.toString()

            if(!registration.value?.cus_ID.isNullOrBlank() && registration.value?.cus_ID == p_accountNo.value){
                p_accountNo.value = "" ; unwantedControlButtonFlag.value = false
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Can't transfer to your own Widerpay account. Please retry.")
            }else{validateWiderpayAccountNo(p_accountNo.value)}

        }
    }

    fun TransferBankViewModel() {
        val reg = ETLPerform.getRegistrationFile()
        if (reg != null && reg.transferCharges?.isNaN() == false){
            p_transferCharges.value = ETLPerform.approximateTwoDecimal(reg.transferCharges!!)
        }else {
            quitPOSActivity("Transfer charges has not been setup, please contact support@elkanahtech.com")
        }
    }
    private fun quitPOSActivity(msg: String) {
        _viewModelEvent.value = VMEvent.ERRORTEXTVIEW(
            "quitPos",
            msg
        )
    }
    fun bankOnTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        if (s.toString().length >= 3 && p_accountNo.value != null && p_accountNo.value.toString().length >= 10) {
            validateAccountNo(p_accountNo.value)
        }
    }
    fun phoneOnTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        if (s.toString().length == 11 ) {
            CustomerPhoneno.value = s.toString()
            enableBtn(true)
        }
    }
    fun amountOnTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
      try{
          if(s.toString().isNotEmpty()){
              var oFlag = FlatFile.prefs.pull(WPConvars.balance_flag, 0.00)
              var amt = s.toString().replace(",","")
              amountText.value = amt
              totAmount.value = if(p_transferCharges.value != null){
                  amountText.value?.replace(",", "")?.toDouble()!! + p_transferCharges.value!!.toDouble()
              }else{ amountText.value!!.toDouble()}

              if(s.toString().isNotEmpty() && amt.toDouble() < 100.00 && transferFlag.value!!){
                  amountErrorText.value = "Amount must be between ₦100.00 and ₦999,999.00"
              }
            /*  else if(oFlag < totAmount.value!!){
                  //amountErrorText.value = "You don't have enough Balance, please fund your wallet"
              }*/
              else{amountErrorText.value = ""}

              var df = setAmount(s.toString())
              df.let {//amountText.value = it
              }

              unwantedControlAmountFlag.value = (s.toString().isNotEmpty() && amt.toDouble() < 100.00 && transferFlag.value!!)
              //unwantedControlButtonFlag.value = (s.toString().isNotEmpty() && amt.toDouble() < 100.00) || oFlag < amt.toDouble() || oFlag < totAmount || amountErrorText.value.equals("")
              if((s.toString().isNotEmpty() && amt.toDouble() >= 100.00 && amountErrorText.value.equals("") && transferFlag.value!!) || (s.toString().isNotEmpty() && !transferFlag.value!!)){unwantedControlButtonFlag.value = true}else{unwantedControlButtonFlag.value = false}


              //override
              if(s.toString().isNotEmpty() && amt.toDouble() >= 100.00 && amountErrorText.value.equals("") && !p_accountNo.value.isNullOrBlank() ){
                  unwantedControlButtonFlag.value = true
              }

          }else{amountText.value = ""}
      }catch (ex:Exception){}

    }
    private fun validateAccountNo(vaccountNo: String?) {
        if (vaccountNo != null && vaccountNo.length >= 10){
            if (bankSelected.value?.sortcode != null && bankSelected.value?.sortcode?.length!! >= 1){
                processValidateAccountNo(vaccountNo)
            }else {_viewModelEvent.value = VMEvent.TOASTDIALOG("Please make sure you select a bank")}
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Please make sure account no is up to 10 digit character")
        }
    }
    private fun validateWiderpayAccountNo(vaccountNo: String?) {
        if (vaccountNo != null && vaccountNo.length >= 11){
            processValidateWiderpayAccountNo(vaccountNo)
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Please make sure account no is up to 11 digit character")
        }
    }
    private fun processValidateWiderpayAccountNo(vaccountNo: String) {
        job = viewModelScope.launch {
            try {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.........", 1)
                val request = NameEnquiry(WPConvars.widerpay_sortcode, vaccountNo)
                val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "")
                jsonString.let {  registration.value = Gson().fromJson(it, Registration::class.java) }
                val getfromLocalDB:CustomerAccountDetail? = searchAccountDetail(request)
                if (getfromLocalDB != null){
                    p_accountName.value = getfromLocalDB.accountName.toString() ; unwantedControlWiderpayAccountTransferFlag.value = true
                    unwantedControlButtonFlag.value = true
                }else{
                    val mresponse:JsonResponse? = mproxy.getWiderpayCustomerDetails(request, registration.value?.api_token)
                    if (mresponse != null && mresponse.code.equals("00")){
                        p_accountName.value = mresponse.msg.toString() ; unwantedControlWiderpayAccountTransferFlag.value = true
                        unwantedControlButtonFlag.value = true
                    }else {
                        if (mresponse != null && !mresponse.code.isNullOrEmpty() && !mresponse.msg.isNullOrEmpty()){
                            mresponse.msg.let {   _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()); p_accountName.value = it.toString()}
                        }else {
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("Unable to verifying this account no ($vaccountNo)"); p_accountName.value = "Unable to verifying the account"
                        }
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
    private fun processValidateAccountNo(vaccountNo: String) {
        job = viewModelScope.launch {
            try {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.........", 1)
                val request = NameEnquiry(bankSelected.value?.sortcode!!, vaccountNo)
                val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "")
                jsonString.let {  registration.value = Gson().fromJson(it, Registration::class.java) }
                val getfromLocalDB:CustomerAccountDetail? = searchAccountDetail(request)
                if (getfromLocalDB != null){
                    p_accountName.value = getfromLocalDB.accountName.toString() ; unwantedControlTransferFlag.value = true
                    enableBtn(true)
                }else{
                    val mresponse:JsonResponse? = mproxy.getAccountCustomerDetails(request, registration.value?.api_token)
                    if (mresponse != null && mresponse.code.equals("00")){
                        p_accountName.value = mresponse.msg.toString() ; unwantedControlTransferFlag.value = true
                        enableBtn(true)
                    }else {
                        if (mresponse != null && !mresponse.code.isNullOrEmpty() && !mresponse.msg.isNullOrEmpty()){
                            mresponse.msg.let {   _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()); p_accountName.value = it.toString()}
                        }else {
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("Unable to verifying this account no ($vaccountNo)"); p_accountName.value = "Unable to verifying the account"
                            enableBtn(false)
                        }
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

    private fun enableBtn( flag: Boolean){
        try {
            //check if reversal
            if(reversalRequestFlag.value!!){
                if(flag){
                    if(!p_accountName.value!!.isNullOrEmpty() && !CustomerPhoneno.value!!.isNullOrEmpty() && CustomerPhoneno.value!!.length == 11){
                        p_remark.value = "Reversal Request"; unwantedControlButtonFlag.value = true
                    }else{
                        p_remark.value = "Reversal Request"; unwantedControlButtonFlag.value = false
                        _viewModelEvent.value = VMEvent.TOASTDIALOG("Please enter valid phone number.")
                    }

                }else{p_remark.value = "Reversal Request"; unwantedControlButtonFlag.value = false}

            }
        }catch (ex:Exception){

        }
    }

    private suspend fun searchAccountDetail(request: NameEnquiry): CustomerAccountDetail? {
        var mresponse:CustomerAccountDetail? = null
        try {
            mresponse = mproxy.searchAccountDetail(request.accountId, request.cbnCode)
        }catch (e:Exception){
            mresponse = null
        }
        return mresponse
    }

    var lastClickTime: Long = 0
    val throttleTimeInMillis = 1000 // Time window in milliseconds
    fun finalProcess(vPin:String, activity: AppCompatActivity){
        p_PIN.value = vPin ?: ""
        var mflag = false
        when(FlatFile.prefs.pull(WPConvars.biometric_flag_pay, false)){
            true -> if(p_PIN.value.isNullOrBlank()) {mflag = true; biometricFingerprint(activity)}
            else -> {}
        }

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime >= throttleTimeInMillis) {
            lastClickTime = currentTime

            val checkValidatiom:Boolean = CheckRequireFieldValidation()
            if (checkValidatiom && vPin.length >= 4 ){
                if (p_transferType.value == TransferType.WIPERPAY_ACCOUNT){
                    processWiderpayAccountTransfer()
                }
                else if (p_transferType.value == TransferType.QRCODETRANSFER){
                    processWiderpayAccountTransfer()
                }
                else{
                    processTransfer()
                }
            }else{
                if ((vPin.isNullOrBlank() || vPin.length < 4 ) && !mflag) _viewModelEvent.value = VMEvent.TOASTDIALOG("Your pin must be 4 digits")
                //_viewModelEvent.value = VMEvent.TOASTDIALOG("Please complete all required fields before submitting the form")
            }
        }

    }
    private fun processWiderpayAccountTransfer() {
        if (registration.value != null && !registration.value?.cus_ID.isNullOrBlank()){
            val trxref = ETLPerform.getTrxWithMerchantID(registration.value?.cus_ID.toString())
            job = viewModelScope.launch {
                try {
                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 1)
                   // val logInDBLocal:Boolean = logIntoDBLocal(trxref)
                    var vHistory:Transaction_History? = null
                    //if (logInDBLocal){
                        if (p_saveBeneficiary.value == true) logAccountVerifyIntoDBIfCheckBoxChecked()
                        val request = TransferModel(registration.value?.cus_ID.toString(), amountText.value?.replace(",", "")?.toDouble()!!, p_accountNo.value.toString(), p_accountName.value.toString(), bankSelected.value?.sortcode.toString(), p_PIN.value.toString(), trxref, p_remark.value.toString(), "", paymentMethod?.value?.name?.toString())
                        val mresponse:JsonResponse? = mproxy.submitWiderpayTransferrequest(request, registration.value?.api_token.toString())
                        if (mresponse != null){
                            if (mresponse.code.equals("00")){
                                vHistory = logIntoDBLocalWithResponse(trxref, mresponse)
                            }else {
                                if (mresponse.code.equals("P01")) { mresponse.msg = "Transfer Queued Successfully"; mresponse.code = "00" }
                                vHistory = logIntoDBLocalWithResponse(trxref, mresponse)
                            }
                            ussdResponseGetRef.value = UssdResponseGetRef(mresponse.code, vHistory?.local_reference, vHistory?.amount, vHistory?.responseMessage, vHistory?.local_reference, vHistory.narration, vHistory.gatewayID.toString()  , vHistory?.customerPhoneNo, vHistory?.transDate, vHistory?.transTime, vHistory?.additionalinfo, vHistory?.customerName, vHistory?.cardType)
                            _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Display Receipt", 3)
                        }else {
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("An empty response display by remote server")
                        }
                    /*}else {
                        _viewModelEvent.value = VMEvent.TOASTDIALOG("Unable to Log transaction history into DB")
                    }*/

                }
                catch (e: NoConnectivityException){
                    e.let { showerror(it.message) }
                }catch (e:Exception){
                    e.let { showerror(it.message) }
                }
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 0)
            }
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Merchant Detail cannot be empty")
        }

    }
    private fun processTransfer() {
       if (registration.value != null && !registration.value?.cus_ID.isNullOrBlank()){
           val trxref = ETLPerform.getTrxWithMerchantID(registration.value?.cus_ID.toString())
           job = viewModelScope.launch {
               try {
                   _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 1)
                   val logInDBLocal:Boolean = logIntoDBLocal(trxref)
                   var vHistory:Transaction_History? = null
                   if (logInDBLocal){
                       if (p_saveBeneficiary.value == true) logAccountVerifyIntoDBIfCheckBoxChecked()
                        val request = TransferModel(registration.value?.cus_ID.toString(), amountText.value?.toDouble()!!, p_accountNo.value.toString(), p_accountName.value.toString(), bankSelected.value?.sortcode.toString(), p_PIN.value.toString(), trxref, p_remark.value.toString(), "", paymentMethod?.value?.name?.toString())
                       val mresponse:JsonResponse? = mproxy.submitInstanceTransferrequest(request, registration.value?.api_token.toString())
                       if (mresponse != null){
                           if (mresponse.code.equals("00")){
                               vHistory = updateHistoryLog(trxref, mresponse)
                           }else {
                                if (mresponse.code.equals("P01")) { mresponse.msg = "Transfer Queued Successfully"; mresponse.code = "00" }
                                    vHistory = updateHistoryLog(trxref, mresponse)
                                }
                            ussdResponseGetRef.value = UssdResponseGetRef(mresponse.code, vHistory?.local_reference, vHistory?.amount, vHistory?.responseMessage, vHistory?.local_reference, "NIP Bank Transfer", "3", vHistory?.customerPhoneNo, vHistory?.transDate, vHistory?.transTime, vHistory?.additionalinfo, vHistory?.customerName, vHistory?.cardType)
                            posResponse.value = POSTransactionResponse(mresponse.code,vHistory?.responseMessage,vHistory?.transactionType,vHistory?.aid,vHistory?.expireDate
                            ,vHistory?.customerName,vHistory?.cardType,vHistory?.accountType,vHistory?.terminalId,vHistory?.transDate,vHistory?.transTime,vHistory?.local_reference,vHistory?.pan,vHistory?.amount.toString()
                            ,vHistory?.amount,vHistory?.customerName, vHistory?.gatewayID.toString(),vHistory?.stan,vHistory?.customerPhoneNo,"",vHistory?.narration
                            ,vHistory?.remote_reference,vHistory?.gatewayID,"","","","","","",0,0,0.0
                            ,0.0)

                           _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Display Receipt", 3)
                       }else {
                           _viewModelEvent.value = VMEvent.TOASTDIALOG("An empty response display by remote server")
                       }
                   }else {
                       _viewModelEvent.value = VMEvent.TOASTDIALOG("Unable to Log transaction history into DB")
                   }

               }
               catch (e: NoConnectivityException){
                   e.let { showerror(it.message) }
               }catch (e:Exception){
                   e.let { showerror(it.message) }
               }
               _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 0)
           }
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Merchant Detail cannot be empty")
        }

    }

    fun RequestReversal(){
        processReversalForm()
    }
    private fun processReversalForm(){
        job = viewModelScope.launch {
            try {

                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait.....", 1)
                val storedEmv = storedEmvCardData.value
                val request = AdminChargeBackLogPOS(
                    posData.value!!.rrn!!, p_accountNo.value!!, p_accountName.value!!,
                    bankSelected.value?.sortcode!!, CustomerPhoneno.value!!,MPOSorPOS.POS, storedEmv!!)
                val mresponse:JsonResponse? = mproxy.submitReversalForm(request)
                if (mresponse != null){
                    if(mresponse.code.equals("00")){
                        //_viewModelEvent.value = VMEvent.TOASTDIALOG("Reversal Request Submitted Successfuly.")
                        _viewModelEvent.value = VMEvent.ALERTDIALOGDONE(mresponse.msg!!, 0)
                    }else if(mresponse.code.equals("-01")){
                        _viewModelEvent.value = VMEvent.ALERTDIALOGDONE(mresponse.msg!!, 1)
                    }else{
                        _viewModelEvent.value = VMEvent.TOASTDIALOG("Something went wrong, please retry.")
                    }

                }else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Empty response from remote server")
                }

                if(mresponse != null && mresponse.code == "505"){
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


    private suspend fun logAccountVerifyIntoDBIfCheckBoxChecked() {
        val customer = CustomerAccountDetail(p_accountNo.value.toString() + bankSelected.value?.sortcode.toString(), p_accountNo.value.toString(), bankSelected.value?.sortcode.toString(), p_accountName.value.toString())
        val mresponer = mproxy.addCustomerAccountDetails(customer)
    }

    private suspend fun updateHistoryLog(trxref: String, mresponse: JsonResponse): Transaction_History? {
        var history:Transaction_History? = null
        try {
            history = mproxy.getTransactionHistoryByLocalref(trxref)
            history?.responseCode = mresponse.code
            if (ETLPerform.isValidJson(mresponse.msg.toString())){

            }else{
                history?.responseMessage = mresponse.msg
            }
            if (!mresponse.jsonMessage.isNullOrBlank()){
                val tran: TransactionDateAndTimeModel = Gson().fromJson(mresponse.jsonMessage.toString(), TransactionDateAndTimeModel::class.java)
                history?.transDate = tran.transacDate; history?.transTime = tran.transTime
            }
            history.let {
            val mresult2 = mproxy.logTransactionHistory(it!!)
            }

        }
        catch (e: NoConnectivityException){
            e.let { showerror(it.message) }
        }catch (e:Exception){
            e.let { showerror(it.message) }
        }
        return  history
    }

    private suspend fun  logIntoDBLocal(trxref: String): Boolean {
        var mflag = false
       var history = Transaction_History(0)
       history.local_reference = trxref; history.remote_reference = trxref; history.gatewayID = 3; history.api_id = registration.value?.cus_ID; history.narration = "NIP Transaction"; history.customerName = p_accountName.value?.toString(); history.customerPhoneNo = p_accountNo.value.toString()
       history.additionalinfo = p_remark.value.toString(); history.cardType = bankSelected.value?.bankname.toString()
       history.responseCode = "P01"; history.responseMessage = "Request in Progress"; history.transDate = "xxxx-xx-xx"; history.transTime = "xx:xx XX" ; history.amount = amountText.value?.toDoubleOrNull()
       mflag =  mproxy.logTransactionHistory(history)
       return  mflag
    }
    private suspend fun  logIntoDBLocalWithResponse(trxref: String, mresponse: JsonResponse): Transaction_History {
        var history = Transaction_History(0)
        history.local_reference = trxref; history.remote_reference = trxref; history.gatewayID = p_transferType.value?.ID; history.api_id = registration.value?.cus_ID; history.narration = if (p_transferType.value?.ID == 6) "Widerpay Transfer Account" else "Widerpay QrCode transfer" ; history.customerName = p_accountName.value?.toString(); history.customerPhoneNo = p_accountNo.value.toString()
        history.additionalinfo = p_remark.value.toString(); history.cardType = "WIDERPAY ELKANAH"
        history.responseCode = mresponse.code; history.responseMessage = mresponse.msg; history.transDate = "xxxx-xx-xx"; history.transTime = "xx:xx XX" ; history.amount = amountText.value?.replace(",", "")?.toDoubleOrNull()
        if (!mresponse.jsonMessage.isNullOrBlank()){
            val tran: TransactionDateAndTimeModel = Gson().fromJson(mresponse.jsonMessage.toString(), TransactionDateAndTimeModel::class.java)
            history?.transDate = tran.transacDate; history?.transTime = tran.transTime
        }
        val mflag =  mproxy.logTransactionHistory(history)
        return  history
    }

    private fun CheckRequireFieldValidation(): Boolean {
            return bankSelected.value != null && !p_accountNo.value.isNullOrBlank() && !p_accountName.value.isNullOrBlank() && !p_remark.value.isNullOrBlank() && !p_PIN.value.isNullOrBlank() && !amountText.value.isNullOrBlank()
   }

    fun getSelectedBank(banks: Banks_entity?){
        bankSelected.value = banks; bankSelected.value.let { bankName.value = it?.bankname}
    }
    fun getSelectedBeneficiary(beneficiaries: CustomerAccountDetail?){
        try{
            beneficiarySelected.value = beneficiaries; beneficiarySelected.value.let { beneficiaryName.value = it?.accountName}
            if (beneficiaries != null){
                bankSelected.value = banksList.value?.firstOrNull(){it.sortcode == beneficiaries.sortCode.toString()}
                bankName.value = bankSelected.value?.bankname.toString();p_accountNo.value = beneficiaries.accountNo.toString()
                p_accountName.value = beneficiaries.accountName.toString();unwantedControlTransferFlag.value = true
            }
        }catch (ex:Exception){}
    }

    fun  navigateConfirm(){
        if (!bankSelected.value?.sortcode.isNullOrEmpty() && !p_accountNo.value.isNullOrEmpty() && !p_remark.value.isNullOrEmpty() && !amountText.value.isNullOrEmpty()){

            if(reversalRequestFlag.value!!){
                if(CustomerPhoneno.value!!.length == 11){
                    viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoConfirmActivity", 5)
                }else{ _viewModelEvent.value = VMEvent.TOASTDIALOG("Please enter correct phone number.")}

            }else{
                viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoConfirmActivity", 2)
            }
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("All fields are required")
        }

    }
    fun  widerpayAccountToAccConfirm(){
        if (!p_accountNo.value.isNullOrEmpty() && !p_remark.value.isNullOrEmpty() && !amountText.value.isNullOrEmpty()){
            setDefaultValueForWiderpayAccountToAccount()
            viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoConfirmActivity", 2)
        }else{
            _viewModelEvent.value = VMEvent.TOASTDIALOG("All fields are required")
        }

    }

    private fun setDefaultValueForWiderpayAccountToAccount() {
        try {
            p_transferCharges.value = "0.00"; bankSelected.value = Banks_entity("ETL", p_accountName.value!!)
        }catch (e:Exception){

        }

    }

    private fun showerror(message: String?) {
        message.let {
            viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString())
        }
    }

    private fun getBanks(){
        viewModelScope.launch {
            try {
                val mresponse = mproxy.getBanks()
                if (mresponse != null){
                    _banksList.value = mresponse
                }
            }
            catch (e: NoConnectivityException){
                e.let { showerror(it.message) }
            }catch (e:Exception){
                e.let { showerror(it.message) }
            }
        }
    }
    private fun getBeneficiaries(sorC:String){
        viewModelScope.launch {
            try {
                val mresponse = mproxy.getSavedBeneficiary(sorC)
                if (mresponse != null){
                    _beneficiariesList.value = mresponse
                }
            }
            catch (e: NoConnectivityException){
                e.let { showerror(it.message) }
            }catch (e:Exception){
                e.let { showerror(it.message) }
            }
        }
    }
    fun populateBanksItems(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("BottomSheetBanks", 1)
    }
    fun populateBeneficiaries(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("BottomSheetBeneficiaries", 4)
    }

    fun setAmount(vamountText: String?): String {
        try {
            amount.value = vamountText?.replace(",", "")?.toDoubleOrNull()
            val mamount = String.format("%.2f", amount.value)
            //amountText.value = "400"
            amount.value.let {
                //amountText.value = mamount
            }
            return mamount
        }
        catch (e: NoConnectivityException){
            e.let { showerror(it.message) ; return "" }
        }catch (e:Exception){
            e.let { showerror(it.message) ; return "" }
        }

    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }

    fun setSortCodeType(sortCodeType: String) {
            getBeneficiaries(sortCodeType)
    }

    fun biometricFingerprint(activity: AppCompatActivity){
        //mproxy.validateByBiometric(activity,_viewModelEvent, btnFingerPrint, userDetail, timeOutFlag)
    }

    fun getRecordByClientTransId(clientTransId: String): EmvCardData? {
        // Retrieve the existing data from SharedPreferences
        val prefsKey = WPConvars.log_for_reversal
        val existingDataJson = FlatFile.prefs.pull(prefsKey, "")

        // Convert JSON to a list of EmvCardData
        val listType = object : TypeToken<List<EmvCardData>>() {}.type
        val dataList: List<EmvCardData> = if (!existingDataJson.isNullOrEmpty()) {
            Gson().fromJson(existingDataJson, listType)
        } else {
            emptyList()
        }

        // Filter the list to find the record with the matching client_trans_id
        return dataList.find { it.studentdata?.client_trans_id == clientTransId }
    }
}