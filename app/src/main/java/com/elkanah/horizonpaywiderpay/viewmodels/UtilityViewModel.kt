package com.elkanah.horizonpaywiderpay.viewmodels

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.models.PhoneOnly
import com.elkanah.horizonpaywiderpay.models.VasBillerFromGroup
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class UtilityViewModel(private val mproxy: DashboardRepository): ViewModel() {
    val verifyphoneModel = MutableLiveData<PhoneOnly?>()
    val payAmount = MutableLiveData<String?>()
    val payBtnVisibility = MutableLiveData<Boolean?>()
    val amountChecked = MutableLiveData<Boolean?>()

    val vlistOfVasBillerFromGroup = MutableLiveData<List<VasBillerFromGroup>?>()
    val p_productListSelectedByBillerID = MutableLiveData<List<VasProductFromBiller>?>()

    val p_selectedBillerName = MutableLiveData<String>()
    val p_ProductName = MutableLiveData<String>()

    val p_meter_label = MutableLiveData<String>()
    val p_meter_text = MutableLiveData<String>()
    val p_amount = MutableLiveData<String>()
    val p_amountDisabledEdit = MutableLiveData<Boolean>()

    val p_customername = MutableLiveData<String>()
    val p_customeraddress = MutableLiveData<String>()
    val p_customer_id = MutableLiveData<String>()

    private val p_vasBillerSelected = MutableLiveData<VasBillerFromGroup>()
    private val p_vasProductSelected = MutableLiveData<VasProductFromBiller>()

    private val p_determined_buttonClicked = MutableLiveData<Vas_Home_ButtonClick>()


    private var job: Job? = null
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    init {
        payAmount.value = "PAY" ; payBtnVisibility.value = false; p_meter_text.value = "Enter meter number"; p_meter_label.value = "Meter Number" ; p_amountDisabledEdit.value = true
    }
    fun determineButtonClick(vasHomeButtonclick: Vas_Home_ButtonClick){
        p_determined_buttonClicked.value = vasHomeButtonclick
        changeLabelAndTextByButtonClick(vasHomeButtonclick)
        checkIFBilleronGroupSixExistIFNotLoad(vasHomeButtonclick.id) //6 is for Group ID for Airtime and Data
        /*if (vasHomeButtonclick == Vas_Home_ButtonClick.TOP){  Top
            selectDataDisabled.value = vasHomeButtonclick != Vas_Home_ButtonClick.TOP
        }else if (vasHomeButtonclick == Vas_Home_ButtonClick.AIRTIME_AND_DATA){
            selectAmountBoxDisable.value = false

        }*/

    }

    private fun changeLabelAndTextByButtonClick(vasHomeButtonclick: Vas_Home_ButtonClick) {
        if (vasHomeButtonclick == Vas_Home_ButtonClick.PAY_TV){
            p_meter_label.value = "Card No"; p_meter_text.value = "Enter Card No"
        }else if (vasHomeButtonclick == Vas_Home_ButtonClick.BETTING_AND_LOTTERY || vasHomeButtonclick == Vas_Home_ButtonClick.CHURCH_COLLECTION || vasHomeButtonclick == Vas_Home_ButtonClick.COLLECTION){
            p_meter_label.value = "Customer No"; p_meter_text.value = "Enter Customer No"
        }
    }

    fun populateBiller(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("populate Biller", 1)
    }
    private fun checkIFBilleronGroupSixExistIFNotLoad(groupID: Int) {
        job = viewModelScope.launch {
            mproxy.CheckBillerFromGroup2(groupID, _viewModelEvent, vlistOfVasBillerFromGroup)
        }
    }
    fun validateCustomer(){
        try {
            if (p_vasBillerSelected.value != null && !p_customer_id.value.isNullOrBlank()  && p_customer_id.value?.length!! > 9){
                val request = CustomerEnquiryRequestModel(p_customer_id.value!!, ETLPerform.getTrx(),p_vasBillerSelected.value?.billerID.toString(), p_vasBillerSelected.value?.billerSlug!!, "")
                job = viewModelScope.launch {
                     try {
                         val reg = mproxy.getRegistrationOnly()
                         if (reg != null){
                             val mresponse : CustomerEnquiryResponseModel? = mproxy.validateCustomer(request, reg.api_token)
                             if (mresponse != null){
                                if (mresponse?.error == false){
                                    if (mresponse.responseCode == "00"){
                                        p_customername.value = mresponse.responseData?.customer?.customerName.toString()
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
                     }catch (e:Exception){

                     }
                }
            }else {
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Input value must be greater than 9 character")
            }
        }catch (e:Exception){

        }
    }
    fun populateProductItems(){
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("populate product", 2)
    }

    fun setVasBillerSelected(vasBiller: VasBillerFromGroup, flag:Boolean) {
        p_vasBillerSelected.value = vasBiller
        p_selectedBillerName.value = p_vasBillerSelected.value?.billername!!
        proceedToGetProductFromBillerID(p_vasBillerSelected.value?.billerID!!, flag)
    }
    private fun proceedToGetProductFromBillerID(billerID: Int, flag:Boolean) {
        job = viewModelScope.launch {
            mproxy.ProcessedToGetBillerByLocalOrRemote(billerID, _viewModelEvent, p_productListSelectedByBillerID,flag )
        }
    }

    fun setVasProductSelected(vasProduct: VasProductFromBiller) {
        p_vasProductSelected.value = vasProduct ; p_ProductName.value = p_vasProductSelected.value?.productName!!
        try {
            val realAmount = (vasProduct.amount?.let { it.toString() } ?: "0").substringBefore(".").toInt()
            p_amount.value =   realAmount.toString()
            p_amountDisabledEdit.value = realAmount <= 0
          } catch (e: NumberFormatException) {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Invalid input string: ${vasProduct.amount}")
        }

    }
    fun processVas(){
        if (p_vasProductSelected.value != null && p_amount.value != null){
            try {

            }catch (e:Exception){
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            }
        }else {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Please make sure you select product or enter amount")
        }
    }
    private fun proceedToVassPayment(packageID: String, vPin: String) {
        job = viewModelScope.launch {
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
            try {
                val registration:Registration? = mproxy.getMerchantProfile()
                if (registration != null){
                    val request = VasTransactionProcess(ETLPerform.getTrx(), p_customer_id.value!!, packageID, p_customer_id.value!!, p_amount.value?.toDouble()!!, "", packageID, "WEB", registration.cus_ID, registration.cemail, "" )
                    val mresponse = mproxy.postVasTransaction(request, registration.api_token, vPin)
                    if (mresponse != null && mresponse.error.equals("false") && mresponse.responseCode.equals("00")){
                        _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse.message)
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
        val responseCode = if (mresponse != null && !mresponse.responseCode.isNullOrBlank() ) {  mresponse.responseCode } else { "P01" }
        val responseMessage = if (responseCode == "P01") { "Pending Transaction" } else { mresponse?.message }
        val his = Transaction_History(0,request.paymentReference, "", GateWayValuesDefault.VasGatewayID, request.paymentReference, request.amount, "VAS Transaction", "",  responseCode, responseMessage, "", "", "", request.packageId, mresponse?.transDate, mresponse?.transTime,
            "", request.customerName, "", "", request.phoneNumber)
        val mflag = mproxy.logTransactionHistory(his)
        _viewModelEvent.value = VMEvent.SHOW_RECEIPT(his)
    }



}
