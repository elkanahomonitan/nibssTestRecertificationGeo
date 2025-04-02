package com.elkanah.horizonpaywiderpay.viewmodels

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.fingerprint.FingerprintManager
import android.os.Build
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.models.VasProductFromBiller
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch


class TopupViewModel(private val mproxy: DashboardRepository): ViewModel() {
    val verifyphoneModel = MutableLiveData<PhoneOnly?>()
    val payAmount = MutableLiveData<String?>()
    val payBtnVisibility = MutableLiveData<Boolean?>()
    val amountChecked = MutableLiveData<Boolean?>()
    val amountChecked50 = MutableLiveData<Boolean?>()
    val amountChecked100 = MutableLiveData<Boolean?>()
    val amountChecked200 = MutableLiveData<Boolean?>()
    val amountChecked500 = MutableLiveData<Boolean?>()
    val amountChecked1000 = MutableLiveData<Boolean?>()
    val amountChecked2000 = MutableLiveData<Boolean?>()
    val selectDataDisabled = MutableLiveData<Boolean>()
    val selectAmountBoxDisable = MutableLiveData<Boolean>()
    val p_phoneno = MutableLiveData<String>()
    val p_amountEntered = MutableLiveData<Double>()
    val p_amountText = MutableLiveData<String>()
    val p_network_selected = MutableLiveData<String>()
    val p_productName = MutableLiveData<String>()
    val p_vas_productFromBiller = MutableLiveData<VasProductFromBiller?>()
    val p_payment_type = MutableLiveData<Payment_Method>()
    val btnFingerPrint = MutableLiveData<Boolean>()
    val userDetail = MutableLiveData<UserAccount>()
    val timeOutFlag = MutableLiveData<Boolean>()
    val showPinView = MutableLiveData<Boolean>()
    private val registration = MutableLiveData<Registration?>()

    private val p_determined_buttonClicked = MutableLiveData<Vas_Home_ButtonClick>()

    val p_productListSelectedByBillerID = MutableLiveData<List<VasProductFromBiller>?>()

    val vlistOfVasBillerFromGroup = MutableLiveData<List<VasBillerFromGroup>?>()
    val beneficiarySelected = MutableLiveData<VasCustomerBase?>()
    val beneficiaryName = MutableLiveData<String?>()
    private  val _beneficiariesList = MutableLiveData<List<VasCustomerBase>?>()
    val beneficiariesList: LiveData<List<VasCustomerBase>?>
        get() = _beneficiariesList


    val p_selectedBillerName = MutableLiveData<String>()

    val p_meter_label = MutableLiveData<String>()
    val p_meter_text = MutableLiveData<String>()
    val p_amount = MutableLiveData<String>()
    val p_amountDisabledEdit = MutableLiveData<Boolean>()

    val p_customername = MutableLiveData<String>()
    val p_customeraddress = MutableLiveData<String>()
    val p_customer_id = MutableLiveData<String>()

    private val p_vasBillerSelected = MutableLiveData<VasBillerFromGroup>()
    private val p_vasProductSelected = MutableLiveData<VasProductFromBiller>()




    var radio_checked = MutableLiveData<Int>()
    private var job: Job? = null
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent

    private val _isProductItemsUpdated = MutableLiveData<Boolean>()
    val isProductItemsUpdated: LiveData<Boolean> get() = _isProductItemsUpdated
    init {
        payAmount.value = "PAY"; p_payment_type.value = Payment_Method.WALLET ; payBtnVisibility.value = false; selectDataDisabled.value = true; selectAmountBoxDisable.value = true
        radio_checked.value = R.id.mtn_checked; p_meter_text.value = "Enter meter number"; p_meter_label.value = "Meter Number" ; p_amountDisabledEdit.value = true
        verifyphoneModel.value = PhoneOnly("", "", "", "")
        getBeneficiaries(""); btnFingerPrint.value = false ; userDetail.value = UserAccount("", ""); LoadUserFromFlatFile();
        when(FlatFile.prefs.pull(WPConvars.biometric_flag_pay, false)){
            true -> showPinView.value = false
            else -> showPinView.value = true
        }
    }
    fun amountButtonClick(amountText:String){
        p_amountText.value = amountText
        amountChecked50.value = false; amountChecked100.value = false; amountChecked200.value = false;
        amountChecked500.value = false; amountChecked1000.value = false; amountChecked2000.value = false;
        when(amountText){
            "50" -> amountChecked50.value = true
            "100" -> amountChecked100.value = true
            "200" -> amountChecked200.value = true
            "500" -> amountChecked500.value = true
            "1000" -> amountChecked1000.value = true
            "2000" -> amountChecked2000.value = true
            else -> {amountChecked50.value = false; amountChecked100.value = false; amountChecked200.value = false;
                amountChecked500.value = false; amountChecked1000.value = false; amountChecked2000.value = false; }
        }
    }

    private fun LoadUserFromFlatFile()
    {
        try {
            val jsonString = FlatFile.prefs.pull(WPConvars.widerpay_user_profile, "")
            if (!jsonString.isNullOrBlank()){
                registration.value = Gson().fromJson(jsonString, Registration::class.java)
                p_phoneno.value = registration?.value?.cphoneno!!
            }
        }catch (ex:Exception){}
    }

    private fun getBeneficiaries(sorC:String){
        viewModelScope.launch {
            try {
                val mresponse = mproxy.getSavedBeneficiaryVas(sorC)
                if (mresponse != null){
                    _beneficiariesList.value = mresponse
                }
            }
            catch (e: NoConnectivityException){
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            }catch (e:Exception){
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            }
        }
    }

    fun validateCustomer(){
        try {
            if(p_vasBillerSelected.value == null){
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Please select provider/product.")
            }else{
                if (p_vasBillerSelected.value != null && !p_customer_id.value.isNullOrBlank()  && p_customer_id.value?.length!! >= 1){
                    val request = CustomerEnquiryRequestModel(p_customer_id.value!!, ETLPerform.getTrx(),p_vasBillerSelected.value?.billerID.toString(), p_vasBillerSelected.value?.billerSlug!!, p_productName.value!!)
                    job = viewModelScope.launch {
                        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait..", 1)
                        try {
                            val vasCustomerBaseID = Concatenate(p_vasBillerSelected.value?.billerID!!, p_customer_id.value!!)
                            var customerBase:VasCustomerBase? = getVasCustomerBaseM(vasCustomerBaseID)
                            customerBase = null
                            if (customerBase != null){
                                p_customername.value = customerBase.customerName
                                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait..", 0)
                                val reg = mproxy.getRegistrationOnly()
                                if (reg != null){
                                    val mresponse : CustomerEnquiryResponseModel? = mproxy.validateCustomer(request, reg.api_token)
                                    if (mresponse != null){
                                        if (mresponse?.error == false){
                                            if (mresponse.responseCode == "00"){
                                                p_customername.value = mresponse.responseData?.customer?.customerName.toString()
                                                val mm =  LogVasCustomerBase(mresponse)
                                            }
                                        }else {
                                            _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse.message)
                                        }
                                    }else {
                                        _viewModelEvent.value = VMEvent.TOASTDIALOG("Could not validate input value")
                                    }
                                }else {
                                    _viewModelEvent.value = VMEvent.TOASTDIALOG("User profile is empty")
                                }
                            }else {
                                val reg = mproxy.getRegistrationOnly()
                                if (reg != null){
                                    val mresponse : CustomerEnquiryResponseModel? = mproxy.validateCustomer(request, reg.api_token)
                                    if (mresponse != null){
                                        if (mresponse?.error == false){
                                            if (mresponse.responseCode == "00"){
                                                p_customername.value = mresponse.responseData?.customer?.customerName.toString()
                                                val mm =  LogVasCustomerBase(mresponse)
                                            }
                                        }else {
                                            p_customername.value = ""
                                            _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse.message)
                                        }
                                    }else {
                                        p_customername.value = ""
                                        _viewModelEvent.value = VMEvent.TOASTDIALOG("Could not validate input value")
                                    }
                                }else {
                                    p_customername.value = ""
                                    _viewModelEvent.value = VMEvent.TOASTDIALOG("User profile is empty")
                                }
                            }

                        }catch (e:Exception){
                            e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(e.message!!) }
                        }
                        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait..", 0)
                    }
                }else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Please enter a valid value.")
                }
            }

        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait..", 1)
        }
    }

    private suspend fun getVasCustomerBaseM(vasCustomerBaseID: String) = mproxy.getVasCustomerBaseByID(vasCustomerBaseID)

    private suspend fun LogVasCustomerBase(mresponse: CustomerEnquiryResponseModel) : Long {
        val vasCustomerBase = VasCustomerBase(
            Concatenate(
                p_vasBillerSelected.value?.billerID!!,
                p_customer_id.value!!
            ),
            p_vasBillerSelected.value?.billerID!!,
            p_customer_id.value!!,
            mresponse.responseData?.customer?.customerName.toString(),
            mresponse.responseData?.customer?.address,
            mresponse.responseData?.customer?.phoneNumber,
            mresponse.responseData?.customer?.emailAddress
        )
        return mproxy.InsertVasCustomerBase(vasCustomerBase)
    }

    private fun Concatenate(billerID: Int, value: String): String {
        return "${billerID.toString()}$value"
    }

    fun processVas(){
        if (p_vasProductSelected.value != null && p_amount.value != null){
            try {
                val oFlag = FlatFile.prefs.pull(WPConvars.balance_flag, 0.00)
                //if(oFlag >= p_amount.value?.toDouble()!! && !p_customer_id.value.toString().isNullOrBlank()  ) {
                if( !p_customer_id.value.toString().isNullOrBlank()  ) {
                    p_amountEntered.value = p_amount.value?.toDouble() ; p_network_selected.value = p_productName.value;  p_phoneno.value = p_customer_id.value
                    viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Go to Final Process for Vas", 3)
                }else{  _viewModelEvent.value = VMEvent.TOASTDIALOG("Insufficient balance, please fund wallet.")}
            }catch (e:Exception){
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            }
        }else {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Please make sure you select product or enter amount")
        }
    }
    fun determineButtonClick(vasHomeButtonclick: Vas_Home_ButtonClick){
        p_determined_buttonClicked.value = vasHomeButtonclick
        if (vasHomeButtonclick == Vas_Home_ButtonClick.TOP){
            selectDataDisabled.value = vasHomeButtonclick != Vas_Home_ButtonClick.TOP
        }else if (vasHomeButtonclick == Vas_Home_ButtonClick.AIRTIME_AND_DATA){
            selectAmountBoxDisable.value = false
            checkIFBilleronGroupSixExistIFNotLoad(6) //6 is for Group ID for Airtime and Data
        }else {
            changeLabelAndTextByButtonClick(vasHomeButtonclick)
            checkIFBilleronGroupSixExistIFNotLoadOther(vasHomeButtonclick.id)
        }
    }
    private fun changeLabelAndTextByButtonClick(vasHomeButtonclick: Vas_Home_ButtonClick) {
        if (vasHomeButtonclick == Vas_Home_ButtonClick.PAY_TV){
            p_meter_label.value = "Card No"; p_meter_text.value = "Enter Card No"
        }else if (vasHomeButtonclick == Vas_Home_ButtonClick.BETTING_AND_LOTTERY || vasHomeButtonclick == Vas_Home_ButtonClick.CHURCH_COLLECTION || vasHomeButtonclick == Vas_Home_ButtonClick.COLLECTION  || vasHomeButtonclick == Vas_Home_ButtonClick.TRANSPORT_TOLL_PAYMENT ){
            p_meter_label.value = "Customer No"; p_meter_text.value = "Enter Customer No"
        }
    }
    private fun checkIFBilleronGroupSixExistIFNotLoadOther(groupID: Int) {
        job = viewModelScope.launch {
            mproxy.CheckBillerFromGroup2(groupID, _viewModelEvent, vlistOfVasBillerFromGroup)
        }
    }

    private fun checkIFBilleronGroupSixExistIFNotLoad(groupID: Int) {
        job = viewModelScope.launch {
            mproxy.CheckBillerFromGroup(groupID, _viewModelEvent)
         }
    }



    fun  navigateToConfirm(){
        amountChecked.value = false
        selectNetWorkName()
        val oFlag = FlatFile.prefs.pull(WPConvars.balance_flag, 0.00)
        val oFlag_Bonus = FlatFile.prefs.pull(WPConvars.bonus_flag, 0.00)
        //if((oFlag >= p_amountEntered.value!! || oFlag_Bonus >= p_amountEntered.value!!) && !p_phoneno.value.toString().isNullOrBlank()  ) {
        if(!p_phoneno.value.toString().isNullOrBlank()  ) {
            if(!checkPhoneNumber(p_phoneno.value.toString())){_viewModelEvent.value = VMEvent.TOASTDIALOG("Please enter correct phone number."); return}
            viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Go to Final Process for Vas", 1)
        }else{  _viewModelEvent.value = VMEvent.TOASTDIALOG("Insufficient wallet balance, please fund wallet.")}

    }
    fun processVasPayment(vPin:String, activity: AppCompatActivity){
        //e0nable biometric
        var mflag = false
        when(FlatFile.prefs.pull(WPConvars.biometric_flag_pay, false)){
            true -> if(vPin.isNullOrBlank()) {mflag = true; biometricFingerprint(activity)}
            else -> {}
        }

        var packageID:String = ""
        if (vPin.length >= 4 && (p_payment_type.value == Payment_Method.WALLET || p_payment_type.value == Payment_Method.BONUS) ){
            if (p_determined_buttonClicked.value == Vas_Home_ButtonClick.AIRTIME_AND_DATA){
                packageID = p_vas_productFromBiller.value?.productID.toString()
            }else if (p_determined_buttonClicked.value == Vas_Home_ButtonClick.TOP){
                packageID = getPackageID()
            }else {
                packageID = p_vasProductSelected.value?.productID.toString()
            }
            proceedToVassPayment(packageID, vPin)
        }else {
            if ((vPin.isNullOrBlank() || vPin.length < 4 ) && !mflag) _viewModelEvent.value = VMEvent.TOASTDIALOG("Your pin must be 4 digits")
            if (p_payment_type.value == Payment_Method.WEB_PAYMENT) _viewModelEvent.value = VMEvent.TOASTDIALOG("Card payment coming soon")
        }


    }

    private fun getPackageID(): String {
        var mresponse:String = TopValuesDefault.mtn_vtu_productCode.toString()
        try {
            val networkname = Vas_VTU.valueOf(p_network_selected.value!!)
            if (networkname == Vas_VTU.MTN) mresponse = TopValuesDefault.mtn_vtu_productCode.toString()
            if (networkname == Vas_VTU.GLO) mresponse = TopValuesDefault.glo_vtu_productCode.toString()
            if (networkname == Vas_VTU.AIRTEL) mresponse = TopValuesDefault.airtel_vtu_productCode.toString()
            if (networkname == Vas_VTU.NINE_MOBILE) mresponse = TopValuesDefault.nine_mobile_vtu.toString()
        }catch (e:Exception){

        }
        return mresponse
    }

    private fun proceedToVassPayment(packageID: String, vPin: String) {
        job = viewModelScope.launch {
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
            try {
                val registration:Registration? = mproxy.getMerchantProfile()
                if (registration != null){
                    val request = VasTransactionProcess(ETLPerform.getTrx(), p_phoneno.value!!, packageID, p_phoneno.value!!, p_amountEntered.value!!, ETLPerform.getTrx(), packageID, "WEB", registration.cus_ID, registration.cemail, "", p_payment_type?.value?.name )
                    val mresponse = mproxy.postVasTransaction(request, registration.api_token, vPin)
                    if (mresponse != null && mresponse.error.equals("false") && mresponse.responseCode.equals("00")){
                        //_viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse.message)
                    }else {
                        if (mresponse != null){
                           // _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse.message)
                        }else {
                            //_viewModelEvent.value = VMEvent.TOASTDIALOG("Empty response from remote server/ Timeout")
                        }
                    }
                    logVasTransactionIntoHistory(request, mresponse)
                }else{
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("User profile cannot be null")
                }
            }catch (e:Exception){
                _viewModelEvent.value = VMEvent.TOASTDIALOG(e.message!!)
            }
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 0)
        }
    }

    private suspend fun logVasTransactionIntoHistory(request: VasTransactionProcess, mresponse: VasTransactionProcessResponseModel?) {
        try {
            val responseCode = if (mresponse != null && !mresponse.responseCode.isNullOrBlank() ) {  mresponse.responseCode } else { "P01" }
            val responseMessage = if (responseCode == "P01") { "Pending Transaction" } else { mresponse?.message }
            val his = Transaction_History(0,request.paymentReference, "", GateWayValuesDefault.VasGatewayID, request.paymentReference, request.amount, "VAS Transaction", "",  responseCode, responseMessage, "", "", "", request.packageId, mresponse?.transDate, mresponse?.transTime,
                "", request.customerName, "", "", request.phoneNumber)
            if (mresponse != null && mresponse.responseCode.contains("00") && mresponse.responseData != null && mresponse.responseData.tokenData != null && mresponse.responseData.tokenData.stdToken != null){
                his.authCode = mresponse.responseData.tokenData.stdToken.value; his.stan = mresponse.responseData.tokenData.stdToken.units; his.aid = mresponse.responseData.tokenData.stdToken.tariff
            }


            val mflag = mproxy.logTransactionHistory(his)
            _viewModelEvent.value = VMEvent.SHOW_RECEIPT(his)

        }catch (e:Exception){

        }
    }


    private fun selectNetWorkName() {
        if (radio_checked.value == R.id.mtn_checked) p_network_selected.value = Vas_VTU.MTN.name
        if (radio_checked.value == R.id.glo_checked) p_network_selected.value = Vas_VTU.GLO.name
        if (radio_checked.value == R.id.airtel_checked) p_network_selected.value = Vas_VTU.AIRTEL.name
        if (radio_checked.value == R.id.ninemobile_checked) p_network_selected.value = Vas_VTU.NINE_MOBILE.name
    }


    fun populateProductItems(flag:Boolean){
        val BillerID = getBillerIDByNetworkSelected()
        proceedToGetProductFromBillerID(BillerID, flag)

        // Notify observers that the operation is done
        _isProductItemsUpdated.postValue(true)

    }
    fun utility_populateProductItems(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("populate product", 2)
    }

    private fun proceedToGetProductFromBillerID(billerID: Int, flag:Boolean) {
            job = viewModelScope.launch {
                mproxy.ProcessedToGetBillerByLocalOrRemote(billerID, _viewModelEvent, p_productListSelectedByBillerID, flag)
            }
    }

    fun populateBiller(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("populate Biller", 1)
    }

    fun populateBeneficiaries(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("BottomSheetBeneficiaries", 4)
    }

    fun setVasBillerSelected(vasBiller: VasBillerFromGroup, flag: Boolean) {
        p_vasBillerSelected.value = vasBiller
        p_selectedBillerName.value = p_vasBillerSelected.value?.billername!!
        proceedToGetProductFromBillerID(p_vasBillerSelected.value?.billerID!!, flag)
    }

    private fun getBillerIDByNetworkSelected(): Int {
        var biller_group_Id:Int = 0
        if (radio_checked.value == R.id.mtn_checked) biller_group_Id = Top_Data_BillerID.MTN.id
        if (radio_checked.value == R.id.glo_checked) biller_group_Id = Top_Data_BillerID.GLO.id
        if (radio_checked.value == R.id.airtel_checked) biller_group_Id = Top_Data_BillerID.AIRTEL.id
        if (radio_checked.value == R.id.ninemobile_checked) biller_group_Id = Top_Data_BillerID.NINEMOBILE.id
        return  biller_group_Id
    }

    fun validateTextTo11Digit(s: CharSequence, start: Int, before: Int, count: Int){
        if (s.length >= 4) {
           radio_checked.value  = getPhoneNumberSelectedNetworkID(s.toString())
            p_phoneno.value = s.toString()
        }else{radio_checked.value = 0}
    }
    fun validateAmountDigit(s: CharSequence, start: Int, before: Int, count: Int){
        var amt = 0
        if(s.isNotEmpty()){amt = s.toString().toInt()}
        if (s.length in 1..6 && amt >= 1) {
            payAmount.value = "PAY ₦$s"
            payBtnVisibility.value = true; p_amountEntered.value = amt.toDouble()
        } else { payAmount.value = "PAY"; payBtnVisibility.value = false }
    }

    fun getPhoneNumberSelectedNetworkID(valueMain: String): Int {
        var SelectedNetworkID = 0
        var value = ""
        value = if(!valueMain.startsWith("0")){
            "0$valueMain"
        }else{
            valueMain
        }
        //Airtel
        if (value.startsWith("0701") || value.startsWith("0708") || value.startsWith("0802") || value.startsWith(
                "0808"
            ) || value.startsWith("0812") || value.startsWith("0901") || value.startsWith("0902") || value.startsWith(
                "0904"
            ) || value.startsWith("0907")
        ) SelectedNetworkID =
            R.id.airtel_checked else if (value.startsWith("0705") || value.startsWith("0805") || value.startsWith(
                "0807"
            ) || value.startsWith("0811") || value.startsWith("0815") || value.startsWith("0905") || value.startsWith(
                "0915"
            )
        ) SelectedNetworkID =
            R.id.glo_checked else if (value.startsWith("0702") || value.startsWith("0703") || value.startsWith(
                "0704"
            ) || value.startsWith("0706") || value.startsWith("0803") || value.startsWith("0806") || value.startsWith(
                "0810"
            ) || value.startsWith("0813") || value.startsWith("0814") || value.startsWith("0816") || value.startsWith(
                "0903"
            ) || value.startsWith("0906") || value.startsWith("0913")
        ) SelectedNetworkID =
            R.id.mtn_checked else if (value.startsWith("0809") || value.startsWith("0817") || value.startsWith(
                "0818"
            ) || value.startsWith("0909") || value.startsWith("0908")
        ) SelectedNetworkID = R.id.ninemobile_checked
        return SelectedNetworkID
    }
    fun onCustomCheckChanged(radio: RadioGroup?, id: Int) {
    }

    fun setVasProductSelected(vasProduct: VasProductFromBiller) {
        p_vas_productFromBiller.value = vasProduct
        p_vasProductSelected.value = p_vas_productFromBiller.value; p_network_selected.value = p_vasProductSelected.value?.productName.toString()
        p_productName.value = vasProduct.productName + if (vasProduct.amount != null) " ₦"+vasProduct.amount else ""
        try {
            val amountInt = (vasProduct.amount?.let { it.toString() } ?: "0").substringBefore(".")
            p_amount.value = amountInt.toString() ; p_amountText.value = amountInt.toString()
            p_amountDisabledEdit.value = p_amount.value!! <= 0.toString();
        } catch (e: NumberFormatException) {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Invalid input string: ${vasProduct.amount}")
        }

    }

    fun checkPhoneNumber(numB:String):Boolean{
        var newString = numB
        if (newString.startsWith("0")) {
            newString = newString.substring(1)
        }
        return newString.length == 10
    }
    fun radioProviderClicked(){
        p_productName.value = "" ; p_amountText.value = ""
    }

    fun getSelectedBeneficiary(beneficiaries: VasCustomerBase?){
        try{
            beneficiarySelected.value = beneficiaries; beneficiarySelected.value.let { beneficiaryName.value = it?.customerName}
            if (beneficiaries != null){
                p_customername.value = ""
                p_customer_id.value = beneficiaries.customerID
            }
        }catch (ex:Exception){}
    }
    fun biometricFingerprint(activity: AppCompatActivity){
        //mproxy.validateByBiometric(activity,_viewModelEvent, btnFingerPrint, userDetail, timeOutFlag)
    }



}


