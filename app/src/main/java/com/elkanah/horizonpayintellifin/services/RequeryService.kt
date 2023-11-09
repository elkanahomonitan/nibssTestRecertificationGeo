package com.elkanah.horizonpayintellifin.services

import android.content.Context
import com.elkanah.horizonpayintellifin.etlutil.NetworkConnectionInterceptor
import com.elkanah.horizonpayintellifin.models.DownloadParameterModel
import com.elkanah.horizonpayintellifin.models.NusDownloadParameter
import com.elkanah.horizonpayintellifin.models.POSParameterRequery
import com.elkanah.horizonpayintellifin.models.POSTransactionResponse
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface RequeryService {


    @POST("RequeryByClientRef")
    suspend fun RequeryByClientRef(@Body encbody: POSParameterRequery): Response<POSTransactionResponse?>

    @POST("prep_nus")
    suspend fun NissNUSSDownload(@Body encbody: DownloadParameterModel): Response<NusDownloadParameter?>

    @POST("prep_povas")
    suspend fun NissPovasDownload(@Body encbody: DownloadParameterModel): Response<NusDownloadParameter?>





    companion object {
        var retrofitService: RequeryService? = null
        fun getInstance(context: Context) : RequeryService {
            if (retrofitService == null) {
                val okHttpClient = OkHttpClient.Builder()
                    .connectTimeout(20, TimeUnit.SECONDS)
                    .writeTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(45, TimeUnit.SECONDS).addInterceptor(NetworkConnectionInterceptor(context))
                    .build()

                val retrofit = Retrofit.Builder()
                    .baseUrl("http://nibssepms.intellifin.com.ng/nibss/api/")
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