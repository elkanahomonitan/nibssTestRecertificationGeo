package com.elkanah.horizonpaywiderpay


import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.airbnb.lottie.LottieAnimationView
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class InternetCheckActivity : AppCompatActivity() {

    private lateinit var connectionTypeText: TextView
    private lateinit var ip1Status: ImageView
    private lateinit var ip2Status: ImageView
    private lateinit var ip3Status: ImageView
    private lateinit var statusMessage: TextView
    private lateinit var retryButton: AppCompatButton
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var aniView: LottieAnimationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_internet_check)

        // Initialize UI elements
        connectionTypeText = findViewById(R.id.connectionTypeText)
        ip1Status = findViewById(R.id.ip1Status)
        ip2Status = findViewById(R.id.ip2Status)
        ip3Status = findViewById(R.id.ip3Status)
        statusMessage = findViewById(R.id.statusMessage)
        retryButton = findViewById(R.id.retryButton)
        aniView = findViewById(R.id.animationView)

        // Set retry button click listener
        retryButton.setOnClickListener {
            checkInternetConnection()
        }

        // Start the check
        checkInternetConnection()
    }

    private fun checkInternetConnection() {
        // Reset UI and start loading animations
        connectionTypeText.text = "Checking..."
        setLoadingGif(ip1Status)
        setLoadingGif(ip2Status)
        setLoadingGif(ip3Status)
        statusMessage.text = "Checking Internet..."
        retryButton.isEnabled = false
        aniView.visibility = View.VISIBLE

        // Check connection type
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkCapabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        val connectionType = when {
            networkCapabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            networkCapabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Mobile Data"
            else -> "No Connection"
        }
        connectionTypeText.text = connectionType

        // If no connection, update UI and return
        if (connectionType == "No Connection") {
            updateUI(false, false, false)
            return
        }

        // Check connectivity to URLs in background thread
        Thread {
            val url1Reachable = checkUrl("https://www.google.com")
            handler.post {
                updateStatus(ip1Status, url1Reachable)
            }

            val url2Reachable = checkUrl("https://cloudflare-dns.com") // Replaced 1.1.1.1 with Cloudflare domain
            handler.post {
                updateStatus(ip2Status, url2Reachable)
            }

            val url3Reachable = checkUrl("https://elkanahtech.com")
            handler.post {
                updateStatus(ip3Status, url3Reachable)
                updateUI(url1Reachable, url2Reachable, url3Reachable)
            }
        }.start()
    }

    private fun setLoadingGif(imageView: ImageView) {
        imageView.setImageResource(R.drawable.loading_gif) // Ensure you have this drawable
    }

    private fun updateStatus(imageView: ImageView, isSuccess: Boolean) {
        imageView.setImageResource(if (isSuccess) R.drawable.ic_check else R.drawable.ic_error)
    }

    private fun checkUrl(urlString: String): Boolean {
        return try {
            val url = URL(urlString)
            (url.openConnection() as HttpURLConnection).run {
                connectTimeout = 3000
                readTimeout = 3000
                requestMethod = "GET"  // Changed from HEAD to GET for better compatibility
                connect()
                val isSuccess = responseCode in 200..299
                disconnect()
                isSuccess
            }
        } catch (e: IOException) {
            println("Failed to connect to $urlString: ${e.message}")
            false
        } catch (e: Exception) {
            println("Unexpected error for $urlString: ${e.message}")
            false
        }
    }



    private fun updateUI(url1Reachable: Boolean, url2Reachable: Boolean, url3Reachable: Boolean) {
        val status = when {
            url1Reachable && url2Reachable && url3Reachable -> "Excellent"
            url1Reachable || url2Reachable || url3Reachable -> "Fair"
            else -> "Poor"
        }

        statusMessage.text = "Internet Status is $status"
        statusMessage.setTextColor(
            when (status) {
                "Excellent" -> getColor(R.color.green)
                "Fair" -> getColor(R.color.orange)
                else -> getColor(R.color.red)
            }
        )

        retryButton.isEnabled = true
        aniView.visibility = View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}
