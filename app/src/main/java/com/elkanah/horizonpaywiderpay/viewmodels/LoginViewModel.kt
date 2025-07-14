package com.elkanah.horizonpaywiderpay.viewmodels

import android.text.TextUtils
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.UserAccount
import com.elkanah.horizonpaywiderpay.repository.LoginRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class LoginViewModel(private val mproxy: LoginRepository):ViewModel() {
    val userDetail = MutableLiveData<UserAccount>()
    val btnEnable = MutableLiveData<Boolean>()
    val btnFingerPrint = MutableLiveData<Boolean>()
    val timeOutFlag = MutableLiveData<Boolean>()
    var job: Job? = null
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    init {
        userDetail.value = UserAccount("", "")
        btnEnable.value = false; DefaultDetectFingerPrint()

        //userDetail.value!!.username = "delight"; userDetail.value!!.userpassword = "da"
        //userDetail.value!!.username = "Gbade"; userDetail.value!!.userpassword = "da"

    }
    private fun DefaultDetectFingerPrint(){
        btnFingerPrint.value = false
    }

    fun validateLogin(){
        if ( !TextUtils.isEmpty(userDetail.value?.username) && !TextUtils.isEmpty(userDetail.value?.userpassword) ){
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait....", 1)
            job = viewModelScope.launch {
                try {
                    val mresponse = mproxy.validateUserLogin(userDetail.value!!)
                    if (mresponse != null && mresponse.code.equals("00")){
                        val mresult = Gson()?.fromJson(mresponse.jsonMessage, Registration::class.java)
                        if (mresult != null){
                            val mflag = mproxy.addRegistrationToDAOR(mresult, mresponse.jsonMessage2, mresult.api_token)
                            if (mflag) {
                                if(timeOutFlag.value!!){
                                    _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("CloseActivity", 5)
                                }else{
                                    //Get vertual acct
                                    _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("GotoDashBoard", 1)
                                }
                            }
                        }
                   }
                    else if (mresponse != null && mresponse.code.equals("02")){
                        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Go 00 to display Dialog Box if you want to change device", 4)
                    }
                    else if(mresponse != null && mresponse.msg == "" && mresponse.code.equals("-01")){
                        viewModelEvent.value = VMEvent.ALERTDIALOG("We're sorry, login unavailable at the moment. Please try again.", 1)
                        viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait....", 0)
                    }
                    else {
                        viewModelEvent.value = VMEvent.ALERTDIALOG(mresponse?.msg!!, 1)
                        viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait....", 0)
                    }
                }catch (e: NoConnectivityException){
                    showerror(e.message)
                }catch (e:Exception){
                    showerror(e.message)
                }
            }
        }else{
            viewModelEvent.value = VMEvent.ALERTDIALOG("username or password cannot be empty", 1)
        }
    }
    private fun showerror(message: String?) {
        var msg = message
        if(msg.isNullOrEmpty()){msg = "Something went wrong, please retry"}
        viewModelEvent.value = VMEvent.TOASTDIALOG(msg!!)
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }

    fun showSignup(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Signup", 2)
    }
    fun showResetPassword(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("reset", 3)
    }
    fun checkUpdate(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("checkUpdate", 6)
    }
    fun checkConnection(){
        viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("checkConnection", 7)
    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }
}