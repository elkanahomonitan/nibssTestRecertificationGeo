package com.elkanah.horizonpaywiderpay.repository


import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.RemoteException
import android.telephony.MbmsGroupCallSession
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.MutableLiveData
import com.elkanah.horizonpaywiderpay.DeviceHelper
import com.elkanah.horizonpaywiderpay.UpdateInfo
import com.elkanah.horizonpaywiderpay.bean.BackEndRequest
import com.elkanah.horizonpaywiderpay.bean.PaymentCardDetectMode
import com.elkanah.horizonpaywiderpay.callbackinterface.EmvCallbackInterface
import com.elkanah.horizonpaywiderpay.dialog.AppSelectDialog
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.SharedPreferencesManager
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.pay.*
import com.elkanah.horizonpaywiderpay.services.RequeryService
import com.elkanah.horizonpaywiderpay.services.WiderpayLocalDB
import com.elkanah.horizonpaywiderpay.services.WiderpayService
import com.elkanah.horizonpaywiderpay.utils.AidsUtil
import com.elkanah.horizonpaywiderpay.utils.CombBitmap
import com.elkanah.horizonpaywiderpay.utils.GenerateBitmap
import com.elkanah.horizonpaywiderpay.utils.HexUtil
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.MalformedJsonException
import com.horizonpay.smartpossdk.aidl.cardreader.IAidlCardReader
import com.horizonpay.smartpossdk.aidl.emv.*
import com.horizonpay.smartpossdk.aidl.pinpad.IAidlPinpad
import com.horizonpay.smartpossdk.data.PinpadConst
import kotlinx.coroutines.*
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.nio.charset.Charset
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.net.ssl.SSLException
import kotlin.random.Random


class DashboardRepository(private val context: Context) {

    var sharedPreferencesManager: SharedPreferencesManager = SharedPreferencesManager(context)
    private val mproxyRemote = WiderpayService.getInstance(context, false, 0)
    private val mproxyRemoteCardBalance = WiderpayService.getInstance(context, false, 0, true)
    private val mproxyRequery = RequeryService.getInstance(context)
    private val mproxyDAOR = WiderpayLocalDB.getInstance(context).widerpayDAO
    private val pri_api_key = "GpUD0/faGgI5sqKj0EACR7yyDKoyBybE" //BuildConfig.API_KEY

    var mEmvL2: IAidlEmvL2? = null
    var mPinPad: IAidlPinpad? = null
    var mCardReader: IAidlCardReader? = null

    private var isSupport = false

    private var payProcessor: PayProcessor? = null

    private lateinit var emvData: EmvCardData
    private lateinit var _viewModelEvent: SingleLiveEvent<VMEvent>
    private lateinit var _posInterface: EmvCallbackInterface

    //private  val pri_api_id = FlatFile.prefs.pull<String>(WPConvars.key_api_id) //"A5GC4uuVDO6ERvWr9Kjh9A==" //"08111111112"
    private val api_token = "GpUD0/faGgI5sqKj0EACR7yyDKoyBybE"
    //private  val pri_mobile_mac = FlatFile.prefs.pull<String>(WPConvars.mobile_mac)

    private val defaultKey = api_token

    private val pri_api_id: String by lazy {
        try {
            FlatFile.prefs.pull<String>(WPConvars.key_api_id) ?: defaultKey
        } catch (e: Exception) {
            e.printStackTrace() // Log the exception
            defaultKey // Provide a default value
        }
    }

    private val pri_mobile_mac: String by lazy {
        try {
            FlatFile.prefs.pull<String>(WPConvars.mobile_mac) ?: ""
        } catch (e: Exception) {
            e.printStackTrace() // Log the exception
            "" // Provide a default value
        }
    }

    suspend fun submitPOSRequest(request: EmvCardData?): POSTransactionResponse? {
        var mresponse: POSTransactionResponse? = null; request?.studentdata?.surname = pri_api_id;
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, "", "")
        try {
            val mresul = mproxyRemote.submitPOSPurchased(encbody!!)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    mresponse = Gson()?.fromJson(mes, POSTransactionResponse::class.java)
                } else if (!mresul.isSuccessful) {
                    val mm4 =
                        mresul.errorBody()?.source()?.buffer?.readString(Charset.defaultCharset())
                    mresponse = if (ETLPerform.isValidJson(mm4.toString())) {
                        Gson()?.fromJson(mm4, POSTransactionResponse::class.java)
                    } else {
                        POSTransactionResponse(mresul.code().toString(), "Invalid OTP")
                    }
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = POSTransactionResponse("P01", e.message)
        } catch (e: Exception) {
            mresponse = POSTransactionResponse("505", e.message)
        }
        return mresponse
    }

    suspend fun getBanks(): List<Banks_entity>? {
        return mproxyDAOR.getBankUssdCode()
    }

    fun saveSetupProfile(mSetupProfile: SetupProfiled?): Boolean {
        if (mSetupProfile != null) {
            val jsonString = Gson().toJson(mSetupProfile)
            sharedPreferencesManager.saveString(WPConvars.intellifin_profile_setup_key, jsonString)
            return true
        }
        return false
    }

    fun retrievedProfileSetup(): SetupProfiled? {
        val jsonString: String =
            sharedPreferencesManager.getString(WPConvars.intellifin_profile_setup_key, "")
        if (!jsonString.isNullOrBlank()) {
            try {
                return Gson().fromJson(jsonString, SetupProfiled::class.java)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return null
    }

    suspend fun searchAccountDetail(vAccountNo: String, vSortCode: String): CustomerAccountDetail? {
        return mproxyDAOR.getCustomerAccountDetail(vAccountNo + vSortCode)
    }

    suspend fun getRegistrationOnly(): Registration? {
        return mproxyDAOR.getOnlyRegister(1)
    }

    suspend fun requeryPOSTransaction(request: POSParameterRequery): POSTransactionResponse? {
        var mresponse: POSTransactionResponse? = null
        try {
            val requeryService = WiderpayService.getInstance(context, true, 2)
            val mresul = requeryService.RequeryByClientRef(request!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    mresul.body()
                } else {
                    null
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = POSTransactionResponse("P01", e.message)
        } catch (e: Exception) {
            mresponse = POSTransactionResponse("505", e.message)
        }
        return mresponse
    }

    suspend fun createVirtualAccountSub(request: PhoneOnly, api_token: String?): JsonResponse? {
        var mresponse: JsonResponse? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val requeryService = WiderpayService.getInstance(context, true, 0)
            val mresul = requeryService.getVirtualAccountBySubUserAccount(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson().fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

    suspend fun createVirtualAccount(request: PhoneOnly, api_token: String?): JsonResponse? {
        var mresponse: JsonResponse? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val requeryService = WiderpayService.getInstance(context, true, 0)
            val mresul = requeryService.createVirtualAccount(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson().fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

    suspend fun getBalance(cpin: String): JsonResponse? {
        var api_key: String? = null
        var mresponse: JsonResponse? = null;
        val username = pri_api_id;
        val mobile_mac = pri_mobile_mac
        val request = UserAccount(username, "", mobile_mac, cpin)

        val reg = mproxyDAOR.getOnlyRegister(1)
        if (reg != null) {
            api_key = reg.api_token
        } else {
            return JsonResponse("-01", "Please sign out and then sign in again.")
        }
        val jsonbodyString: String = Gson().toJson(request)
        println(jsonbodyString)
        println(username)
        println(api_key)
        println(mobile_mac)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, username, api_key!!, mobile_mac, "")
        println(encbody)
        var mresul = mproxyRemote.getBalance(encbody!!)
        if (!cpin.isNullOrBlank()) {
            mresul = mproxyRemote.getBalanceBySubOrAdmin(encbody!!)
        }

        if (mresul != null) {
            mresponse = if (mresul.isSuccessful) {
                val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            } else {
                JsonResponse("-01", mresul.raw().message)
            }
        }

        return mresponse;
    }

    suspend fun submitReversalForm(cData: AdminChargeBackLogPOS): JsonResponse? {
        var api_key: String? = null
        var mresponse: JsonResponse? = null;
        val username = pri_api_id;
        val mobile_mac = pri_mobile_mac
        //val request = UserAccount(username, "", mobile_mac, cpin)

        val reg = mproxyDAOR.getOnlyRegister(1)
        if (reg != null) {
            api_key = reg.api_token
        } else {
            return JsonResponse("-01", "Please sign out and then sign in again.")
        }
        val jsonbodyString: String = Gson().toJson(cData)
        println(jsonbodyString)
        println(username)
        println(api_key)
        println(mobile_mac)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, username, api_key!!, mobile_mac, "")
        println(encbody)
        var mresul = mproxyRemote.submitReversalRequest(encbody!!)
        /*
        if (!cpin.isNullOrBlank()) {
            mresul = mproxyRemote.submitReversalRequest(encbody!!)
        }
         */

        if (mresul != null) {
            mresponse = if (mresul.isSuccessful) {
                val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            } else {
                JsonResponse("-01", mresul.raw().message)
            }
        }

        return mresponse;
    }

    suspend fun submitWiderpayTransferrequest(
        request: TransferModel?,
        api_token: String?
    ): JsonResponse? {
        var mresponse: JsonResponse? = null; request?.ipAddress = pri_mobile_mac
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(
            jsonbodyString,
            pri_api_id,
            api_token!!,
            pri_mobile_mac,
            request?.rechargePIN
        )
        try {
            val mresul = mproxyRemote.submitWiderpayTransferrequest(encbody!!)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    mresponse = Gson()?.fromJson(mes, JsonResponse::class.java)
                } else if (!mresul.isSuccessful) {
                    val mm4 =
                        mresul.errorBody()?.source()?.buffer?.readString(Charset.defaultCharset())
                    mresponse = if (ETLPerform.isValidJson(mm4.toString())) {
                        Gson()?.fromJson(mm4, JsonResponse::class.java)
                    } else {
                        JsonResponse(mresul.code().toString(), "Invalid OTP")
                    }
                }
            }
        } catch (e: IOException) {
            when (e) {
                is SocketTimeoutException -> {
                    mresponse = JsonResponse("P01", "Transaction timed out after 20 seconds.");
                }

                is SSLException -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(SSL Exception)Transaction timed out after 20 seconds."
                    );
                }

                is ConnectException -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(Connection Exception)Transaction timed out after 20 seconds."
                    );
                }

                is UnknownHostException -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(UnknownHostException Exception)Transaction timed out after 20 seconds."
                    );
                }

                else -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(Other Network Exception)Transaction timed out after 20 seconds."
                    );
                }
            }
        } catch (e: Exception) {
            mresponse = JsonResponse("505", e.message)
        }
        return mresponse
    }

    suspend fun submitInstanceTransferrequest(
        request: TransferModel?,
        api_token: String?
    ): JsonResponse? {
        var mresponse: JsonResponse? = null; request?.ipAddress = pri_mobile_mac
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(
            jsonbodyString,
            pri_api_id,
            api_token!!,
            pri_mobile_mac,
            request?.rechargePIN
        )
        try {
            val mresul = mproxyRemote.submitInstantTransfer(encbody!!)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    mresponse = Gson()?.fromJson(mes, JsonResponse::class.java)
                } else if (!mresul.isSuccessful) {
                    val mm4 =
                        mresul.errorBody()?.source()?.buffer?.readString(Charset.defaultCharset())
                    mresponse = if (ETLPerform.isValidJson(mm4.toString())) {
                        Gson()?.fromJson(mm4, JsonResponse::class.java)
                    } else {
                        JsonResponse(mresul.code().toString(), "Invalid OTP")
                    }
                }
            }
        } catch (e: IOException) {
            when (e) {
                is SocketTimeoutException -> {
                    mresponse = JsonResponse("P01", "Transaction timed out after 20 seconds.");
                }

                is SSLException -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(SSL Exception)Transaction timed out after 20 seconds."
                    );
                }

                is ConnectException -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(Connection Exception)Transaction timed out after 20 seconds."
                    );
                }

                is UnknownHostException -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(UnknownHostException Exception)Transaction timed out after 20 seconds."
                    );
                }

                else -> {
                    mresponse = JsonResponse(
                        "P01",
                        "(Other Network Exception)Transaction timed out after 20 seconds."
                    );
                }
            }
        } catch (e: Exception) {
            mresponse = JsonResponse("505", e.message)
        }
        return mresponse
    }

    suspend fun addCustomerAccountDetails(customerAccountDetail: CustomerAccountDetail) {
        try {
            val mresponse = mproxyDAOR.addCustomerAccountDetail(customerAccountDetail)
            val check = mresponse
        } catch (e: Exception) {

        }
    }

    suspend fun getSavedBeneficiary(sortC: String): List<CustomerAccountDetail>? {
        return mproxyDAOR.getCustomerAccountDetailAll(sortC)
    }

    suspend fun requeryNIPTransferRefIDOnly(
        request: ParameterID,
        api_token: String?
    ): JsonResponse? {
        var mresponse: JsonResponse? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.requeryNIPTransferRefIDOnly(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson()?.fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            val mm = e.message
        }
        return mresponse
    }

    suspend fun updateHistoryByTransactionRef(
        vlocal_reference: String?,
        vresponseCode: String?,
        vresponseMessage: String?
    ) {
        try {
            val mresponse = mproxyDAOR.updateHistoryCodeAndResponse(
                vlocal_reference,
                vresponseCode,
                vresponseMessage
            )
            val check = mresponse
        } catch (e: Exception) {
            val mm = e.message
        }
    }

    fun getWalletBalance(): String? {
        return "₦${FlatFile.prefs.pull(WPConvars.balance_flag, 0.00)}"
    }

    suspend fun getAccountCustomerDetails(request: NameEnquiry, api_token: String?): JsonResponse? {
        var mresponse: JsonResponse? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.getAccountCustomerDetails(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson()?.fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            val mm = e.message
        }
        return mresponse
    }

    suspend fun getAppVersion(request: PhoneOnly, api_token: String?): UpdateInfo? {
        var mresponse: UpdateInfo? = null
        val jsonbodyString: String = Gson().toJson(request)
        //val encbody: String? = ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val requeryService = WiderpayService.getInstance(context, true, 1)
            val mresul = requeryService.getAppVersionNew()
            mresponse = if (mresul.isSuccessful) {
                val mes = mresul.body().toString()
                Gson()?.fromJson(mes, UpdateInfo::class.java)
            } else {
                null
            }

        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

    suspend fun getNoticeBoard(request: PhoneOnly, api_token: String?): MessageBoard? {
        var mresponse: MessageBoard? = null
        val jsonbodyString: String = Gson().toJson(request)
        //val encbody: String? = ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val requeryService = WiderpayService.getInstance(context, true, 1)
            val mresul = requeryService.getNoticeBoard()
            mresponse = if (mresul.isSuccessful) {
                val mes = mresul.body().toString()
                Gson()?.fromJson(mes, MessageBoard::class.java)
            } else {
                null
            }

        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

    suspend fun initializePosDevice(): PosDeviceInitializationResult {
        var retries = 0

        while (retries < 3) { // Limit to 3 retries yes
            try {
                mCardReader = DeviceHelper.getCardReader()
                mEmvL2 = DeviceHelper.getEmvHandler()
                mPinPad = DeviceHelper.getPinpad()
                isSupport = mEmvL2?.isSupport ?: false // Default to false if mEmvL2 is null

                val devInfo = DeviceHelper.getSysHandle().deviceInfo

                if (devInfo != null && isSupport) {
                    // Both conditions are met, return the result

                    return PosDeviceInitializationResult(isSupport, devInfo)
                }

                // Sleep for a while before trying again
                delay(1000) // Adjust the delay duration as needed
                retries++
            } catch (e: Exception) {
                // Handle any exceptions that occur during initialization here
                // For example, you can log the exception or perform error handling
                e.printStackTrace()

                // Sleep for a while before trying again
                delay(1000) // Adjust the delay duration as needed
                retries++
            }
        }

        // If we reach here, return a default result or indicate an error
        return PosDeviceInitializationResult(false, Bundle())
    }

    fun startPOSTransaction(
        viewModelEvent: SingleLiveEvent<VMEvent>,
        _emvData: EmvCardData,
        posInterface: EmvCallbackInterface
    ) {
        payProcessor = PayProcessor(mCardReader, mEmvL2, mPinPad);
        emvData = _emvData
        _viewModelEvent = viewModelEvent
        _posInterface = posInterface
        emvData.realamount?.let { payProcessor!!.pay(it.toLong(), processorListener) }

    }

    private val processorListener: PayProcessor.PayProcessorListener =
        object : PayProcessor.PayProcessorListener {
            override fun onRetry(retryFlag: Int) {
                if (retryFlag == 0) {
                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please Insert/Tap Card ", 1)
                    //_viewModelEvent.value = VMEvent.TOASTDIALOG("Please Insert/Tap Card ")
                } else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Card Inserted 1")
                }
            }

            override fun onCardDetected(cardReadMode: CardReadMode, creditCard: CreditCard) {
                when (cardReadMode) {
                    CardReadMode.SWIPE -> {
                        val builder = StringBuilder()
                        builder.append(
                            """
                        -----------
                        Card: ${creditCard.getCardNumber()}
                        """.trimIndent()
                        )
                        builder.append(
                            """
                        
                        Expiry Date: ${creditCard.getExpireDate()}
                        """.trimIndent()
                        )
                        builder.append(
                            """
                        
                        CardholderName: ${creditCard.getHolderName()}
                        """.trimIndent()
                        )
                        builder.append(
                            """
                        
                        CardSequenceNumber: ${creditCard.getCardSequenceNumber()}
                        """.trimIndent()
                        )
                        builder.append(
                            """
                        
                        Track1: ${creditCard.getMagData().getTrack1()}
                        """.trimIndent()
                        )
                        builder.append(
                            """
                        
                        Track2: ${creditCard.getMagData().getTrack2()}
                        """.trimIndent()
                        )
                        builder.append("-------------------\n")
                        //showResult(textView, "" + builder.toString())
                        payProcessor!!.magCardInputPIN(creditCard.getCardNumber())
                    }

                    CardReadMode.CONTACT, CardReadMode.CONTACTLESS -> {
                        //payProcessor!!.magCardInputPIN(creditCard.getCardNumber())
                    }

                    else -> {
                        val getvalue = ""
                    }
                }
            }

            override fun confirmApplicationSelection(candidateList: List<CandidateAID>): CandidateAID? {
                var selectedIndex = 0
                try {
                    selectedIndex = AppSelectDialog(context, candidateList).call()
                } catch (e: java.lang.Exception) {
                    e.printStackTrace()
                }

                return candidateList[selectedIndex]
            }

            override fun onPerformOnlineProcessing(creditCard: CreditCard): OnlineRespEntitiy? {
                Log.d("PURCHASE_POS", "onPerformOnlineProcessing ${ETLPerform.getCurrentTime()}")
                val request = BackEndRequest.TransRequest.BankTransInfoRequest()
                request.CardDetectMode = PaymentCardDetectMode.ICC
                request.CardNo = creditCard.getCardNumber()
                request.CardExpDate = creditCard.getExpireDate()
                request.CardSN = creditCard.getCardSequenceNumber()
                request.CardHolderName = creditCard.getHolderName()
                request.CardFallback = false
                emvData.cardExpiryDate = creditCard.expireDate
                emvData.cardHolderName = creditCard.holderName


                request.MsgCurrencyCode = "566"
                if (creditCard.getMagData() != null) {
//                request.msgTk1 = creditCard.getMagData().getTrack1();
                    request.msgTk2 = creditCard.getMagData().getTrack2()
                }
                if (creditCard.getEmvData() != null) {
                    emvData.track1 = creditCard.getEmvData().getTrack1()
                    emvData.track2 = creditCard.getEmvData().getTrack2()
                    emvData.iccData = creditCard.getEmvData().getIccData()

                }
                val entitiy = OnlineRespEntitiy()
                entitiy.setRespCode("00")
                entitiy.setIccData("")
                onCompleted(TransactionResultCode.APPROVED_BY_ONLINE, creditCard)
                /*if (response != null) {
                entitiy.setRespCode(response.getMsgRespCode())
                entitiy.setIccData(response.getIccData())
            }
            if ("00" == entitiy.getRespCode()) {
                onCompleted(APPROVED_BY_ONLINE, creditCard)
            } else {
                onCompleted(DECLINED_BY_ONLINE, creditCard)
            }*/
                return entitiy
            }

            override fun onCompleted(result: TransactionResultCode?, creditCard: CreditCard?) {
                Log.d("PURCHASE_POS", "onCompleted V2 ${ETLPerform.getCurrentTime()}")
                GlobalScope.launch(Dispatchers.Main) {
                    if (result == TransactionResultCode.ERROR_TRANSCATION_TIMEOUT || result == TransactionResultCode.ERROR_TRANSCATION_CANCEL) {
                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(
                            0,
                            "Transaction timeout or canceled"
                        )
                        _posInterface.emvReceivedFail(-1, "Transaction timeout or canceled")
                        stopEmvProcess()
                        return@launch
                    } else if (creditCard?.pin.isNullOrEmpty() && creditCard?.offLinePIN.isNullOrBlank()) {
                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(
                            0,
                            "Transaction Canceled: PIN Not Entered."
                        )
                        _posInterface.emvReceivedFail(-1, "Transaction Canceled: PIN Not Entered.")
                        stopEmvProcess()
                        return@launch
                    } else if (result == TransactionResultCode.DECLINED_BY_OFFLINE || result == TransactionResultCode.APPROVED_BY_ONLINE || result == TransactionResultCode.APPROVED_BY_OFFLINE) {
                        if (creditCard != null) {
                            if (creditCard.magData != null) {
                                emvData.track2 = creditCard.getMagData().getTrack2()
                            }
                        }
                        if (creditCard != null) {
                            if (creditCard.emvData != null) {
                                emvData.track2 = creditCard.emvData.track2
                                emvData.iccData = creditCard.emvData.iccData
                            }
                            emvData.pan = creditCard.cardNumber
                            emvData.cardSequenceNo =
                                creditCard.cardSequenceNumber.toString().padStart(3, '0')

                            if (creditCard.holderName != null) emvData.cardHolderName =
                                convertHexToString(creditCard.holderName)
                            emvData.cardExpiryDate = creditCard.expireDate
                            emvData.pindata = creditCard?.pin
                            emvData.ac = creditCard?.ac
                            emvData.tvr = creditCard?.tvr
                            emvData.aid = creditCard.aid
                            if (creditCard.cardName != null) emvData.cardName =
                                convertHexToString(creditCard.cardName)
                            emvData.tsi = creditCard?.tsi

                            //emvData.pindata = payProcessor?.dukptDecryptPin(creditCard?.pin)
                        }

                        _viewModelEvent.value = VMEvent.PROGRESSDIALOG(">>>Completed: ", 0)
                        _posInterface.emvReceivedSucccessful(emvData)

                        stopEmvProcess()
                        Log.d(
                            "PURCHASE_POS",
                            "onCompleted MOVING TO ONLINE ${ETLPerform.getCurrentTime()}"
                        )
                    } else if (result == TransactionResultCode.ERROR_UNKNOWN) {
                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(
                            0,
                            "Error Unknown or canceled"
                        )
                        _posInterface.emvReceivedFail(-1, "Error Unknown or canceled")
                        stopEmvProcess()
                    } else {
                        _viewModelEvent.value = VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG(
                            0,
                            "Error Unknown or canceled"
                        )
                        _posInterface.emvReceivedFail(-1, "Transaction timeout or canceled")
                        stopEmvProcess()
                    }

                }
            }

            private fun stopEmvProcess() {

                try {
                    mEmvL2!!.stopEmvProcess()
                } catch (e: RemoteException) {
                    e.printStackTrace()
                } catch (e: NullPointerException) {
                    e.printStackTrace()
                }
            }
        }

    fun containsNumber(text: String): Boolean {
        val regex = ".*\\d.*".toRegex()
        return regex.matches(text)
    }

    fun isNumericOrDouble(text: String): Boolean {
        // Use a regular expression to check if the string contains only numbers or a valid double
        val regex = """^-?\d+(\.\d+)?$""".toRegex()
        return regex.matches(text)
    }

    fun isNumericOrDoubleGreaterThanZero(text: String): Boolean {
        // Use a regular expression to check if the string contains only numbers or a valid double
        val regex = """^-?\d+(\.\d+)?$""".toRegex()

        if (regex.matches(text)) {
            // Check if the parsed value is greater than zero
            val parsedValue = text.toDoubleOrNull()
            return parsedValue != null && parsedValue > 0.0
        }

        return false
    }

    fun showToast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun getAppVersionCode(context: Context): Long {
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.longVersionCode // Use longVersionCode for newer versions
            } else {
                packageInfo.versionCode.toLong() // Fallback to versionCode for older versions
            }
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
        return 0L // Default value if the version code cannot be retrieved
    }

    fun getImageFromAssetsFile(context: Context, fileName: String?): Bitmap? {
        var image: Bitmap? = null
        val am = context.resources.assets
        try {
            val `is` = am.open(fileName!!)
            image = BitmapFactory.decodeStream(`is`)
            `is`.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        //AppLog.d(com.horizonpay.sample.activity.PrintActivity.TAG, "bitMap  =$image")
        return image
    }

    fun generateEODBitmap(
        mit: List<POSTransactionResponse>,
        flag: Boolean,
        pageIndex: Int,
        pageSize: Int
    ): Bitmap? {
        val it = mit.filter { it.responseCode != "P01" && it.responseCode != "505" }//.take(2)

        val specificTransaction = it.getOrNull(0)
        var formattedTotalAmountSuccess = ""
        var formattedTotalAmountFailure = ""
        var totalAmountDifference = 0.00
        var formattedTotalAmountDifference = ""

        val transDate = specificTransaction?.transDate ?: ""
        val transTime = specificTransaction?.transTime ?: ""
        val terminalId = specificTransaction?.terminalId ?: ""
        val merchantID = specificTransaction?.merchantid ?: ""
        //var merchantName = specificTransaction?.customerName ?: ""
        var mamount = "0"
        var totalAmountSuccess = 0.00
        var totalAmountFailure = 0.00
        var approvedCount = 0
        var declinedCount = 0

        val jsonString =
            sharedPreferencesManager.getString(WPConvars.intellifin_profile_setup_key, "")
        val setupProfile = Gson().fromJson(jsonString, SetupProfiled::class.java)
        val merchantName = setupProfile?.merchantLocation.takeIf { it?.isNotBlank() == true }
            ?: specificTransaction?.customerName.orEmpty()

        if (!specificTransaction?.terminalId.isNullOrBlank()) {
            var sCode = getSortCodeThreeDigits(specificTransaction?.terminalId!!)
            if (!setupProfile?.merchantLogoCode.isNullOrBlank()) {
                sCode = setupProfile?.merchantLogoCode
            }
            sCode += ".bmp"

            if (isAssetFileExists(context, sCode!!)) {
                //bitmap = getImageFromAssetsFile(context, sCode)!!
            }
        }


        //Print Logo
        val combBitmap = CombBitmap()
        var bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!





        if (pageIndex == 0) {
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(bitmap)
            //Title
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    merchantName,
                    26,
                    GenerateBitmap.AlignEnum.LEFT,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "$transDate $transTime",
                    terminalId ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )

            /*
            if(flag){
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("END OF DAY", 28, GenerateBitmap.AlignEnum.CENTER, true, false));
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("YESTERDAY", 28, GenerateBitmap.AlignEnum.CENTER, true, false));
            }else{
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("TOTAL REPORT", 28, GenerateBitmap.AlignEnum.CENTER, true, false));
            }*/
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "TRANSACTION REPORT",
                    28,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )

        }


        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        /*
        for (transaction in it) {
            mamount = transaction.amount?.let { "₦$it" } ?: ""
            /*
            totalAmountSuccess = it.filter { it.responseCode == "00" }
                .mapNotNull { it.realAmount ?: 0.00 }
                .sum()

            totalAmountFailure = it.filter { it.responseCode != "00" }
                .mapNotNull { it.realAmount ?: 0.00 }
                .sum()
              */
            totalAmountSuccess = it.filter { it.responseCode == "00" }
                .sumOf { it.realAmount ?: 0.00 }

            totalAmountFailure = it.filter { it.responseCode != "00" }
                .sumOf { it.realAmount ?: 0.00 }

            //formattedTotalAmountSuccess = "₦ " + String.format("%.2f", totalAmountSuccess)
            //formattedTotalAmountFailure = "₦ " + String.format("%.2f", totalAmountFailure)
            formattedTotalAmountSuccess = "₦ " + currencyFormatter( totalAmountSuccess )
            formattedTotalAmountFailure = "₦ " + currencyFormatter( totalAmountFailure )

            totalAmountDifference = ( totalAmountSuccess + totalAmountFailure )
            //formattedTotalAmountDifference = "₦ " + String.format("%.2f", totalAmountDifference.toDouble())
            formattedTotalAmountDifference = "₦ " + currencyFormatter( totalAmountDifference )

            if(!transaction.responseCode.isNullOrBlank() && transaction.responseCode == "00"){
                approvedCount++
            }else{declinedCount++}



        }
        */
        totalAmountSuccess = specificTransaction?.totalApprovedAmount ?: 0.0

        totalAmountFailure = specificTransaction?.totalDeclinedAmount ?: 0.0

        if (specificTransaction?.totalDeclinedCount != null) {
            declinedCount = specificTransaction.totalDeclinedCount!!
        }
        formattedTotalAmountFailure = "₦ " + currencyFormatter(totalAmountFailure)

        if (specificTransaction?.totalApprovedCount != null) {
            approvedCount = specificTransaction?.totalApprovedCount!!
        }
        formattedTotalAmountSuccess = "₦ " + currencyFormatter(totalAmountSuccess)


        totalAmountDifference = (totalAmountSuccess + totalAmountFailure)
        formattedTotalAmountDifference = "₦ " + currencyFormatter(totalAmountDifference)



        if (flag) {
            if (pageIndex == 0) {
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Approved Count",
                        approvedCount.toString(),
                        26,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Approved Total",
                        formattedTotalAmountSuccess,
                        26,
                        true,
                        false
                    )
                )
            }


            combBitmap.addBitmap(GenerateBitmap.generateGap(10))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "APPROVED PURCHASE",
                    "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(10))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "TIME",
                    "RRN",
                    "AMOUNT",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )

        }
        for (transaction in it) {

            if (flag && !transaction.responseCode.isNullOrBlank() && transaction.responseCode == "00") {
                mamount = transaction.realAmount?.let { "₦" + currencyFormatter(it) } ?: ""
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        transaction.transTime,
                        transaction.rrn ?: "",
                        mamount,
                        21,
                        true,
                        false
                    )
                )
                /*
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("STATUS", transaction.responseDescription?: "", 26, true, false))
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("PAN", transaction.pan ?: "", 26, true, false))
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("EXPIRY", transaction.expireDate ?: "", 26, true, false))
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("RRN", transaction.rrn ?: "", 26, true, false))
                combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AMOUNT:", mamount ?: "", 30, true, false))
*/
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "--------------------------------------",
                        20,
                        GenerateBitmap.AlignEnum.CENTER,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(GenerateBitmap.generateGap(10))
            }

        }

        if (flag) {

            combBitmap.addBitmap(GenerateBitmap.generateGap(10))

            if (pageIndex == 0) {
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Declined Count",
                        declinedCount.toString(),
                        26,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Declined Total",
                        formattedTotalAmountFailure,
                        26,
                        true,
                        false
                    )
                )
            }

            combBitmap.addBitmap(GenerateBitmap.generateGap(10))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "DECLINED PURCHASE",
                    "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(10))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "TIME",
                    "RRN",
                    "AMOUNT",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )

            for (transaction in it) {

                if (flag && !transaction.responseCode.isNullOrBlank() && transaction.responseCode != "00") {
                    mamount = transaction.realAmount?.let { "₦" + currencyFormatter(it) } ?: ""
                    combBitmap.addBitmap(
                        GenerateBitmap.str2Bitmap(
                            transaction.transTime,
                            transaction.rrn ?: "",
                            mamount,
                            21,
                            true,
                            false
                        )
                    )
                    combBitmap.addBitmap(
                        GenerateBitmap.str2Bitmap(
                            "--------------------------------------",
                            20,
                            GenerateBitmap.AlignEnum.CENTER,
                            true,
                            false
                        )
                    )
                    combBitmap.addBitmap(GenerateBitmap.generateGap(10))
                }


            }
        }
        if (!flag) {
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "APPROVED",
                    formattedTotalAmountSuccess,
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "DECLINED",
                    formattedTotalAmountFailure,
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "===============",
                    20,
                    GenerateBitmap.AlignEnum.RIGHT,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "",
                    formattedTotalAmountDifference,
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "===============",
                    20,
                    GenerateBitmap.AlignEnum.RIGHT,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        }

        if (pageIndex == pageSize || !flag) {
            combBitmap.addBitmap(GenerateBitmap.generateLine(1)) // print one line
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Please Retain Receipt",
                    23,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Thank You",
                    26,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "*** Widerpay v1.0*** ",
                    23,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
        }


        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("Copyright 2023, Widerpay", 23, GenerateBitmap.AlignEnum.CENTER, true, false));
        combBitmap.addBitmap(GenerateBitmap.generateLine(1)) // print one line
        combBitmap.addBitmap(GenerateBitmap.generateGap(60)) // print row gap


        return combBitmap.getCombBitmap()
    }

    fun generateTestBitmap(it: POSTransactionResponse, title: String): Bitmap? {

        if (it.narration in listOf(
                "NIP Transaction",
                "Widerpay Transfer Account",
                "VAS Transaction"
            )
        ) {
            //NIP
            val jsonString =
                sharedPreferencesManager.getString(WPConvars.intellifin_profile_setup_key, "")
            val setupProfile = Gson().fromJson(jsonString, SetupProfiled::class.java)
            //val merchantName = setupProfile?.merchantLocation.takeIf { it?.isNotBlank() == true } ?: it?.customerName.orEmpty()
            val merchantName = when {
                !setupProfile?.merchantLocation.isNullOrBlank() -> setupProfile?.merchantLocation
                    ?: ""

                !it?.customerName.isNullOrBlank() -> it?.customerName ?: ""
                else -> it?.merchantName ?: ""
            }
            ///Print Logo
            val combBitmap = CombBitmap()
            val mamount = it.amount?.let { "NGN $it" } ?: ""
            val transTime =
                it.transTime?.takeIf { it.length > 8 }?.substring(0, it.transTime!!.length - 8)
                    ?: ""
            val dateTime = if (it.transDate != null) {
                it.transDate + " " + transTime
            } else {
                ""
            }

            //add token to receipt
            val isTokenPresent =
                it?.batchno.toString() == GateWayValuesDefault.VasGatewayID.toString() ||
                        (it?.authcode?.length ?: 0) > 10

            //add token to receipt


            if (!it?.terminalId.isNullOrBlank()) {
                var sCode = getSortCodeThreeDigits(it?.terminalId ?: "")

                if (!setupProfile?.merchantLogoCode.isNullOrBlank()) {
                    sCode = setupProfile?.merchantLogoCode
                }

                sCode += ".bmp"

                if (isAssetFileExists(context, sCode!!)) {
                    //bitmap = getImageFromAssetsFile(context, sCode)!!
                }
            }


            var bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!


            var title_text = ""
            if (!title.isNullOrBlank()) {
                title_text = "**** $title ****"
            }

            //val bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!

            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(bitmap)
            //Title
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    merchantName,
                    22,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    it.transDate ?: "",
                    it.transTime ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "REF",
                    it.transRef ?: "",
                    26,
                    true,
                    false
                )
            )
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("MERCHANT ID",it.merchantid ?: "",26, true, false))
            combBitmap.addBitmap(GenerateBitmap.generateGap(5))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(5))
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("PURCHASE", 28, GenerateBitmap.AlignEnum.CENTER, true, false));
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    when (it.responseCode ?: "") {
                        "P01" -> "PENDING"
                        "00" -> "APPROVED"
                        else -> "FAILED"
                    },
                    26,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(5)) // print row gap
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(5))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    title_text,
                    26,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );

            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(10))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Type",
                    it.narration ?: "",
                    22,
                    true,
                    false
                )
            )

            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Account",
                    it.customerPhoneNo ?: "",
                    22,
                    true,
                    false
                )
            )
            if (isTokenPresent) {
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Meter No",
                        it.customerPhoneNo ?: "",
                        22,
                        true,
                        false
                    )
                )

                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Token",
                        22,
                        GenerateBitmap.AlignEnum.LEFT,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        it.authcode ?: "",
                        24,
                        GenerateBitmap.AlignEnum.RIGHT,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Units",
                        it.stan ?: "",
                        22,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "Tariff",
                        it.aid ?: "",
                        22,
                        true,
                        false
                    )
                )
            }

            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "NAME",
                    22,
                    GenerateBitmap.AlignEnum.LEFT,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    it.customerName ?: "",
                    24,
                    GenerateBitmap.AlignEnum.RIGHT,
                    true,
                    false
                )
            )
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("BATCH NO.", it.batchno ?: "", 26, true, false))
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("SEQ No.", it.sequenceno ?: "", 26, true, false))

            combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AMOUNT:", mamount, 30, true, false))

            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AID:",it.aid ?: "",26,true,false))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    it.responseDescription ?: "",
                    26,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "RESPONSE CODE",
                    it.responseCode ?: "",
                    26,
                    true,
                    false
                )
            )
            /*        combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AC", it.ac ?: "", 26, true, false))
             combBitmap.addBitmap(GenerateBitmap.str2Bitmap("TVR", it.tvr ?: "", 26, true, false))
             combBitmap.addBitmap(GenerateBitmap.str2Bitmap("TSI", it.tsi ?: "", 26, true, false))
             combBitmap.addBitmap(
                 GenerateBitmap.str2Bitmap(
                     "**************************************",
                     20,
                     GenerateBitmap.AlignEnum.CENTER,
                     true,
                     false
                 )
             )*/
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(GenerateBitmap.generateLine(1)) // print one line
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Please Retain Receipt",
                    23,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Thank You",
                    26,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "*** Widerpay v1.0*** ",
                    23,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("Copyright 2023, Widerpay.", 23, GenerateBitmap.AlignEnum.CENTER, true, false));
            combBitmap.addBitmap(GenerateBitmap.generateGap(60)) // print row gap
            return combBitmap.getCombBitmap()

            //NIP
        } else {
            //POS
            val jsonString =
                sharedPreferencesManager.getString(WPConvars.intellifin_profile_setup_key, "")
            val setupProfile = Gson().fromJson(jsonString, SetupProfiled::class.java)
            //val merchantName = setupProfile?.merchantLocation.takeIf { it?.isNotBlank() == true } ?: it?.customerName.orEmpty()
            val merchantName = when {
                !setupProfile?.merchantLocation.isNullOrBlank() -> setupProfile?.merchantLocation
                    ?: ""

                !it?.customerName.isNullOrBlank() -> it?.customerName ?: ""
                else -> it?.merchantName ?: ""
            }
            ///Print Logo
            val combBitmap = CombBitmap()
            val mamount = it.amount?.let { "NGN $it" } ?: ""
            val transTime =
                it.transTime?.takeIf { it.length > 8 }?.substring(0, it.transTime!!.length - 8)
                    ?: ""
            val dateTime = if (it.transDate != null) {
                it.transDate + " " + transTime
            } else {
                ""
            }

            if (!it?.terminalId.isNullOrBlank()) {
                var sCode = getSortCodeThreeDigits(it?.terminalId ?: "")

                if (!setupProfile?.merchantLogoCode.isNullOrBlank()) {
                    sCode = setupProfile?.merchantLogoCode
                }

                sCode += ".bmp"

                if (isAssetFileExists(context, sCode!!)) {
                    //bitmap = getImageFromAssetsFile(context, sCode)!!
                }
            }


            var bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!


            var title_text = ""
            if (!title.isNullOrBlank()) {
                title_text = "**** $title ****"
            }

            //val bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!

            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(bitmap)
            //Title
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    merchantName,
                    22,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    it.transDate ?: "",
                    it.transTime ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "TERMINAL ID",
                    it.terminalId ?: "",
                    26,
                    true,
                    false
                )
            )
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("MERCHANT ID",it.merchantid ?: "",26, true, false))
            combBitmap.addBitmap(GenerateBitmap.generateGap(5))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(5))
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("PURCHASE", 28, GenerateBitmap.AlignEnum.CENTER, true, false));
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    it.transactionType ?: "",
                    when (it.responseCode ?: "") {
                        "P01" -> "PENDING"
                        "00" -> "APPROVED"
                        else -> "FAILED"
                    },
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(5)) // print row gap
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(5))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    title_text,
                    26,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );

            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.generateGap(10))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "PAN",
                    it.pan ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "EXPIRY",
                    it.expireDate ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "NAME",
                    it.cardHolderName ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.str2Bitmap("MODE", "CONTACT CHIP", 26, true, false))
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("BATCH NO.", it.batchno ?: "", 26, true, false))
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("SEQ No.", it.sequenceno ?: "", 26, true, false))
            combBitmap.addBitmap(GenerateBitmap.str2Bitmap("STAN:", it.stan ?: "", 26, true, false))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "RRN",
                    it.rrn ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "AUTHID",
                    it.authcode ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "ACCOUNT TYPE",
                    it.accountType ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AMOUNT:", mamount, 30, true, false))

            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "--------------------------------------",
                    20,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            )
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AID:",it.aid ?: "",26,true,false))
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "CARD",
                    it.cardType ?: "",
                    26,
                    true,
                    false
                )
            )
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "RESPONSE CODE",
                    it.responseCode ?: "",
                    26,
                    true,
                    false
                )
            )
            /*        combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AC", it.ac ?: "", 26, true, false))
             combBitmap.addBitmap(GenerateBitmap.str2Bitmap("TVR", it.tvr ?: "", 26, true, false))
             combBitmap.addBitmap(GenerateBitmap.str2Bitmap("TSI", it.tsi ?: "", 26, true, false))
             combBitmap.addBitmap(
                 GenerateBitmap.str2Bitmap(
                     "**************************************",
                     20,
                     GenerateBitmap.AlignEnum.CENTER,
                     true,
                     false
                 )
             )*/
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(GenerateBitmap.generateLine(1)) // print one line
            combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Please Retain Receipt",
                    23,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "Thank You",
                    26,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            combBitmap.addBitmap(
                GenerateBitmap.str2Bitmap(
                    "*** Widerpay v1.0*** ",
                    23,
                    GenerateBitmap.AlignEnum.CENTER,
                    true,
                    false
                )
            );
            //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("Copyright 2023, Widerpay.", 23, GenerateBitmap.AlignEnum.CENTER, true, false));
            combBitmap.addBitmap(GenerateBitmap.generateGap(60)) // print row gap
            return combBitmap.getCombBitmap()

            //POS
        }
    }

    fun generateOrderBitmap(it: Sales, item: List<CartItem>): Bitmap? {
        val combBitmap = CombBitmap()


        var bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!

        combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
        combBitmap.addBitmap(bitmap)


        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Order Receipt",
                35,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                it.paymentResponse ?: "",
                28,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Order ID:",
                it.saleID ?: "",
                24,
                true,
                false
            )
        )
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Date:",
                formatOrderDate(it.saleDate.toString()) ,
                22,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(15))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "ITEM",
                "QTY",
                "Amount",
                21,
                true,
                false
            )
        )
        for (transaction in item) {

            if (!transaction.productID.isNullOrBlank()) {
                val mamount = transaction.totalAmount?.let { "₦${currencyFormatter(it)}" }.orEmpty()

                val formattedName = breakByWord(transaction.productName, 20)

                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        formattedName,
                        "x"+transaction.quantity.toString(),
                        mamount,
                        21,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(
                    GenerateBitmap.str2Bitmap(
                        "--------------------------------------",
                        20,
                        GenerateBitmap.AlignEnum.CENTER,
                        true,
                        false
                    )
                )
                combBitmap.addBitmap(GenerateBitmap.generateGap(5))
            }

        }
        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Subtotal:",
                it.totalAmount?.let { "₦" + currencyFormatter(it) },
                26,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Discount:",
                it.discount?.let { "₦" + currencyFormatter(it) },
                26,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Total:",
                it.amountPaid?.let { "₦" + currencyFormatter(it) },
                26,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Payment Method:",
                it.paymentMethod ?: "",
                26,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(5))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "--------------------------------------",
                20,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )


        combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
        combBitmap.addBitmap(GenerateBitmap.generateLine(1)) // print one line
        combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Please Retain Receipt",
                23,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Thank You",
                26,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "*** Widerpay v1.0*** ",
                23,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );
        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("Copyright 2023, Widerpay.", 23, GenerateBitmap.AlignEnum.CENTER, true, false));
        combBitmap.addBitmap(GenerateBitmap.generateGap(60)) // print row gap
        return combBitmap.getCombBitmap()
    }

    fun generateTestBitmapTransfer(it: POSTransactionResponse, title: String): Bitmap? {
        val jsonString =
            sharedPreferencesManager.getString(WPConvars.intellifin_profile_setup_key, "")
        val setupProfile = Gson().fromJson(jsonString, SetupProfiled::class.java)
        //val merchantName = setupProfile?.merchantLocation.takeIf { it?.isNotBlank() == true } ?: it?.customerName.orEmpty()
        val merchantName = when {
            !setupProfile?.merchantLocation.isNullOrBlank() -> setupProfile?.merchantLocation ?: ""
            !it?.customerName.isNullOrBlank() -> it?.customerName ?: ""
            else -> it?.merchantName ?: ""
        }
        ///Print Logo
        val combBitmap = CombBitmap()
        val mamount = it.amount?.let { "NGN $it" } ?: ""
        val transTime =
            it.transTime?.takeIf { it.length > 8 }?.substring(0, it.transTime!!.length - 8) ?: ""
        val dateTime = if (it.transDate != null) {
            it.transDate + " " + transTime
        } else {
            ""
        }

        if (!it?.terminalId.isNullOrBlank()) {
            var sCode = getSortCodeThreeDigits(it?.terminalId ?: "")

            if (!setupProfile?.merchantLogoCode.isNullOrBlank()) {
                sCode = setupProfile?.merchantLogoCode
            }

            sCode += ".bmp"

            if (isAssetFileExists(context, sCode!!)) {
                //bitmap = getImageFromAssetsFile(context, sCode)!!
            }
        }


        var bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!


        var title_text = ""
        if (!title.isNullOrBlank()) {
            title_text = "**** $title ****"
        }

        //val bitmap: Bitmap = getImageFromAssetsFile(context, "coral_app_icon.bmp")!!

        combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
        combBitmap.addBitmap(bitmap)
        //Title
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                merchantName,
                22,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );
        combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                it.transDate ?: "",
                it.transTime ?: "",
                26,
                true,
                false
            )
        )
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "REF",
                it.transRef ?: "",
                26,
                true,
                false
            )
        )
        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("MERCHANT ID",it.merchantid ?: "",26, true, false))
        combBitmap.addBitmap(GenerateBitmap.generateGap(5))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "--------------------------------------",
                20,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(5))
        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("PURCHASE", 28, GenerateBitmap.AlignEnum.CENTER, true, false));
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                it.responseDescription ?: "",
                26,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(5)) // print row gap
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "--------------------------------------",
                20,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(5))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                title_text,
                26,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );

        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "--------------------------------------",
                20,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )
        combBitmap.addBitmap(GenerateBitmap.generateGap(10))
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Type",
                it.narration ?: "",
                26,
                true,
                false
            )
        )
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Account",
                it.customerPhoneNo ?: "",
                20,
                true,
                false
            )
        )
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "NAME",
                it.customerName ?: "",
                20,
                true,
                false
            )
        )
        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("BATCH NO.", it.batchno ?: "", 26, true, false))
        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("SEQ No.", it.sequenceno ?: "", 26, true, false))

        combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AMOUNT:", mamount, 30, true, false))

        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "--------------------------------------",
                20,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        )
        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AID:",it.aid ?: "",26,true,false))

        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "RESPONSE CODE",
                it.responseCode ?: "",
                26,
                true,
                false
            )
        )
        /*        combBitmap.addBitmap(GenerateBitmap.str2Bitmap("AC", it.ac ?: "", 26, true, false))
         combBitmap.addBitmap(GenerateBitmap.str2Bitmap("TVR", it.tvr ?: "", 26, true, false))
         combBitmap.addBitmap(GenerateBitmap.str2Bitmap("TSI", it.tsi ?: "", 26, true, false))
         combBitmap.addBitmap(
             GenerateBitmap.str2Bitmap(
                 "**************************************",
                 20,
                 GenerateBitmap.AlignEnum.CENTER,
                 true,
                 false
             )
         )*/
        combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
        combBitmap.addBitmap(GenerateBitmap.generateLine(1)) // print one line
        combBitmap.addBitmap(GenerateBitmap.generateGap(10)) // print row gap
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Please Retain Receipt",
                23,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "Thank You",
                26,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );
        combBitmap.addBitmap(
            GenerateBitmap.str2Bitmap(
                "*** Widerpay v1.0*** ",
                23,
                GenerateBitmap.AlignEnum.CENTER,
                true,
                false
            )
        );
        //combBitmap.addBitmap(GenerateBitmap.str2Bitmap("Copyright 2023, Widerpay.", 23, GenerateBitmap.AlignEnum.CENTER, true, false));
        combBitmap.addBitmap(GenerateBitmap.generateGap(60)) // print row gap
        return combBitmap.getCombBitmap()
    }

    fun convertHexToString(hex: String): String? {
        val sb = java.lang.StringBuilder()
        val temp = java.lang.StringBuilder()

        //49204c6f7665204a617661 split into two characters 49, 20, 4c...
        var i = 0
        while (i < hex.length - 1) {


            //grab the hex in pairs
            val output = hex.substring(i, i + 2)
            //convert hex to decimal
            val decimal = output.toInt(16)
            //convert the decimal to character
            sb.append(decimal.toChar())
            temp.append(decimal)
            i += 2
        }
        return sb.toString()
    }

    fun injectPOSWithAIDAndCaps(mflag: Boolean = false): Boolean {

        //see the update here in this section  Get another push check  v9
        val capkEntityList: List<CapkEntity> = AidsUtil.getAllCapks()
        val aidEntityList: List<AidEntity> = AidsUtil.getAllAids()

        try {
            if (!mflag) {
                val mAid = mEmvL2!!.deleteAllAids()
                val mCap = mEmvL2!!.deleteAllCapks()

                // val mm = mPinPad?.setKeyAlgorithm(PinpadConst.KeyAlgorithm.DUKPT_2)

                val caps = mEmvL2!!.addCapks(capkEntityList)
                val aid = mEmvL2!!.addAids(aidEntityList)
                return true
            }

            /*val key = "C1D0F8FB4958670DBA40AB1F3752EF0D"
            val ksn = "FFFF9876543210" + "000000"
            mPinPad?.setKeyAlgorithm(PinpadConst.KeyAlgorithm.DUKPT_2)

            val dukptObj = DukptObj(
                key,
                ksn,
                PinpadConst.DukptKeyType.DUKPT_IPEK_PLAINTEXT,
                PinpadConst.DukptKeyIndex.DUKPT_KEY_INDEX_0
            )
            val ret: Int? = mPinPad?.dukptKeyLoad(dukptObj)
            if (ret == 0){
                return true
            }*/


        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        return false
    }

    suspend fun getWiderpayCustomerDetails(
        request: NameEnquiry,
        api_token: String?
    ): JsonResponse? {
        var mresponse: JsonResponse? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.getWiderpayCustomerDetails(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson()?.fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            val mm = e.message
        }
        return mresponse
    }

    private suspend fun fetchFromAPI(startDate: String, endDate: String): List<TransactionOnline>? {
        /*      var mresponse: List<TransactionOnline>? = null
              val request = PeriodicParameter(startDate, endDate)
              val jsonbodyString:String = Gson().toJson(request)
              val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")
              val mresult = mproxyRemote.getAllBanks(encbody!!)
              if (mresult != null){
                  mresponse = if (mresult.isSuccessful) {
                      val mes = ETLPerform.decrypt(mresult.body().toString(), api_key!!)
                      val typeToken = object : TypeToken<List<Banks_entity>>() {}.type
                      Gson()?.fromJson<List<Banks_entity>>(mes, typeToken)
                  }else{
                      null
                  }
              }
              return  mresponse*/
        return null
    }

    suspend fun getOnlineTransactions(
        request: PeriodicParameter,
        api_token: String?
    ): List<TransactionOnline>? {
        var mresponse: List<TransactionOnline>? = null
        var mHistoryresponse: List<TransactionOnline>? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.getOnlineTransactions(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    val typeToken = object : TypeToken<List<TransactionOnline>>() {}.type
                    Gson()?.fromJson<List<TransactionOnline>>(mes, typeToken)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            val mm = e.message
        }
        return mresponse
    }

    suspend fun getTransactionHistoryByLocalref(vlocal_ref: String): Transaction_History? {
        return mproxyDAOR.getUssdTransactionResponseByLocalRef(vlocal_ref)
    }

    suspend fun logTransactionHistory(request: Transaction_History): Boolean {
        var vresult = false
        try {
            request.api_id = pri_api_id
            val mm = mproxyDAOR.addTransactionHistory(request)
            mm.let { vresult = true }
        } catch (e: Exception) {
            val mm = e.message
        }
        return vresult
    }

    suspend fun getViewTransactionHistoryLimitedFivethy(): List<POSTransactionResponse>? {
        /*val mm = mproxyDAOR.deleteAllTransactionHistory()*/
        return mproxyDAOR.getTransactionHistoryAllLimitTwenty(pri_api_id)
    }

    suspend fun getViewLastTransactionHistoryLimitedOne(): POSTransactionResponse? {
        /*val mm = mproxyDAOR.deleteAllTransactionHistory()*/
        return mproxyDAOR.getLastTransactionHistoryAllLimitOne(pri_api_id)
    }

    suspend fun getViewTransactionHistoryEOD(date_val: String): List<POSTransactionResponse>? {
        return mproxyDAOR.getTransactionHistoryEOD(pri_api_id, date_val)
    }


    suspend fun getViewTransactionHistoryTotal(): TransactionTotal? {
        return mproxyDAOR.getTransactionHistoryTotal(pri_api_id)
    }

    suspend fun deleteAllTransactionHistory(): Int? {
        return mproxyDAOR.deleteAllTransactionHistory()
    }

    suspend fun duplicateTransactionHistory(originalId: Int, numberOfCopies: Int = 100): Boolean {
        try {
            // Retrieve the original transaction history record
            val originalTransaction = mproxyDAOR.getTransactionHistoryById(originalId)
            var local_reference = "0";
            var remote_reference = "0";
            var rrn = "0"

            if (originalTransaction != null) {
                for (i in 1..numberOfCopies) {
                    // Create a new copy of the original transaction
                    local_reference = generateRandomNumber(17); rrn =
                        generateRandomNumber(12); remote_reference = rrn.toString()
                    val newTransaction = originalTransaction.copy(id = 0)
                    newTransaction.rrn = rrn; newTransaction.local_reference =
                        local_reference; newTransaction.remote_reference = remote_reference
                    newTransaction.transDate = "2024-05-31"
                    // Insert the new transaction into the database
                    mproxyDAOR.addTransactionHistory(newTransaction)
                }
                return true
            } else {
                //_viewModelEvent.value = VMEvent.TOASTDIALOG("Transaction history with ID $originalId not found.")
                //throw IllegalArgumentException("Transaction history with ID $originalId not found.")
                return false
            }
        } catch (ex: Exception) {
            return false
        }
    }

    suspend fun getViewTransactionHistoryByDate(
        startDate: String,
        endDate: String
    ): List<POSTransactionResponse>? {
        /*val mm = mproxyDAOR.deleteAllTransactionHistory()*/
        return mproxyDAOR.getTransactionHistoryAllByDate(pri_api_id, startDate, endDate)
    }

    suspend fun processDownloadNusParameter(
        payload: DownloadParameterModel,
        processorID: Int? = 0
    ): Triple<String, String, NusDownloadParameter?> {
        var code = "505" // Default code for an error
        var msg = "Unknown Error"
        var nusDownloadParameter: NusDownloadParameter? = null
        var mresul: Response<NusDownloadParameter?>? = null
        try {
            val setupProfile = retrievedProfileSetup()

            if (processorID != null && processorID == 1) { // 1 means povas
                val baseurlAndAct = setupProfile?.povas?.let { parseUrl(it) }
                val requeryService =
                    RequeryService.getInstance(context, baseurlAndAct?.baseUrl, true)
                mresul = requeryService.genericAPI("prep_posvas", payload)
            } else {
                val baseurlAndAct = setupProfile?.nus?.let { parseUrl(it) }   //nus purchase is 0
                val requeryService =
                    RequeryService.getInstance(context, baseurlAndAct?.baseUrl, true)
                mresul = baseurlAndAct?.actionName?.let {
                    requeryService.genericAPI(
                        "prep_nus",
                        payload
                    )
                }
            }

            if (mresul != null) {
                if (mresul.isSuccessful) {
                    code = "00"
                    msg = "Successful"
                    nusDownloadParameter = mresul.body()
                } else if (!mresul.isSuccessful) {
                    msg = "Unable to download Paramameter"
                }
            }
        } catch (e: SocketTimeoutException) {
            code = "P01"
            msg = e.message ?: "Socket Timeout Exception"
        } catch (e: MalformedJsonException) {
            code = "05"
            msg = "Masterkey Download Failed"
        } catch (e: Exception) {
            code = "505"
            msg = e.message ?: "Unknown Error"
        }
        return Triple(code, msg, nusDownloadParameter)
    }
    ///upodate for the journal

    suspend fun processPurchase(request: EmvCardData): Triple<String, String, POSTransactionResponse?> {
        var code = "505" // Default code for an error yes
        var msg = "Unknown Error";
        var mresponse: POSTransactionResponse? = POSTransactionResponse("")
        var mCardresponse: CardBalance? = CardBalance("")
        var api_key: String? = null
        val username = pri_api_id;
        val mobile_mac = pri_mobile_mac

        val reg = mproxyDAOR.getOnlyRegister(1)
        if (reg != null) {
            api_key = reg.api_token
        }

        var jsonbodyString: String = Gson().toJson(request)
        Log.d("PURCHASE_POS", "Sent Time Before decrpted ${ETLPerform.getCurrentTime()}")
        var encbody: String? =
            ETLPerform.encrypt(jsonbodyString, username, api_key!!, mobile_mac, "")
        if (request.realamount == "000") {

            encbody = ETLPerform.encrypt(jsonbodyString, username, api_key!!, mobile_mac, "")
        }
        try {
            val mresult = if (request.realamount == "000") {
                mproxyRemoteCardBalance.POSCheckBalance(encbody!!)
            } else {
                Log.d("PURCHASE_POS", "Sent Time ${ETLPerform.getCurrentTime()}")
                mproxyRemote.submitPOSPurchasedDesktop(encbody!!)

            }
            if (mresult == null) return Triple(code, "Empty response", mresponse)

            if (mresult?.isSuccessful == true) {
                if (request.realamount.equals("000")) {
                    val mes = ETLPerform.decrypt(mresult.body().toString(), api_key!!)
                    mCardresponse = Gson()?.fromJson(mes, CardBalance::class.java)
                    println("Card bal response:$mCardresponse")
                    mresponse?.totalApprovedAmount =
                        mCardresponse?.availableBalance?.toDoubleOrNull() ?: 0.0
                    mresponse?.totalDeclinedAmount =
                        mCardresponse?.currentBalance?.toDoubleOrNull() ?: 0.0
                    mresponse?.pan = mCardresponse?.pan; mresponse?.responseDescription =
                        mCardresponse?.responseDescription; mresponse?.responseCode =
                        mCardresponse?.responseCode
                    return Triple("00", "Done", mresponse)
                    //transfer the reponse to interswitch resoponse yes
                } else {
                    Log.d(
                        "PURCHASE_POS",
                        "Received Time before Descript ${ETLPerform.getCurrentTime()}"
                    )
                    val mes = ETLPerform.decrypt(mresult.body().toString(), api_key!!)
                    mresponse = Gson()?.fromJson(mes, POSTransactionResponse::class.java)
                    Log.d("PURCHASE_POS", "Received Time ${ETLPerform.getCurrentTime()}")
                    return Triple("00", "Successful", mresponse)
                    //transfer the reponse to interswitch resoponse
                }

            } else {
                val mm4 =
                    mresult?.errorBody()?.source()?.buffer?.readString(Charset.defaultCharset())
            }

        } catch (e: IOException) {
            when (e) {
                is SocketTimeoutException -> {
                    code = "P01";
                    msg = "Transaction timed out after 20 seconds.";
                }

                is SSLException -> {
                    code = "P01"; msg = "(SSL Exception)Transaction timed out after 20 seconds.";
                }

                is ConnectException -> {
                    code = "P01"; msg =
                        "(Connection Exception)Transaction timed out after 20 seconds.";
                }

                is UnknownHostException -> {
                    code = "P01"; msg =
                        "(UnknownHostException Exception)Transaction timed out after 20 seconds.";
                }

                else -> {
                    code = "P01"; msg =
                        "(Other Network Exception)Transaction timed out after 20 seconds.";
                }
            }

        } catch (e: Exception) {
            msg = "${e.message}"
        }
        Log.d("PURCHASE_POS", "Received Time ${ETLPerform.getCurrentTime()}")
        return Triple(code, msg, mresponse)
    }

    suspend fun RequeryTransaction(request: queryParameter): Triple<String, String, POSTransactionResponse?> {
        var code = "505" // Default code for an error
        var msg = "Unknown Error";
        var mresponse: POSTransactionResponse? = POSTransactionResponse("")

        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, null, api_token!!, "macAddress", "")
        try {
            var mresult = mproxyRemote.POSTransactionRequery(encbody!!)
            if (mresult == null) return Triple(code, "Empty response", mresponse)

            if (mresult?.isSuccessful == true) {
                val mes = ETLPerform.decrypt(mresult.body().toString(), api_token!!)
                mresponse = Gson()?.fromJson(mes, POSTransactionResponse::class.java)
                return Triple("00", "Successful", mresponse)
                //transfer the reponse to interswitch resoponse
            } else {
                val mm4 =
                    mresult?.errorBody()?.source()?.buffer?.readString(Charset.defaultCharset())
            }

        } catch (e: SocketTimeoutException) {
            code = "P01"; msg = "Transaction timed out after 45 seconds."
        } catch (e: Exception) {
            msg = "${e.message}"
        }
        return Triple(code, msg, mresponse)
    }

    suspend fun CheckBillerFromGroup2(
        groupID: Int,
        _viewModelEvent: SingleLiveEvent<VMEvent>,
        vlistofVasBillerByGroup: MutableLiveData<List<VasBillerFromGroup>?>
    ) {
        try {
            _viewModelEvent.value =
                VMEvent.PROGRESSDIALOG("Please wait, while loading Data-Biller", 1)
            vlistofVasBillerByGroup.value = getListOfBillerByGroupID(groupID)
            if (vlistofVasBillerByGroup.value == null || vlistofVasBillerByGroup.value!!.size <= 0) {
                //Load Biller Group 6 from remote server
                val registration: Registration? = getMerchantProfile()
                if (registration != null) {
                    val request = ParameterIDOnly(groupID.toString())
                    val mresponse: List<BillersModel>? =
                        getListOfBillerModel(request, registration.api_token)
                    if (mresponse != null) {
                        val billerFromGroups = mresponse.map {
                            VasBillerFromGroup(
                                it.id,
                                it.name,
                                it.slug,
                                it.groupId
                            )
                        }
                        LogVasBillerFromGroup(billerFromGroups)
                        vlistofVasBillerByGroup.value = billerFromGroups
                    } else {
                        _viewModelEvent.value =
                            VMEvent.TOASTDIALOG("Unable to download Biller group. Please try again....")
                    }
                } else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("User profile cannot be empty")
                }

            }
            _viewModelEvent.value =
                VMEvent.PROGRESSDIALOG("Please wait, while loading Data-Biller", 0)
        } catch (e: Exception) {

        }

    }

    suspend fun CheckBillerFromGroup(groupID: Int, _viewModelEvent: SingleLiveEvent<VMEvent>) {
        try {
            _viewModelEvent.value =
                VMEvent.PROGRESSDIALOG("Please wait, while loading Data-Biller", 1)
            val vasBillerG: VasBillerFromGroup? = CheckIfThereIsBillerGroupSix(groupID)
            if (vasBillerG == null) {
                //Load Biller Group 6 from remote server
                val registration: Registration? = getMerchantProfile()
                if (registration != null) {
                    val request = ParameterIDOnly(groupID.toString())
                    val mresponse: List<BillersModel>? =
                        getListOfBillerModel(request, registration.api_token)
                    if (mresponse != null) {
                        val billerFromGroups = mresponse.map {
                            VasBillerFromGroup(
                                it.id,
                                it.name,
                                it.slug,
                                it.groupId
                            )
                        }
                        LogVasBillerFromGroup(billerFromGroups)
                    } else {
                        _viewModelEvent.value =
                            VMEvent.TOASTDIALOG("Unable to download Biller group. Please try again....")
                    }
                } else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("User profile cannot be empty")
                }

            }
            _viewModelEvent.value =
                VMEvent.PROGRESSDIALOG("Please wait, while loading Data-Biller", 0)
        } catch (e: Exception) {
            var err = e.message
            _viewModelEvent.value =
                VMEvent.TOASTDIALOG("Unable to download Biller group. Please try again....")
        }

    }

    suspend fun getBillerGroupsFromServer(api_token: String?): List<BillerGroupsModel>? {
        val request = UserAccount(pri_api_id, "", pri_mobile_mac)
        var mresponse: List<BillerGroupsModel>? = null;
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.getBillerGroup(encbody!!)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    val typeToken = object : TypeToken<List<BillerGroupsModel>>() {}.type
                    mresponse = Gson()?.fromJson<List<BillerGroupsModel>>(mes, typeToken)
                } else if (!mresul.isSuccessful) {
                    val mm4 =
                        mresul.errorBody()?.source()?.buffer?.readString(Charset.defaultCharset())
                    mresponse = if (ETLPerform.isValidJson(mm4.toString())) {
                        null
                    } else {
                        null
                    }
                }
            }
        } catch (e: SocketTimeoutException) {
            //mresponse  =   JsonResponse("P01", e.message)
        } catch (e: Exception) {
            //mresponse  =   JsonResponse("505", e.message)
        }
        return mresponse
    }

    suspend fun getDefaultGroupDeller(): VasBillerGroup? {
        return mproxyDAOR.getCheckIFBillerGroupExit()
    }

    suspend fun LogVasBillerGroup(vasBillerGroup: List<VasBillerGroup>) {
        mproxyDAOR.addVasBillerGroup(vasBillerGroup)
    }

    suspend fun CheckIfThereIsBillerGroupSix(groupID: Int): VasBillerFromGroup? {
        return mproxyDAOR.getCheckIFBillerFromGroupExit(groupID)
    }

    suspend fun getSavedBeneficiaryVas(sortC: String): List<VasCustomerBase>? {
        return mproxyDAOR.getVasCustomerBaseAll()
    }

    suspend fun validateCustomer(
        request: CustomerEnquiryRequestModel,
        api_token: String?
    ): CustomerEnquiryResponseModel? {
        var mresponse: CustomerEnquiryResponseModel? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.validateVasCustomer(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson().fromJson(mes, CustomerEnquiryResponseModel::class.java)
                } else {
                    null
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

    suspend fun ProcessedToGetBillerByLocalOrRemote(
        billerID: Int,
        _viewModelEvent: SingleLiveEvent<VMEvent>,
        p_productListSelectedByBillerID: MutableLiveData<List<VasProductFromBiller>?>,
        flag: Boolean
    ) {
        var textData = "BottomSheetProducts"
        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait..", 1)
        try {
            p_productListSelectedByBillerID.value = getVasProductList(billerID)
            if (p_productListSelectedByBillerID.value != null && p_productListSelectedByBillerID.value?.size!! > 0 && flag) {
                _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("BottomSheetProducts", 2)
            } else {
                val registration = getMerchantProfile()
                if (registration != null) {
                    val request = ParameterIDOnly(billerID.toString())
                    val mresponse: List<PackagesModel>? =
                        getProductListByBillerID(request, registration.api_token)
                    if (mresponse != null) {
                        p_productListSelectedByBillerID.value = mresponse.map {
                            VasProductFromBiller(
                                it.id,
                                it.name,
                                it.slug,
                                it.billerId,
                                it.amount
                            )
                        }
                        LogVasProductFromBillerID(p_productListSelectedByBillerID.value!!)
                        if (!flag) {
                            textData = "refreshList"
                        }
                        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY(textData, 2)
                    } else {
                        _viewModelEvent.value =
                            VMEvent.TOASTDIALOG("Unable to download products due to internet connectivity")
                    }
                } else {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Merchant Profile cannot be empty")
                }
            }
        } catch (e: Exception) {

        }
        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait..", 0)
    }

    suspend fun InsertVasCustomerBase(vasCustomerBase: VasCustomerBase): Long {
        return mproxyDAOR.insertVasCustomerBase(vasCustomerBase)
    }

    suspend fun getVasCustomerBaseByID(vasCustomerBaseID: String): VasCustomerBase? {
        return mproxyDAOR.getVasCustomerBaseByID(vasCustomerBaseID)
    }

    suspend fun getVasProductList(billerID: Int): List<VasProductFromBiller>? {
        return mproxyDAOR.getVasProductListByBillerID(billerID)
    }

    suspend fun LogVasProductFromBillerID(value: List<VasProductFromBiller>) {
        mproxyDAOR.addVasProductFromBiller(value)
    }


    suspend fun getProductListByBillerID(
        request: ParameterIDOnly,
        api_token: String?
    ): List<PackagesModel>? {
        var mresponse: List<PackagesModel>? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.getProductListByBillerID(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    val typeToken = object : TypeToken<List<PackagesModel>>() {}.type
                    Gson()?.fromJson<List<PackagesModel>>(mes, typeToken)
                } else {
                    null
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

    suspend fun postVasTransaction(
        request: VasTransactionProcess,
        api_token: String?,
        vPin: String
    ): VasTransactionProcessResponseModel? {
        var mresponse: VasTransactionProcessResponseModel? = null;
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, vPin)
        try {
            val mresul = mproxyRemote.posVasTransaction(encbody!!)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    mresponse = Gson().fromJson(mes, VasTransactionProcessResponseModel::class.java)
                } else if (!mresul.isSuccessful) {
                    val mm4 =
                        mresul.errorBody()?.source()?.buffer?.readString(Charset.defaultCharset())
                    mresponse = if (ETLPerform.isValidJson(mm4.toString())) {
                        null
                    } else {
                        null
                    }
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = VasTransactionProcessResponseModel(
                "true",
                "",
                "Transaction timeout after 20second",
                "P01",
                "",
                "",
                null
            )
        } catch (e: Exception) {
            e.let {
                mresponse = VasTransactionProcessResponseModel(
                    "true",
                    "",
                    it.message!!,
                    "505",
                    "",
                    "",
                    null
                )
            }
        }
        return mresponse
    }

    suspend fun getListOfBillerModel(
        request: ParameterIDOnly,
        api_token: String?
    ): List<BillersModel>? {
        var mresponse: List<BillersModel>? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, pri_mobile_mac, "")
        try {
            val mresul = mproxyRemote.getBillerFromGroupID(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    val typeToken = object : TypeToken<List<BillersModel>>() {}.type
                    Gson()?.fromJson<List<BillersModel>>(mes, typeToken)
                } else {
                    null
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

    suspend fun processNibbsPurchase(
        payload: IntellifinPurchaseRequest,
        processorID: Int?,
        tranType: Int = 1
    ): Triple<String, String, IntellifinNibssResponse?> {
        var code = "505" // Default code for an error
        var msg = "Unknown Error"
        var purcahseresponse: IntellifinNibssResponse? = null
        var mresul: Response<IntellifinNibssResponse?>? = null
        var mresultv2: Response<ResponseBody?>? = null
        var mresultInterswitch: Response<InterswitchResponse?>? = null
        val setupProfile = retrievedProfileSetup()
        try {
            if (processorID != null && processorID == 1) { // 1 means povas
                val baseurlAndAct = setupProfile?.povas?.let { parseUrl(it) }
                val requeryService =
                    RequeryService.getInstance(context, baseurlAndAct?.baseUrl, true)
                payload.transtype = tranType.toString()
                mresul = baseurlAndAct?.actionName?.let { requeryService.genericAPI(it, payload) }
                //mresul = mproxyRequery.NissPurchasePosvas(payload)
            } else if (processorID != null && processorID == 2) // 2 means Interswitch
            {
                val baseurlAndAct = setupProfile?.interswitch?.let { parseUrl(it) }
                //val baseUrl = "http://104.130.26.206/interswitch/api/"
                val requeryService =
                    RequeryService.getInstance(context, baseurlAndAct?.baseUrl, true)
                val requestIntsw: IntellifinInterSwitchRequest = getInterswitchPrep(payload)
                requestIntsw.CardSeqNo = requestIntsw.CardSeqNo?.takeLast(3)
                requestIntsw.LocCity = requestIntsw.LocCity?.let { extractCharactersAndPad(it, 13) }
                requestIntsw.LocInfo = requestIntsw.LocInfo?.let { extractCharactersAndPad(it, 23) }
                requestIntsw.TranType = tranType.toString()
                mresultInterswitch = baseurlAndAct?.actionName?.let {
                    requeryService.genericAPIString(
                        it,
                        requestIntsw
                    )
                }
            } else {
                val baseurlAndAct = setupProfile?.nus?.let { parseUrl(it) }   //nus purchase is 0
                val requeryService =
                    RequeryService.getInstance(context, baseurlAndAct?.baseUrl, true)
                payload.transtype = tranType.toString()
                mresul = baseurlAndAct?.actionName?.let { requeryService.genericAPI(it, payload) }
                //mresultv2 = baseurlAndAct?.actionName?.let { requeryService.genericAPISringBody(it, payload) }
                //mresul = mproxyRequery.NissPurchase(payload)
            }
            if (mresultInterswitch != null) {
                if (mresultInterswitch.isSuccessful) {
                    code = "00"
                    msg = "Successful"
                    val mresult2 = mresultInterswitch.body()
                    if (mresult2 != null) {
                        purcahseresponse = IntellifinNibssResponse(
                            mresult2.Response,
                            mresult2.STAN,
                            mresult2.REFNO,
                            mresult2.STAN,
                            mresult2.iccResponse,
                            mresult2.Message
                        )
                    }
                } else if (!mresultInterswitch.isSuccessful) {
                    val mm5 = mresultInterswitch.errorBody().toString()
                    msg =
                        "An error occurred due to the sending of the purchase transaction request." //jjh
                }
            }
            if (mresultv2 != null) {
                if (mresultv2.isSuccessful) {
                    code = "00"
                    msg = "Successful"
                    val rawString = mresultv2.body()?.string()
                    val mm = rawString
                    //purcahseresponse = mresul.body()
                } else if (!mresultv2.isSuccessful) {
                    msg =
                        "An error occurred due to the sending of the purchase transaction request."
                }
            }
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    code = "00"
                    msg = "Successful"
                    purcahseresponse = mresul.body()
                } else if (!mresul.isSuccessful) {
                    val errobody = mresul.errorBody()?.string() //j
                    msg =
                        "An error occurred due to the sending of the purchase transaction request."
                }
            }
        } catch (e: SocketTimeoutException) {
            code = "P01"
            msg = e.message ?: "Socket Timeout Exception"
            purcahseresponse = IntellifinNibssResponse(code, "", payload.rrn, "", msg)
        } catch (e: MalformedJsonException) {
            val mesge = e.message
            code = "505"
            msg = "An error occurred due to a serialized response model."
            purcahseresponse = IntellifinNibssResponse(code, "", payload.rrn, "", msg)
        } catch (e: Exception) {
            code = "505"
            msg = e.message ?: "Unknown Error"
            purcahseresponse = IntellifinNibssResponse(code, "", payload.rrn, "", msg)
        }
        return Triple(code, msg, purcahseresponse)
    }

    fun extractCharactersAndPad(input: String, minLength: Int): String {
        require(minLength >= 0) { "Minimum length must be non-negative" }

        return input.take(minLength).padEnd(minLength, '0')
    }

    suspend fun LogVasBillerFromGroup(billerFromGroups: List<VasBillerFromGroup>) {
        mproxyDAOR.addVasBillerfromGroupID(billerFromGroups)
    }

    private fun getInterswitchPrep(
        payload: IntellifinPurchaseRequest,
        tranType: Int = 1
    ): IntellifinInterSwitchRequest {
        return IntellifinInterSwitchRequest(
            payload.merchantid,
            payload.pinblock ?: "",
            "370011",
            payload.amount,
            getCurrentUnixTime11Digits().toString(),
            payload.merchant_address?.let { padMerchantValue(it, 23) },
            payload.merchant_address?.let { padMerchantValue(it, 13) },
            "LA",
            "NG",
            "",
            payload.track2,
            payload.panseqno,
            "0",
            getCurrentUnixTime11Digits().toString().substring(0, 6),
            "${padMerchantValue(getCurrentUnixTime11Digits().toString(), 12)}",
            payload.iccdata,
            tranType.toString(),
            "566",
            "566",
            "5999",
            "0",
            payload.terminalid,
            "0"
        )
    }

    suspend fun getListOfBillerByGroupID(groupID: Int): List<VasBillerFromGroup>? {
        return mproxyDAOR.getListOfBillerByGroupID(groupID)
    }

    fun getMerchantProfile(): Registration? {
        try {
            val jsonString = FlatFile.prefs.pull(WPConvars.widerpay_user_profile, "")
            return Gson().fromJson(jsonString, Registration::class.java)
        } catch (e: Exception) {

        }
        return null
    }

    fun padMerchantValue(merchantValue: String, paddingValue: Int): String {
        require(paddingValue >= 0) { "Padding value must be non-negative" }

        val paddedMerchantValue = merchantValue.padEnd(paddingValue, '0')
        return paddedMerchantValue
    }

    fun getCurrentUnixTime11Digits(): Long {
        val currentTimeMillis = System.currentTimeMillis()
        return currentTimeMillis / 1000 // Convert milliseconds to seconds
    }

    suspend fun callhomeSubmit(request: CallHomeRequest): Triple<String, String, CallHomeResponse?> {
        var mresponse: CallHomeResponse? = null
        var code = "505" // Default code for an error
        var msg = "Unknown Error"
        try {
            val setupProfile = retrievedProfileSetup()
            val resultBaseComb = parseUrl(setupProfile?.nus.toString())

            val requeryService = RequeryService.getInstance(context, resultBaseComb.baseUrl, true)
            val mresul = requeryService.genericAPI("callhome_nus", request)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    mresponse = mresul.body()
                    code = "00"
                } else if (!mresul.isSuccessful) {
                    code = "00"
                    msg = mresul.errorBody().toString()
                }
            }
        } catch (e: SocketTimeoutException) {
            msg = e.message.toString()
        } catch (e: Exception) {
            msg = e.message.toString()
        }
        return Triple(code, msg, mresponse)
    }

    fun parseUrl(url: String): UrlInfo {
        val parsedUrl = URL(url)
        val pathSegments = parsedUrl.path.split('/').filter { it.isNotEmpty() }
        val baseUrlPath = pathSegments.dropLast(1).joinToString("/") + "/"
        val baseUrl =
            "${parsedUrl.protocol}://${parsedUrl.host}${if (parsedUrl.port != -1) ":${parsedUrl.port}" else ""}/$baseUrlPath"
        val actionName = pathSegments.lastOrNull() ?: ""
        return UrlInfo(baseUrl, actionName)
    }

    suspend fun NotifyIntellifinJournal(request: IntellifinWebHookNotification): Triple<String, String, IntellifinWebHookResponse?> {
        var mresponse: IntellifinWebHookResponse? = null
        var code = "505" // Default code for an
        var msg = "Unknown Error"
        try {
            val setupProfile = retrievedProfileSetup()
            val baseurlAndAct = setupProfile?.journal?.let { parseUrl(it) }
            val requeryService = RequeryService.getInstance(context, baseurlAndAct?.baseUrl, true)
            val mresul = baseurlAndAct?.actionName?.let { requeryService.genericAPI(it, request) }
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    mresponse = mresul.body()
                    code = "00"
                } else if (!mresul.isSuccessful) {
                    code = "00"
                    msg = mresul.errorBody()?.string().toString()
                }
            }
        } catch (e: SocketTimeoutException) {
            msg = e.message.toString()
        } catch (e: Exception) {
            msg = e.message.toString()
        }
        return Triple(code, msg, mresponse)
    }

    suspend fun processDownloadNusParameterv(payload: DownloadParameterModel): NusDownloadParameter? {
        var mresponse: NusDownloadParameter? = null
        try {
            val mresul = mproxyRequery.NissNUSSDownload(payload)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    mresponse = mresul.body()
                } else if (!mresul.isSuccessful) {

                }
            }
        } catch (e: SocketTimeoutException) {
            //mresponse  =   POSTransactionResponse("P01", e.message)
        } catch (e: Exception) {
            // mresponse  =   POSTransactionResponse("505", e.message)
        }
        return mresponse

    }

    fun injectMasterkeyAndEpin(nusDownloadParameter: NusDownloadParameter): Boolean {
        try {
//widerpay default inject
            mPinPad?.setKeyAlgorithm(PinpadConst.KeyAlgorithm.DES)
            val masterKey: ByteArray = HexUtil.hexStringToByte("26025E495D37D362AE8364582F255BFD")
            val result = mPinPad?.injectClearTMK(0, masterKey, ByteArray(4))
            if (result != null && result == true) {

                //Encrypted PIN key
                val pinKey = HexUtil.hexStringToByte("25986B80D38F31070D8FCD67E59B8F08")
                val kcv =
                    HexUtil.hexStringToByte("00000000") // load PIN key "D0FB24EA73F599C1D0FB24EA73F599C1"
                val result2 =
                    mPinPad?.injectWorkKey(0, PinpadConst.PinPadKeyType.TPINK, pinKey, kcv)
                if (result2 != null && result2 == true) {
                    // mPinPad?.setKeyAlgorithm(PinpadConst.KeyAlgorithm.DES)
                    return true
                }
            } else {

            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    fun injectMasterkeyAndEpin(): Boolean {
        try {
            injectPOSWithAIDAndCaps()
            mPinPad?.setKeyAlgorithm(PinpadConst.KeyAlgorithm.DES)
            val masterKey: ByteArray = HexUtil.hexStringToByte("26025E495D37D362AE8364582F255BFD")
            val result = mPinPad?.injectClearTMK(0, masterKey, ByteArray(4))
            if (result != null && result == true) {

                //Encrypted PIN key
                val pinKey = HexUtil.hexStringToByte("25986B80D38F31070D8FCD67E59B8F08")
                val kcv =
                    HexUtil.hexStringToByte("00000000") // load PIN key "D0FB24EA73F599C1D0FB24EA73F599C1"
                val result2 = mPinPad?.injectWorkKey(0, PinpadConst.PinPadKeyType.TPINK, pinKey, kcv)
                if (result2 != null && result2 == true) {
                    // mPinPad?.setKeyAlgorithm(PinpadConst.KeyAlgorithm.DES)
                    return true
                }
            } else {
                return false
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }


    fun getSortCodeThreeDigits(input: String): String? {
        val firstDigitIndex = input.indexOfFirst { it.isDigit() }

        if (firstDigitIndex != -1 && firstDigitIndex + 4 <= input.length) {
            return input.substring(firstDigitIndex + 1, firstDigitIndex + 4)
        }

        return null
    }

    fun isAssetFileExists(context: Context, fileName: String): Boolean {
        try {
            context.assets.open(fileName).close()
            return true
        } catch (e: IOException) {
            // File does not exist or an error occurred
            return false
        }
    }

    suspend fun requeryNibssTransaction(request: NibssRequeryRequest): Triple<String, String, NibssRequeryResponse?> {
        var mresponse: NibssRequeryResponse? = null
        var code = "505" // Default code for an
        var msg = "Unknown Error"
        try {
            val setupProfile = retrievedProfileSetup()
            val baseurlAndAct = setupProfile?.requery?.let { parseUrl(it) }
            val requeryService = RequeryService.getInstance(context, baseurlAndAct?.baseUrl, true)
            val mresul = baseurlAndAct?.actionName?.let { requeryService.genericAPI(it, request) }
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    mresponse = mresul.body()
                    code = "00"
                } else if (!mresul.isSuccessful) {
                    code = "00"
                    msg = mresul.errorBody()?.string().toString()
                }
            }
        } catch (e: SocketTimeoutException) {
            msg = e.message.toString()
        } catch (e: Exception) {
            msg = e.message.toString()
        }
        return Triple(code, msg, mresponse)
    }

    suspend fun logFailedPrinting(
        request: List<POSTransactionResponse>,
        errorCode: Int,
        printType: String
    ): Triple<String, String, ResponseBody?> {
        var mresponse: ResponseBody? = null
        var code = "505" // Default code for an
        var msg = "Unknown Error"
        var merch = "";
        var terminalID = "TID"
        try {
            val setupProfile = retrievedProfileSetup()
            if (setupProfile != null && setupProfile.terminalId?.isNotEmpty()!!) {
                terminalID = setupProfile.terminalId!!
            }
            merch =
                terminalID + "_" + getCurrentDate2() + "_ErrorCode: " + errorCode + "_Flag:" + printType
            Log.d("DEE_FIREBASE", merch)
            var baseUrl = "https://widerpayhorizonpay-default-rtdb.firebaseio.com/$merch.json/"
            val jsonData = convertListToJson(request)
            //val baseurlAndAct = setupProfile?.requery?.let { parseUrl(it) }
            val requeryService = RequeryService.getInstance(context, baseUrl, true)
            val mresul = "/".let { requeryService.genericAPI(it, jsonData) }
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    mresponse = mresul.body()
                    code = "00"
                } else if (!mresul.isSuccessful) {
                    code = "00"
                    msg = mresul.errorBody()?.string().toString()
                }
            }
        } catch (e: SocketTimeoutException) {
            msg = e.message.toString()
        } catch (e: Exception) {
            msg = e.message.toString()
        }
        return Triple(code, msg, mresponse)
    }

    suspend fun logOnlineFB(
        request: String,
        logCode: Int,
        logType: String
    ): Triple<String, String, ResponseBody?> {
        var mresponse: ResponseBody? = null
        var code = "505" // Default code for an
        var msg = "Unknown Error"
        var merch = "";
        var terminalID = "cphoneno"
        try {
            val setupProfile = getMerchantProfile()
            if (!setupProfile?.cus_ID.isNullOrEmpty()) {
                terminalID = setupProfile!!.cus_ID!!
            }
            merch =
                terminalID + "_" + getCurrentDate2() + "_LogCode: " + logCode + "_Flag:" + logType
            Log.d("DEE_FIREBASE", merch)
            var baseUrl = "https://widerpayhorizonpay-default-rtdb.firebaseio.com/$merch.json/"
            val jsonData = Gson().toJson(request) //convertListToJson(request)
            //val baseurlAndAct = setupProfile?.requery?.let { parseUrl(it) }
            val requeryService = RequeryService.getInstance(context, baseUrl, true)
            val mresul = "/".let { requeryService.genericAPI(it, jsonData) }
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    mresponse = mresul.body()
                    code = "00"
                } else if (!mresul.isSuccessful) {
                    code = "00"
                    msg = mresul.errorBody()?.string().toString()
                }
            }
        } catch (e: SocketTimeoutException) {
            msg = e.message.toString()
        } catch (e: Exception) {
            msg = e.message.toString()
        }
        return Triple(code, msg, mresponse)
    }


    suspend fun resetPin(otpValue: String?, pinChanges: String?): JsonResponse? {
        var mresponse: JsonResponse? = null;
        val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "")
        val vreg = Gson().fromJson(jsonString, Registration::class.java)
        val api_token = vreg.api_token;
        val request = PhoneOnly(vreg.cus_ID, otpValue, "", "macAddress", pinChanges, "")
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, "macAddress", "")
        try {
            val mresul = mproxyRemote.ResetPin(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson()?.fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            val mm = e.message
        }
        return mresponse
    }

    suspend fun verifyPin(otpValue: String?, pinChanges: String?): JsonResponse? {
        var mresponse: JsonResponse? = null;
        val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "")
        val vreg = Gson().fromJson(jsonString, Registration::class.java)
        val api_token = vreg.api_token;
        val request = PhoneOnly(vreg.cus_ID, otpValue, "", "macAddress", "", "")
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, pri_api_id, api_token!!, "macAddress", "")
        try {
            val mresul = mproxyRemote.VerifyPin(encbody!!)
            if (mresul != null) {
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson()?.fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            val mm = e.message
        }
        return mresponse
    }

    fun getCurrentDate2(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val currentDate = Date()
        println(dateFormat.format(currentDate))
        return dateFormat.format(currentDate)
    }

    fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = Date()
        println(dateFormat.format(currentDate))
        return dateFormat.format(currentDate)
    }

    fun getYesterdayDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = Date()
        val yesterdayDate = Calendar.getInstance()
        yesterdayDate.time = currentDate
        yesterdayDate.add(Calendar.DAY_OF_YEAR, -1)
        println(dateFormat.format(yesterdayDate.time))
        return dateFormat.format(yesterdayDate.time)
    }

    fun currencyFormatter(input: Double): String? {
        try {
            val formatter = DecimalFormat("#,##0.00")
            return formatter.format(input)
        } catch (e: NumberFormatException) {
            // Handle the case where the input is not a valid number
            e.printStackTrace()
            return null
        }
    }

    fun generateRandomNumber(length: Int): String {
        val digits = "0123456789"
        val randomNumber = StringBuilder()

        for (i in 1..length) {
            val randomIndex = Random.nextInt(digits.length)
            randomNumber.append(digits[randomIndex])
        }

        return randomNumber.toString()
    }

    fun takeFirstThreeCharacters(str: String): String {
        return if (str.length > 3) {
            str.take(3)
        } else {
            str
        }
    }

    fun convertListToJson(request: List<POSTransactionResponse>): String {
        val gson = Gson()
        val type = object : TypeToken<List<POSTransactionResponse>>() {}.type
        return gson.toJson(request, type)
    }

    fun copyToClipboardOLd(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
    }


    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
    }


    fun isValidJson(jsonString: String): Boolean {
        return try {
            JsonParser.parseString(jsonString)
            true
        } catch (e: JsonSyntaxException) {
            false
        }
    }

    fun LocalAppVersion(): Double {
        val packageName = context.packageName
        val packageManager = context.packageManager
        val packageInfo = packageManager.getPackageInfo(packageName, 0)
        return packageInfo.versionName.toDouble()
    }

    fun getAppVersionCode(): Int {
        try {
            val packageName = context.packageName
            val packageManager = context.packageManager
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            return pInfo.versionCode
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
        return 0
    }

    fun formatDateString(input: String): String? {
        // Check if the input string is longer than 8 characters and is all digits
        if (input.length > 8 && input.all { it.isDigit() }) {
            // Extract the first 8 digits as the date components
            val year = input.substring(0, 4)
            val month = input.substring(4, 6)
            val day = input.substring(6, 8)

            // Return the formatted date string
            return "$year-$month-$day"
        }
        return null // Return null if conditions are not met
    }

    fun formatOrderDate(saleDate: String?): String {
        val dateFormat =
            android.icu.text.SimpleDateFormat("MMMM dd, yyyy, hh:mm a", Locale.getDefault())
        return try {
            if (!saleDate.isNullOrBlank()) {
                val parsedDate = dateFormat.parse(saleDate) ?: Date()
                dateFormat.format(parsedDate)
            } else {
                dateFormat.format(Date())
            }
        } catch (e: Exception) {
            dateFormat.format(Date()) // Fallback to current date on parsing error
        }
    }

    fun breakByWord(text: String, maxLineLength: Int): String {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            if ((currentLine + word).length <= maxLineLength) {
                currentLine += if (currentLine.isEmpty()) word else " $word"
            } else {
                lines.add(currentLine)
                currentLine = word
            }
        }

        if (currentLine.isNotEmpty()) lines.add(currentLine)

        return lines.joinToString("\n")
    }



}