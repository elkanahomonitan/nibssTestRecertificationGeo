package com.elkanah.horizonpaywiderpay.services

import android.content.Context
import com.elkanah.horizonpaywiderpay.BuildConfig
import com.elkanah.horizonpaywiderpay.etlutil.CustomDns
import com.elkanah.horizonpaywiderpay.etlutil.NetworkConnectionInterceptor
import com.elkanah.horizonpaywiderpay.models.POSParameterRequery
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

interface WiderpayService {

    @POST("VerifyingPhoneNo")
    suspend fun checkPhoneNumber(@Body request:String): Response<String?>
    @POST("SendOtp")
    suspend fun sendOTP(@Body request: String):Response<String?>
    @POST("ValidatesmsOTP")
    suspend fun validateOTP(@Body request: String):Response<String?>
    @POST("RegisteredNewMerchant")
    suspend fun submitRegistration(@Body request: String):Response<String?>

    @POST("ResetPassword")
    suspend fun resetPassword(@Body request: String):Response<String?>

    @POST("LoginMerchant")
    suspend fun validateUserLogin(@Body request: String):Response<String?>


    @POST("LoginWithBiometric")
    suspend fun validateByBiometric(@Body request: String):Response<String?>

    @POST("VerifyEmailOnly")
    suspend fun checkEmailIfExist(@Body request: String): Response<String?>

    @POST("GetSuperAdminBalance")
    suspend fun getBalance(@Body request: String): Response<String?>
    @POST("GetBalanceBySubOrAdmin")
    suspend fun getBalanceBySubOrAdmin(@Body request: String): Response<String?>


    @POST("GetBankSortCode")
    suspend fun getAllBanks(@Body request: String): Response<String?>

    @POST("CoralPayGetPayRef")
    suspend fun ussdGetRef(@Body request: String): Response<String?>

    @POST("CoralPayGetVeryifyPostedTrx")
    suspend fun ussdGetRefStatus(@Body request: String): Response<String?>

    @POST("LogWebPayment")
    suspend fun LogwebTransaction(@Body encbody: String): Response<String?>

    @POST("requeryWebByIDAndTrnRef")
    suspend fun RequeryCardTransactionByRef(@Body encbody: String): Response<String?>

    @POST("requeryWebByTrxRef")
    suspend fun RequeryCardTransactionByRefOnly(@Body encbody: String): Response<String?>

    @POST("RequeryFlutterTransfer")
    suspend fun requeryNIPTransferRefIDOnly(@Body encbody: String): Response<String?>


    @POST("ResetPIN")
    suspend fun ResetPin(@Body encbody: String): Response<String?>

    @POST("ValidatePINOnly")
    suspend fun VerifyPin(@Body encbody: String): Response<String?>

    @POST("updateBVNImgCredentials")
    suspend fun submitSecondLevelUSer(@Body encbody: String): Response<String?>

    @POST("bvnCheckApprovalStatusStep2")
    suspend fun bvnApprovalStatus(@Body encbody: String): Response<String?>

    @POST("GetNameEnquiry")
    suspend fun getAccountCustomerDetails(@Body encbody: String): Response<String?>

    @POST("VerifyingWiderpayCustomerID")
    suspend fun getWiderpayCustomerDetails(@Body encbody: String): Response<String?>

    @POST("InstantTransferToAccountSubAccount")
    suspend fun submitInstantTransfer(@Body encbody: String): Response<String?>

    @POST("UpdateFMCToken")
    suspend fun submitFCMToken(@Body encbody: String): Response<String?>


    @POST("WiderpayAccountToAccount")
    suspend fun submitWiderpayTransferrequest(@Body encbody: String): Response<String?>


    @POST("POSTransactionv5")
    suspend fun submitPOSPurchased(@Body encbody: String): Response<String?>

    //@POST("POSTransactionValidateWithPOSSerial")POSTransactionValidateWithUserLogin
    @POST("POSTransactionValidateWithUserLogin")
    suspend fun submitPOSPurchasedDesktop(@Body encbody: String): Response<String?>

    @POST("POSTransactionRequeryWithRef")
    suspend fun POSTransactionRequery(@Body encbody: String): Response<String?>
    @POST("GetBillerGroups")
    suspend fun getBillerGroup(@Body encbody: String): Response<String?>

    @POST("VasPaymentTransaction")
    suspend fun posVasTransaction(@Body encbody: String): Response<String?>

    @POST("GetBillersFromGroupID")
    suspend fun getBillerFromGroupID(@Body encbody: String): Response<String?>

    @POST("GetPackagesFromBillerID")
    suspend fun getProductListByBillerID(@Body encbody: String): Response<String?>

    @POST("CustomerEnquiry")
    suspend fun validateVasCustomer(@Body encbody: String): Response<String?>

    @POST("getAppVersion")
    suspend fun getAppVersion(@Body encbody: String): Response<String?>
    @GET("appupdate")
    suspend fun getAppVersionNew(): Response<String?>

    @GET("noticeboard")
    suspend fun getNoticeBoard(): Response<String?>

    @POST("CreateVirtualAccount")
    suspend fun createVirtualAccount(@Body encbody: String): Response<String?>

    @POST("getVirtualAccountBySubUserAccount")
    suspend fun getVirtualAccountBySubUserAccount(@Body encbody: String): Response<String?>

    @POST("POSCheckBalance")
    suspend fun POSCheckBalance(@Body encbody: String): Response<String?>

    @POST("RequeryByClientRef")
    suspend fun RequeryByClientRef(@Body encbody: POSParameterRequery): Response<POSTransactionResponse?>

    @POST("getTransactionHistoryByDate")
    suspend fun getOnlineTransactions(@Body encbody: String): Response<String?>

    @POST("logPOSChargeBack")
    suspend fun submitReversalRequest(@Body encbody: String): Response<String?>

    @POST("AddStore")
    suspend fun addNewStore(@Body encbody: String): Response<String?>

    @POST("ListStore/{merchantId}")
    suspend fun getStores(
        @Path("merchantId") merchantId: String,
        @Body encBody: String
    ): Response<String?>





    companion object {
        var retrofitService: WiderpayService? = null
        fun getInstance(context: Context, mFlag: Boolean, oType:Int, isPosCheckBalance: Boolean = false) : WiderpayService {
            var baseUrl = BuildConfig.BASE_URL_MAIN
            if(mFlag){baseUrl = BuildConfig.BASE_URL_MAIN_JWT}
            if(mFlag && oType == 1){baseUrl = BuildConfig.BASE_URL_UPDATE}
            if(mFlag && oType == 2){baseUrl = BuildConfig.BASE_URL_REQUERY}
            if (mFlag && oType == 3) {baseUrl = BuildConfig.BASE_URL_INVENTORY }
            if (retrofitService == null || mFlag  || (!mFlag && baseUrl == BuildConfig.BASE_URL_MAIN)) {

                val fallbackDnsServers = listOf("8.8.8.8", "1.1.1.1")
                val okHttpClient = OkHttpClient.Builder()
                    //.dns(CustomDns(fallbackDnsServers))
                    .retryOnConnectionFailure(true)
                    .connectTimeout(2, TimeUnit.SECONDS)
                    .writeTimeout(45, TimeUnit.SECONDS)
                    .readTimeout(45, TimeUnit.SECONDS).addInterceptor(NetworkConnectionInterceptor(context))
                    .build()

                // client for POSCheckBalance with extended timeout
                val okHttpClientPosCheck = OkHttpClient.Builder()
                    .retryOnConnectionFailure(true)
                    .connectTimeout(2, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .addInterceptor(NetworkConnectionInterceptor(context))
                    .build()

                val retrofit = Retrofit.Builder()
                    //.baseUrl("https://eea0b2d3cbef.ngrok-free.app/WiderpayAPIV3/WiderpayFullJwt/")
                    //.baseUrl("https://staggingposwiderpay.widerpay.com/WiderpayFullJwt/")
                    ///*val mm = ash "yes Rem Commit again yrss" yesIOOIUPPPPP2*/
                    //.baseUrl("http://192.168.1.114/WiderpayAPIV3/WiderpayFullJwt/")
                    //.baseUrl("https://widerpayv7.elkanahtech.com/WiderpayFullJwt/")
                    //.baseUrl("https://widerpaystaging.elkanahtech.com/WiderpayFullJwt/")
                    .baseUrl(baseUrl)
                    .addConverterFactory(ScalarsConverterFactory.create())
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(if (isPosCheckBalance) okHttpClientPosCheck else okHttpClient)
                    .build()
                retrofitService = retrofit.create(WiderpayService::class.java)
            }
            return retrofitService!!
        }
    }
}