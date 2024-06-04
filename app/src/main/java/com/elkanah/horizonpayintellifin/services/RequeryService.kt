package com.elkanah.horizonpayintellifin.services

import android.content.Context
import com.elkanah.horizonpayintellifin.etlutil.NetworkConnectionInterceptor
import com.elkanah.horizonpayintellifin.models.*
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit


interface RequeryService {


    @POST("RequeryByClientRef")
    suspend fun RequeryByClientRef(@Body encbody: POSParameterRequery): Response<POSTransactionResponse?>

    @POST("prep_nus")
    suspend fun NissNUSSDownload(@Body encbody: DownloadParameterModel): Response<NusDownloadParameter?>

    @POST("prep_povas")
    suspend fun NissPovasDownload(@Body encbody: DownloadParameterModel): Response<NusDownloadParameter?>

    @POST("transaction_nus")
    suspend fun NissPurchase(@Body encbody: IntellifinPurchaseRequest): Response<IntellifinNibssResponse?>

    @POST("transaction_povas")
    suspend fun NissPurchasePosvas(@Body encbody: IntellifinPurchaseRequest): Response<IntellifinNibssResponse?>

    @POST("{actionName}")
    suspend fun genericAPI(@Path("actionName") actionName:String,  @Body encbody: IntellifinWebHookNotification): Response<IntellifinWebHookResponse?>

    @POST("{actionName}")
    suspend fun genericAPIString(@Path("actionName") actionName:String,  @Body encbody: IntellifinInterSwitchRequest): Response<InterswitchResponse?>

    @POST("{actionName}")
    suspend fun genericAPI(@Path("actionName") actionName:String,  @Body encbody: IntellifinInterSwitchRequest): Response<IntellifinNibssResponse?>

    @POST("{actionName}")
    suspend fun genericAPI(@Path("actionName") actionName:String,  @Body encbody: CallHomeRequest): Response<CallHomeResponse?>

    @POST("{actionName}")
    suspend fun genericAPI(@Path("actionName") actionName:String,  @Body encbody: IntellifinPurchaseRequest): Response<IntellifinNibssResponse?>

    @POST("{actionName}")
    suspend fun genericAPI(@Path("actionName") actionName:String,  @Body encbody: NibssRequeryRequest): Response<NibssRequeryResponse?>

    @POST("{actionName}")
    suspend fun genericAPISringBody(@Path("actionName") actionName:String,  @Body encbody: IntellifinPurchaseRequest): Response<ResponseBody?>



    @POST("{actionName}")
    suspend fun genericAPI(@Path("actionName") actionName:String,  @Body encbody: DownloadParameterModel): Response<NusDownloadParameter?>

    @POST("{actionName}")
    @Headers("Content-Type: application/json")
    suspend fun genericAPI(@Path("actionName") actionName:String,  @Body encbody: String): Response<ResponseBody?>

    companion object {
        var retrofitService: RequeryService? = null
        val timeout: Long = 80
        fun getInstance(context: Context, baseUrl:String? = "http://nibssepms.intellifin.com.ng/nibss/api/", mflag:Boolean = false) : RequeryService {
            if (retrofitService == null) {
                val okHttpClient = OkHttpClient.Builder()
                    .connectTimeout(timeout, TimeUnit.SECONDS)
                    .writeTimeout(timeout, TimeUnit.SECONDS)
                    .readTimeout(timeout, TimeUnit.SECONDS).addInterceptor(NetworkConnectionInterceptor(context))
                    .build()
                val retrofit = Retrofit.Builder()
                    .baseUrl(baseUrl)
                    /*val mm = "yes"*/
                    /*.baseUrl("http://192.168.10.16/SettlementAPIWithDI/Wrequery/")*/
                    .addConverterFactory(ScalarsConverterFactory.create())
                    .addConverterFactory(GsonConverterFactory.create()).client(okHttpClient)
                    .build()
                retrofitService = retrofit.create(RequeryService::class.java)
            }else if (mflag == true)
            {
                val okHttpClient = OkHttpClient.Builder()
                    .connectTimeout(timeout, TimeUnit.SECONDS)
                    .writeTimeout(timeout, TimeUnit.SECONDS)
                    .readTimeout(timeout, TimeUnit.SECONDS).addInterceptor(NetworkConnectionInterceptor(context))
                    .build()

                val retrofit = Retrofit.Builder()
                    .baseUrl(baseUrl)
                    /*val mm = "yes"*/
                    /*.baseUrl("http://192.168.10.16/SettlementAPIWithDI/Wrequery/")*/
                    .addConverterFactory(ScalarsConverterFactory.create())
                    .addConverterFactory(GsonConverterFactory.create()).client(okHttpClient)
                    .build()
                retrofitService = retrofit.create(RequeryService::class.java)
            }
            return retrofitService!!
        }

    }

}