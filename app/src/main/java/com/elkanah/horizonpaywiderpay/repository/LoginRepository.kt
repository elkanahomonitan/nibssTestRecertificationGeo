package com.elkanah.horizonpaywiderpay.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.hardware.biometrics.BiometricManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.MutableLiveData
import com.elkanah.horizonpaywiderpay.BuildConfig
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.PhoneOnly
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.UserAccount
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.services.WiderpayLocalDB
import com.elkanah.horizonpaywiderpay.services.WiderpayService
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*

class LoginRepository(private val context: Context) {
    private val api_key = BuildConfig.API_KEY
    private val mproxyRemote = WiderpayService.getInstance(context, false, 0)
    private val mproxyDAOR = WiderpayLocalDB.getInstance(context).widerpayDAO

    suspend fun getRegistrationOnly(): Registration? {
        return mproxyDAOR.getOnlyRegister(1)
    }

    suspend fun validateUserLogin(request: UserAccount): JsonResponse? {

        var mresponse: JsonResponse? = null;
        var vapi_key: String = api_key;
        var vapi_id: String = "";
        var vmac_address: String = ""

        request.mobile_mac = FlatFile.prefs.pull(WPConvars.mobile_mac)
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")
        //val mresult = mproxyRemote.validateUserLogin(encbody!!)
        //val requeryService = WiderpayService.getInstance(context, true, 0 )
        //val mresult = requeryService.validateUserLogin(encbody!!)
        val mresult = mproxyRemote.validateUserLogin(encbody!!)
        if (mresult != null) {
            mresponse = if (mresult.isSuccessful) {
                val mes = ETLPerform.decrypt(mresult.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            } else {
                JsonResponse("-01", mresult.raw().message)
            }
        }
        return mresponse
    }

    suspend fun validateWithFingerPrint(mregistration: Registration): JsonResponse? {
        var mresponse: JsonResponse? = null;
        val mphoneMac = FlatFile.prefs.pull<String>(WPConvars.mobile_mac)
        val request = PhoneOnly(mregistration.cus_ID, "", "", mphoneMac, "", "")
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")
        val mresult = mproxyRemote.validateByBiometric(encbody!!)
        if (mresult != null) {
            mresponse = if (mresult.isSuccessful) {
                val mes = ETLPerform.decrypt(mresult.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            } else {
                JsonResponse("-01", mresult.raw().message)
            }
        }
        return mresponse
    }

    suspend fun addRegistrationToDAOR(
        registration: Registration?,
        api_ID: String?,
        api_Key: String?
    ): Boolean {
        var mflag: Boolean = false
        if (registration != null && api_ID != null && api_key != null) {
            registration.id = 1
            registration.cpin = null;
            //registration.username = null;
            registration.user_password =
                null
            registration.api_token = api_Key
            val mresponse = mproxyDAOR.addRegistration(registration)
            FlatFile.prefs.push(WPConvars.key_api_id, api_ID)
            FlatFile.prefs.push(WPConvars.widerpay_user_profile, Gson().toJson(registration))
            mflag = true
            addBanksIFNotExist()
        }
        return mflag
    }

    private suspend fun addBanksIFNotExist() {
        try {
            val bankonly = mproxyDAOR.getOneBankOnly()
            if (bankonly == null) {
                fetchFromAPI()?.forEach {
                    try {
                        val mm = mproxyDAOR.addAllBanks(it)
                    } catch (e: SQLiteConstraintException) {
                        val mm = e.message
                    }
                }
            } else {
                /*val mm2 =   getListBankUssd()
                val mmm  = 7*/
            }
        } catch (e: Exception) {
            val mm = e.message
        }
    }

    suspend fun getListBankUssd(): List<Banks_entity>? {
        var mresponse: List<Banks_entity>? = null
        try {
            mresponse = mproxyDAOR.getBankUssdCode()
        } catch (e: Exception) {
            val mm = e.message
        }
        return mresponse
    }

    private suspend fun fetchFromAPI(): List<Banks_entity>? {
        var mresponse: List<Banks_entity>? = null
        val request = UserAccount("", "", "user")
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")
        val mresult = mproxyRemote.getAllBanks(encbody!!)
        if (mresult != null) {
            mresponse = if (mresult.isSuccessful) {
                val mes = ETLPerform.decrypt(mresult.body().toString(), api_key!!)
                val typeToken = object : TypeToken<List<Banks_entity>>() {}.type
                Gson()?.fromJson<List<Banks_entity>>(mes, typeToken)
            } else {
                null
            }
        }
        return mresponse
    }


    private fun addwareNotSupported(
        _viewModelEvent: SingleLiveEvent<VMEvent>,
        s: String,
        btnFingerPrint: MutableLiveData<Boolean>
    ) {
        _viewModelEvent.value = VMEvent.TOASTDIALOG(s)
        btnFingerPrint.value = false
    }


    private fun onvalidateOnRemote(
        _viewModelEvent: SingleLiveEvent<VMEvent>,
        btnFingerPrint: MutableLiveData<Boolean>,
        userDetail: MutableLiveData<UserAccount>,
        timeOutFlag: MutableLiveData<Boolean>
    ) {
        MainScope().launch {
            try {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
                val mresg = getRegistrationOnly()
                if (mresg != null) {
                    val mresponse = validateWithFingerPrint(mresg)
                    if (mresponse != null && mresponse.code.equals("00")) {
                        val mresult =
                            Gson()?.fromJson(mresponse.jsonMessage, Registration::class.java)
                        if (mresult != null) {
                            val mflag = addRegistrationToDAOR(
                                mresult,
                                mresponse.jsonMessage2,
                                mresult.api_token
                            )
                            if (mflag) {
                                if (timeOutFlag.value!!) {
                                    _viewModelEvent.value =
                                        VMEvent.NAVIGATETOACTIVITY("CloseActivity", 5)
                                } else {
                                    _viewModelEvent.value =
                                        VMEvent.NAVIGATETOACTIVITY("GotoDashBoard", 1)
                                }
                            }
                        }
                    } else {
                        if (mresponse != null && mresponse.code.equals("02")) {
                            val jsonRegistration =
                                FlatFile.prefs.pull(WPConvars.widerpay_user_profile, "")
                            val reg: Registration = Gson().fromJson<Registration>(
                                jsonRegistration,
                                Registration::class.java
                            )
                            if (reg != null) userDetail.value = UserAccount(reg.cus_ID, "")
                            _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(
                                "Go 00 to display Dialog Box if you want to change device",
                                4
                            )
                        } else if (mresponse != null && !mresponse.code.equals("02")) {
                            _viewModelEvent.value = VMEvent.TOASTDIALOG(mresponse.msg!!)
                        } else _viewModelEvent.value =
                            VMEvent.TOASTDIALOG("an error occurs @ remote server")
                    }
                }
            } catch (e: NoConnectivityException) {
                displayMessageAndTerminalProgressBar(_viewModelEvent, e.message!!, btnFingerPrint)
            } catch (e: Exception) {
                displayMessageAndTerminalProgressBar(_viewModelEvent, e.message!!, btnFingerPrint)
            }
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
        }
    }

    private fun displayMessageAndTerminalProgressBar(
        _viewModelEvent: SingleLiveEvent<VMEvent>,
        message: String,
        btnFingerPrint: MutableLiveData<Boolean>
    ) {
        _viewModelEvent.value = VMEvent.TOASTDIALOG(message)
        btnFingerPrint.value = true
    }


}
