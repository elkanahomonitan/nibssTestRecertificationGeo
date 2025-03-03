package com.elkanah.horizonpaywiderpay.etlutil

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

class NetworkConnectionInterceptor(context: Context) : Interceptor {

    private val applicationContext = context.applicationContext

    override fun intercept(chain: Interceptor.Chain): Response {
        if (!isConnectionOn()) {
            throw NoConnectivityException("Internet adapter has been disbaled/Flight mode")
        }
        // Check the endpoint reachability asynchronously
        /*val isReachable = runBlocking {
            withContext(Dispatchers.IO) { isEndpointReachable() }
        }

        if (!isReachable) {
            throw NoConnectivityException("Internet is not available")
        }*/
        return chain.proceed(chain.request())
    }
    private fun isEndpointReachable(): Boolean {
        return try {
            val url = URL("https://www.google.com")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 2000  // 3 seconds timeout for quick response
            connection.connect()

            // Return true if we get an HTTP 200 response code from Google
            connection.responseCode == 200
        } catch (e: IOException) {
            Log.e("NetworkInterceptor", "Cannot reach Google", e)
            false
        }
    }

    private fun isConnectionOn(): Boolean {
        val connectivityManager =   applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            @Suppress("DEPRECATION")
            val netInfo = connectivityManager.activeNetworkInfo
            if (netInfo != null) {
                @Suppress("DEPRECATION")
                return (netInfo.isConnectedOrConnecting && (netInfo.type == ConnectivityManager.TYPE_WIFI || netInfo.type == ConnectivityManager.TYPE_MOBILE))
            }
        } else {
            val network = connectivityManager.activeNetwork
            if (network != null) {
                val networkCapabilities = connectivityManager.getNetworkCapabilities(network)
                if (networkCapabilities != null) {
                    return (networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) || networkCapabilities.hasTransport(
                        NetworkCapabilities.TRANSPORT_WIFI
                    ))
                }
            }
        }
        return false
    }
}