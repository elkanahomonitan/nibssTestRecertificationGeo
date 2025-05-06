package com.elkanah.horizonpaywiderpay.services

import android.content.Context
import com.elkanah.horizonpaywiderpay.etlutil.NetworkConnectionInterceptor
import com.elkanah.horizonpaywiderpay.models.*
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.PATCH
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

    @PATCH("{actionName}")
    @Headers("Content-Type: application/json")
    suspend fun genericFirestoreAPI(@Path("actionName") actionName:String,  @Body data: RequestBody): Response<ResponseBody?>

    companion object {
        var retrofitService: RequeryService? = null
        val timeout: Long = 80
        fun getInstance(context: Context, baseUrl:String? = "http://nibssepms.intellifin.com.ng/nibss/api/", mflag:Boolean = false) : RequeryService {
            if (retrofitService == null) {
                val okHttpClient = OkHttpClient.Builder()
                    .connectTimeout(timeout, TimeUnit.SECONDS)
                    .writeTimeout(timeout, TimeUnit.SECONDS)
                    .readTimeout(timeout, TimeUnit.SECONDS)
                    .addInterceptor(NetworkConnectionInterceptor(context))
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

                val okHttpClientBuilder = OkHttpClient.Builder()
                    .connectTimeout(timeout, TimeUnit.SECONDS)
                    .writeTimeout(timeout, TimeUnit.SECONDS)
                    .readTimeout(timeout, TimeUnit.SECONDS)
                    .addInterceptor(NetworkConnectionInterceptor(context))

                if (baseUrl?.contains("firestore", ignoreCase = true) == true) {
                    okHttpClientBuilder.addInterceptor { chain ->
                        val originalRequest = chain.request()
                        val requestBuilder = originalRequest.newBuilder()
                            .header("Authorization", "Bearer ya29.c.c0ASRK0GYLIqL3_MhTUb4v2PrCaFS02ECpkMg--5pensrcdLkOkqir4CEJ7aDtJdofpf3kmU_z0u4qDIpkibmCQlFMQrif6kxVInMzTxnDChZpoVECfC_w52UgZNwZgZkli0FZ2LMSNvnRRiS3Zm40m3PXYbapQMMoiEBKU2KZwQ7vZHen8lm7z0lKDeoj62MsFXMEE4U7CFidg4wkpKUdZT0ULkHekLVtSSITPRPHgPL2o7e61ZhsENCo8WDXcMHZj78JxF2GAzxcQialAkBFmrOdbZklDfOBOQ3rVRnuP1r5FEQhb0SS_10M7I2rzjhwpTn0acy1FR0-E3bqFkjzNCuDyPY6JigANyb3NZup8uSsKlC1TKEVt9cH384Kt9rS6jsvtnxgR2wjoYyhzV8W2R9ak13QtqhvZbJ_5OqpI6gRe_S-dmwyyR5WSk09oaSa9tIVt7nFh117ao-4uI59rm9d7oZR0xFp-yUfBj9s49rU0QiQXJq4Z7zj0QbIxWmzar340Qzjtc0WVIpj3r3O9to9x-YeMsQfejvdfZ8_7dXzsl-BIjcp-u0-SoXYaO9Sn79igVha3yQ87R5B4mrUUk1oxZsh-Xb7suVvJn6VQsl8R1U212eeOIfjoWUu7jZhVXQQ7z0xodVgZUabmIX56ttxMv0eRsUFoiJhQgwFiam_mY8ziFVmeS713xaO4Q6MZOO-QZJ00B0lWUrYIU4i80qlmVVpSqMSa9hV1IQUUa5iyfrjYd0wySVo1vu3cOQdqRJzWkw1azWU_zu5frqcMoudxxjeJt9iavjMB0W9U_IUxm5bc5Ya-1gmgeo3YkRZynOReRhcFniRBl0OlkSg5X_SMzUe0zvu0Op6BWwj5luRixeBgeU82IjFs2M6IXRgy_uBjoupzeb7IU3_n6jVgsQ0vQRcSoudQrXi_eo7rSvaZu7Ol1_0ldRj00tXYvo9dysXIlzvob70F7snXpIyqgf2kjxm_2siYv_hX1v3snbQ7duS9xxaOJJ")
                            //.header("Content-Type", "application/json")
                        .build()
                        chain.proceed(requestBuilder)
                    }
                }

                val okHttpClient = okHttpClientBuilder.build()

                val retrofit = Retrofit.Builder()
                    .baseUrl(baseUrl!!)
                    /*val mm = "yes"*/
                    /*.baseUrl("http://192.168.10.16/SettlementAPIWithDI/Wrequery/")*/
                    .addConverterFactory(ScalarsConverterFactory.create())
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(okHttpClient)
                    .build()

                retrofitService = retrofit.create(RequeryService::class.java)

            }
            return retrofitService!!
        }

    }

}