package com.elkanah.horizonpaywiderpay.viewmodels

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.PhoneOnly
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch


class ResetPinViewModel(private val mproxy: DashboardRepository): ViewModel() {
    val otp = MutableLiveData<String?>()
    val resetmodel = MutableLiveData<PhoneOnly?>()
    private var job: Job? = null
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    init {
        resetmodel.value = PhoneOnly("")
    }

    fun submitPinReset() {
        try {
            if (resetmodel.value?.changePassword != resetmodel.value?.confirmPassword) {
                _viewModelEvent.value = VMEvent.TOASTDIALOG("The PINs entered are not the same.")
            }else if (resetmodel.value?.changePassword!!.length < 4 || resetmodel.value?.confirmPassword!!.length < 4){
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Your PIN must be four digits long.")
            }
            else {
                job = viewModelScope.launch {
                    try {
                        viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
                        val mresponse: JsonResponse? = mproxy.resetPin(otp.value, resetmodel.value?.changePassword)
                        if (mresponse != null){
                            if (mresponse.code.equals("00")){
                                //FlatFile.prefs.push(WPConvars.biometric_flag_pay_pin, resetmodel.value?.changePassword.toString())
                                _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(mresponse.msg, 1)
                            }else {
                                mresponse.msg.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()) }
                            }
                        }else {
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("Empty Response")
                        }
                    }catch (e: NoConnectivityException){
                        e.let { showerror(e.message) }
                    }catch (e:Exception){
                        e.let { showerror(e.message) }
                    }
                    viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 0)
                }
            }
        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.TOASTDIALOG(e.message!!)
        }
    }
    fun submitVerifyPin() {
        try {
           if (resetmodel.value?.motp!!.length < 4){
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Your PIN must be four digits long.")
            }
            else {
                job = viewModelScope.launch {
                    try {
                        viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
                        val mresponse: JsonResponse? = mproxy.verifyPin(resetmodel.value?.motp, resetmodel.value?.changePassword)
                        if (mresponse != null){
                            if (mresponse.code.equals("00")){

                                when(FlatFile.prefs.pull(WPConvars.biometric_flag_pay, false)){
                                    true -> {
                                        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(mresponse.msg, 2)
                                        //save verify pin
                                        FlatFile.prefs.push(WPConvars.biometric_flag_pay_pin, "")
                                        FlatFile.prefs.push(WPConvars.biometric_flag_pay, false)
                                    }
                                    else -> {
                                        //save verify pin
                                        FlatFile.prefs.push(WPConvars.biometric_flag_pay_pin, resetmodel.value?.motp.toString())
                                        FlatFile.prefs.push(WPConvars.biometric_flag_pay, true)
                                        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(mresponse.msg, 1)
                                    }
                                }
                            }else {
                                mresponse.msg.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.toString()) }
                            }
                        }else {
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("Empty Response")
                        }
                    }catch (e: NoConnectivityException){
                        e.let { showerror(e.message) }
                    }catch (e:Exception){
                        e.let { showerror(e.message) }
                    }
                    viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 0)
                }
            }
        }catch (e:Exception){
            _viewModelEvent.value = VMEvent.TOASTDIALOG(e.message!!)
        }
    }

    private fun showerror(message: String?) {
        viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }
}


