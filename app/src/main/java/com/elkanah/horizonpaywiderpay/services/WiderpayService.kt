package com.elkanah.horizonpaywiderpay.services

import android.content.Context
import com.elkanah.horizonpaywiderpay.etlutil.NetworkConnectionInterceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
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

    @POST("updateBVNImgCredentials")
    suspend fun submitSecondLevelUSer(@Body encbody: String): Response<String?>

    @POST("bvnCheckApprovalStatusStep2")
    suspend fun bvnApprovalStatus(@Body encbody: String): Response<String?>

    @POST("GetNameEnquiry")
    suspend fun getAccountCustomerDetails(@Body encbody: String): Response<String?>

    @POST("VerifyingWiderpayCustomerID")
    suspend fun getWiderpayCustomerDetails(@Body encbody: String): Response<String?>

    @POST("InstantTransferToAccount")
    suspend fun submitInstantTransfer(@Body encbody: String): Response<String?>

    @POST("UpdateFMCToken")
    suspend fun submitFCMToken(@Body encbody: String): Response<String?>


    @POST("WiderpayAccountToAccount")
    suspend fun submitWiderpayTransferrequest(@Body encbody: String): Response<String?>


    @POST("POSTransactionv5")
    suspend fun submitPOSPurchased(@Body encbody: String): Response<String?>

    @POST("POSTransactionValidateWithPOSSerial")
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



    companion object {
        var retrofitService: WiderpayService? = null
        fun getInstance(context: Context) : WiderpayService {
            if (retrofitService == null) {
                val okHttpClient = OkHttpClient.Builder()
                    .connectTimeout(45, TimeUnit.SECONDS)
                    .writeTimeout(45, TimeUnit.SECONDS)
                    .readTimeout(45, TimeUnit.SECONDS).addInterceptor(NetworkConnectionInterceptor(context))
                    .build()

                val retrofit = Retrofit.Builder()
                    //.baseUrl("http://192.168.1.213/CoralPayTMS/ATM/")
                    ///*val mm = ash "yes Rem Commit again yrss" yesIOOIUPPPPP2*/
                    //.baseUrl("https://coralpaytms.elkanahtech.com/ATM/")
                    .baseUrl("https://widerpayv7.elkanahtech.com/WiderpayFullJwt/")
                    //.baseUrl("http://192.168.1.113/WiderpayAPIV3/WiderpayFullJwt/")
                    //.baseUrl(BuildConfig.BASE_URL_MAIN)
                    .addConverterFactory(ScalarsConverterFactory.create())
                    .addConverterFactory(GsonConverterFactory.create()).client(okHttpClient)
                    .build()
                retrofitService = retrofit.create(WiderpayService::class.java)
            }
            return retrofitService!!
        }
    }
}