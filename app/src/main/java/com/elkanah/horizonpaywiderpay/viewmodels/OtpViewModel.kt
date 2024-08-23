package com.elkanah.horizonpaywiderpay.viewmodels

import android.os.CountDownTimer
import android.text.TextUtils
import android.util.Patterns
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.PhoneOnly
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.VerifyPhoneRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class OtpViewModel(private val mproxy: VerifyPhoneRepository):ViewModel() {
    val  signup_reset_devicechange = MutableLiveData<Int?>()
    val otp = MutableLiveData<String?>()
    val email = MutableLiveData<String?>()
    val byemail = MutableLiveData<Boolean>()
    val resetcodebtn = MutableLiveData<Boolean>()
    val resetCodebtnVisible = MutableLiveData<Boolean>()
    val resetcodeText = MutableLiveData<String?>()
    val resetcodeLabel = MutableLiveData<String?>()
    val topLevelLabel = MutableLiveData<String?>()
    private var job: Job? = null
    private val mobile_mac = MutableLiveData<String>()
    private val _phoneNo = MutableLiveData<String?>()
    private val msg_mustEleven = "Please enter valid username"
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    init {
         resetByDefault(); signup_reset_devicechange.value = 0; mobile_mac.value = FlatFile.prefs.pull<String>(
            WPConvars.mobile_mac, "")
    }
    private fun starCounting(mflag:Int){
        object : CountDownTimer(50000, 1000) {

            // Callback function, fired on regular interval
            override fun onTick(millisUntilFinished: Long) {
                //resetcodeText.value = "seconds remaining: 0:" + millisUntilFinished / 1000

                var minVal = (millisUntilFinished / 1000 / 60).toString()
                var secVal = (millisUntilFinished / 1000 % 60).toString()
                if(secVal.length < 2){ secVal = "0$secVal"
                }
                resetcodeText.value = "$minVal:$secVal"
            }

            // Callback function, fired
            // when the time is up
            override fun onFinish() {
                resetByDefault(mflag)
            }
        }.start()
    }
    private fun  countingDisplay(){
        resetcodebtn.value = false
        resetCodebtnVisible.value = true
        resetcodeLabel.value = "Waiting for OTP."
        resetcodeText.value = "0"
    }
    private fun resetByDefault(mflag:Int = 0){
        // 0 means before server response
        if (mflag == 0){
            resetCodebtnVisible.value = false
            topLevelLabel.value = "A verification code has been sent to your phone number or email."
            byemail.value = false

            countingDisplay()
            starCounting(2)
        }
        //1 means still sendiing OTP by phone no
        if (mflag == 1){
            countingDisplay()
            byemail.value = false
        }
        if (mflag == 2){
            resetcodebtn.value = true
            resetcodeLabel.value = "Didn't receive code?"
            resetcodeText.value = "Resend Code"
            byemail.value = false
        }
        //when response come by 03 which is means email
        if (mflag == 3){
            resetCodebtnVisible.value = false;
            topLevelLabel.value = "Click on send By Email button to receive OTP."
            byemail.value = true
        }
        //when send by email button click
        if (mflag == 4){
            topLevelLabel.value = "A verification code has been sent to your email address."
        }
        //when send by email response come from the server then start counting
    }
    fun  SendOTPForChangeOfDevice(mphoneNo: String?){
        signup_reset_devicechange.value = 2 // 2 indicate device change
        //if (mphoneNo != null && mphoneNo.length >= 11){
        if (!mphoneNo.isNullOrBlank()){
            _phoneNo.value = mphoneNo
            sendOTPResetPassword()
        }else{
            _viewModelEvent.value = VMEvent.ALERTDIALOG(msg_mustEleven);
        }
    }
    fun SendOTPForChangeOfPin(mphoneNo: String?){
        signup_reset_devicechange.value = 3 // That is indicator for Change Pin
        if (mphoneNo != null && mphoneNo.length >= 11){
            _phoneNo.value = mphoneNo
            sendOTPResetPassword()
        }else{
            _viewModelEvent.value = VMEvent.ALERTDIALOG(msg_mustEleven);
        }
    }
    fun SendOTPForVerifyOfPin(mphoneNo: String?){
        signup_reset_devicechange.value = 4 // That is indicator for Change Pin
        if (mphoneNo != null && mphoneNo.length >= 11){
            _phoneNo.value = mphoneNo
            sendOTPResetPassword()
        }else{
            _viewModelEvent.value = VMEvent.ALERTDIALOG(msg_mustEleven);
        }
    }
    fun  sendOTPForPasswordReset(mphoneNo: String?){
        signup_reset_devicechange.value = 1 // That is indicator for reset passporwd
        if (mphoneNo != null && mphoneNo.length >= 11){
            _phoneNo.value = mphoneNo
            sendOTPResetPassword()
        }else{
            _viewModelEvent.value = VMEvent.ALERTDIALOG(msg_mustEleven);
        }
    }
    fun SendOtp(mphoneNo: String?){
        if (mphoneNo != null && mphoneNo.length >= 11){
            _phoneNo.value = mphoneNo
            sendOTPMethod(0)
        }else{
            _viewModelEvent.value = VMEvent.ALERTDIALOG(msg_mustEleven);
        }
    }
    fun otpOnTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        if (s.toString().length == 6) {
            otp.value = s.toString()
            if (signup_reset_devicechange.value == 0){
                validateOPT()
            }else if (signup_reset_devicechange.value == 1) { //reset password validation
                resetPasswordValidateOTP(2)
            }else if (signup_reset_devicechange.value == 2){ //Change Device
                changeDeviceValidateOTP()
            }
            else if (signup_reset_devicechange.value == 3){ //Change Pin
                resetPasswordValidateOTP(4)  //Four means to navigate to Reset Activity
            } else if (signup_reset_devicechange.value == 4){ //Change Pin
                resetPasswordValidateOTP(5)  //Four means to navigate to Reset Activity
            }
            else {
                validateOPT()
            }

        }
    }

    private fun changeDeviceValidateOTP() {
        if (otp.value != null && otp.value?.length!! >= 6){
            viewModelScope.launch {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Validating OTP, please wait.", 1)
                try {
                    //val getFCM_token = mproxy.retrieveFirebaseMessagingToken()
                    val mreponse = mproxy.validateOTP(PhoneOnly(_phoneNo.value, otp?.value, "changedevice", mobile_mac.value, ""))
                    if (mreponse != null && mreponse.code.equals("00")){
                        val mresult = Gson()?.fromJson(mreponse.jsonMessage, Registration::class.java)
                        if (mresult != null){
                            val mflag = mproxy.addRegistrationToDAOR(mresult, mreponse.jsonMessage2, mresult.api_token)
                            if (mflag) {
                                viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("goto_dashboard", 3)
                            }
                        }
                    }else{
                        _viewModelEvent.value = VMEvent.ALERTDIALOG(mreponse?.msg!!, 1)
                    }
                }catch (e: NoConnectivityException){
                    showerror(e.message)
                }catch (e:Exception){
                    showerror(e.message)
                }
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Validating OTP, please wait.", 0)
            }

        }else {
            _viewModelEvent.value = VMEvent.ALERTDIALOG("OTP must be 6 digit")
        }
    }

    private fun resetPasswordValidateOTP(navigatetoactivity: Int) {
        if (otp.value != null && otp.value?.length!! >= 6){
            viewModelScope.launch {
                try {
                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Validating OTP, please wait.", 1)
                    val mreponse = mproxy.validateOTP(PhoneOnly(_phoneNo.value, otp?.value, "resetpassword", mobile_mac.value))
                    if (mreponse != null && mreponse.code.equals("00")){
                        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Goto_Registration", navigatetoactivity)
                    }else{
                        _viewModelEvent.value = VMEvent.ALERTDIALOG(mreponse?.msg!!, 1)
                    }
                }catch (e: NoConnectivityException){
                    showerror(e.message)
                }catch (e:Exception){
                    showerror(e.message)
                }
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Validating OTP, please wait.", 0)
            }
        }else{
            _viewModelEvent.value = VMEvent.ALERTDIALOG("OTP must be 6 digit")
        }
    }

    fun validateOPT(){
            if (otp.value != null && otp.value?.length!! >= 6){
                viewModelScope.launch {
                                try {
                                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Validating OTP, please wait.", 1)
                                    val mreponse = mproxy.validateOTP(PhoneOnly(_phoneNo.value, otp?.value, "", ""))
                                    if (mreponse != null && mreponse.code.equals("00")){
                                        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("Goto_Registration", 1)
                                    }else{
                                       _viewModelEvent.value = VMEvent.ALERTDIALOG(mreponse?.msg!!, 1)
                                    }
                                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Validating OTP, please wait.", 0)
                                }catch (e: NoConnectivityException){
                                    showerror(e.message)
                                }catch (e:Exception){
                                    showerror(e.message)
                                }
                }
            }else{
                _viewModelEvent.value = VMEvent.ALERTDIALOG("OTP must be 6 digit")
            }
    }
    fun ResendOTP(){
        if (!TextUtils.isEmpty(_phoneNo.value) && _phoneNo.value?.length!! >= 11 ){
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Resending OTP, please wait.", 1)
            sendOTPMethod(0)
        }else {
            _viewModelEvent.value = VMEvent.ALERTDIALOG(msg_mustEleven);
        }
    }
    fun ResendOTPByEmail(){
        if (!TextUtils.isEmpty(email.value) && Patterns.EMAIL_ADDRESS.matcher(email.value!!).matches()){
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Resending OTP via email, please wait.", 1)
           job = viewModelScope.launch {
               try {
                   val vcheckEmailExist:Boolean = checkIfEmailExist(email.value)
                   if (vcheckEmailExist){
                       resetByDefault(4) // when send email button click
                       sendOTPMethod(1)
                   }
                   else {
                       _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Resending OTP via email, please wait.", 0)
                   }
               }catch (e: NoConnectivityException){
                   showerror(e.message)
               }catch (e:Exception){
                   showerror(e.message)
               }
           }
    }
    }
    private suspend fun checkIfEmailExist(value: String?): Boolean {
        var mflag:Boolean = false
          try {
                val mresponse: JsonResponse? = mproxy.checkEmailIfExist(value)
                if (mresponse != null && mresponse.code?.toString().equals("00")){
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("$value email already exists")
                }else {
                    if (mresponse != null && mresponse.code?.toString().equals("02")){
                        mflag = true
                    }else {
                        _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse?.msg!!)
                    }
                }
          }catch (e: NoConnectivityException){
              showerror(e.message)
          }catch (e:Exception){
              showerror(e.message)
          }

        return  mflag
    }
    private fun  sendOTPResetPassword(){
        job = viewModelScope.launch {
                           try {
                               val mresponse =  mproxy.SendOTP(PhoneOnly(_phoneNo.value,"", "resetpassword", mobile_mac.value))
                               if (mresponse != null && mresponse.code.equals("00")){
                                   if (mresponse != null && mresponse.jsonMessage != null && mresponse.jsonMessage.equals("getEmail")){
                                       //display Email inorder to collect emailk
                                   }
                                   mresponse.msg.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()) }
                               }else{
                                   mresponse?.msg.let {  _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()) }
                               }
                           }catch (e: NoConnectivityException){
                               showerror(e.message)
                           }catch (e:Exception){
                               showerror(e.message)
                           }
        }
    }
    private fun sendOTPMethod(determinalPhoneOrEmail:Int? = 0){

      job =   viewModelScope.launch {
            try {
                var mresponse:JsonResponse? = null
                if (determinalPhoneOrEmail == 0) mresponse =  mproxy.SendOTP(PhoneOnly(_phoneNo.value,"", "", ""))
                if (determinalPhoneOrEmail == 1) mresponse =  mproxy.SendOTP(PhoneOnly(_phoneNo.value, "", email.value, ""))
                if (mresponse != null && mresponse.msg.equals("00")){
                    resetByDefault(1)
                    starCounting(2)
                    _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse?.msg!!)
                }else if (mresponse != null && mresponse.code.equals("03")){
                    resetByDefault(3)
                    byemail.value = true; _viewModelEvent.value = VMEvent.PROGRESSDIALOG(mresponse.msg!!, 0)
                }
                else{
                    if (topLevelLabel.value?.contains("Email")!!){
                        resetByDefault(1)
                        starCounting(3)
                    }else{
                        resetByDefault(1)
                        starCounting(2)
                    }
                    _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse?.msg!!)
                }
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Resending OTP, please wait.", 0)
            }catch (e: NoConnectivityException){
                showerror(e.message)
            }catch (e:Exception){
                showerror(e.message)
            }
        }
    }
    private fun showerror(message: String?) {
        viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }

}