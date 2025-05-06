package com.elkanah.horizonpaywiderpay

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.Dialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import android.provider.Settings
import android.util.Log
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivityLoginBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.SmoothTextTransitionHelper
import com.elkanah.horizonpaywiderpay.etlutil.TextAnimationHelper
import com.elkanah.horizonpaywiderpay.factory.LoginFactory
import com.elkanah.horizonpaywiderpay.modalsheet.ChangeDeviceDialog
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog
import com.elkanah.horizonpaywiderpay.models.Stores
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.LoginRepository
import com.elkanah.horizonpaywiderpay.services.MyForegroundService
import com.elkanah.horizonpaywiderpay.viewmodels.LoginViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.horizonpay.smartpossdk.aidl.printer.IAidlPrinter
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.*

class LoginActivity : AppCompatActivity() {
    private lateinit var loginViewModel: LoginViewModel
    private lateinit var biding: ActivityLoginBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var oFlag:Boolean = false
    private var dialog: Dialog? = null
    var printer: IAidlPrinter? = null
    private var msg: String = ""
    private lateinit var textAnimationHelper: TextAnimationHelper
    private lateinit var smoothTextTransitionHelper: SmoothTextTransitionHelper

    private val projectId = "widerpayhorizonpay"
    private val collectionName = "widerpayinv"

    private val client = OkHttpClient()
    private val gson = Gson()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            ///Toast.makeText(this, "Notifications permission granted", Toast.LENGTH_SHORT).show()
        } else {
            //Toast.makeText(this, "Widerpay can't post notifications without NOTIFICATIONS permission", Toast.LENGTH_LONG).show()
        }
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == "logout") { }
            if (intent.action == "logout_one") { }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(biding.root)
        val repo = LoginRepository(this)
        loginViewModel = ViewModelProvider(this, LoginFactory(repo)).get(LoginViewModel::class.java)
        biding.vmLogin = loginViewModel
        biding.lifecycleOwner = this

        if (!isServiceRunning(MyForegroundService::class.java)) {
            //val serviceIntent = Intent(this, MyForegroundService::class.java)
            //serviceIntent.putExtra("message", msg)
            //startService(serviceIntent)
        }


        loginViewModel.timeOutFlag.value = false
        var timeoutFlag = intent.getIntExtra(WPConvars.timeout_flag, 0)
        if(!timeoutFlag.toString().isNullOrBlank() && timeoutFlag.toString() == "1") {loginViewModel.timeOutFlag.value = true;showTimeout(); toastMessage("Session timeout")}


        askNotificationPermission()

        initialisedActions()

        biding.textOne.setTextColor(Color.WHITE)

        val words = arrayOf("Widerpay Business", "Secure Payments", "Instant Transfer", "Seamless Pay")
        textAnimationHelper = TextAnimationHelper(biding.textOne, words, "Welcome To ")

        textAnimationHelper.startAnimation()

        biding.headerOne.setTextColor(Color.WHITE)

        val wordsHello = arrayOf("Hello Again!", "Ẹ káàbọ̀ lẹ́ẹ̀kan sí i!", "Sannu kuma!", "Nnoọ ọzọ!")
        smoothTextTransitionHelper = SmoothTextTransitionHelper(
            biding.headerOne,
            wordsHello,
            "",
            transitionDuration = 500, // Customize fade duration
            holdDuration = 1500 // Customize hold duration
        )

        smoothTextTransitionHelper.startAnimation()

        // Example: Add document
        //addDocument("delight_01", "20250401AFDH")
        /*
        val store = Stores(
            storeID = "1234570",
            storeName = "Delight Store 4",
            storeLocation = "Kwara, Tanke, Ilorin",
            ownerID = "delight",
        )

        val data: Map<String, Any> = gson.fromJson(
            gson.toJson(store),
            object : TypeToken<Map<String, Any>>() {}.type
        )

        addOrUpdateInventoryItem(
            docId = "storeID_delight_1234570",
            data = data
        )
         */




    }

    private fun initialisedActions() {
        try{
            val info: PackageInfo = this.packageManager.getPackageInfo(this.packageName, 0)
            biding.versionName.text = "version ${info.versionName}"
            FlatFile.prefs.push(WPConvars.user_timeout_flag, false)
            val mobile_mac = Settings.Secure.getString(contentResolver,Settings.Secure.ANDROID_ID)
            FlatFile.prefs.push(WPConvars.mobile_mac, mobile_mac)
            getCurrentDate()
            loginViewModel.viewModelEvent.observe(this){
                when(it)
                {
                    is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                    is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                    is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                    is VMEvent.ALERTDIALOG -> showAlertDialog(it.message, it.flag)
                    is VMEvent.ERRORTEXTVIEW -> showErrorToView(it.textViewName, it.textMessage);
                    else -> {}
                }
            }
        }catch (ex:Exception){ Log.i("widerpay_log_login", ex.toString())}
    }

    private fun addOrUpdateInventoryItem(docId: String, data: Map<String, Any>) {
        val url = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/widerpayinv/$docId"

        val fields = data.mapValues { mapOf("stringValue" to it.value) }
        val bodyMap = mapOf("fields" to fields)

        val jsonBody = gson.toJson(bodyMap)
        val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ya29.c.c0ASRK0GYXvEYhtw0ExNOPCLQPQ1Z_Uc2lW2aEC50pwJaQxi28ZreZNFm-0xI6iWhdP8Jc3offHFXEERr6GvYiIIL7VcFbR6ipjxYFNqJYv1FqSlcvMTT7vlpW07jSDPAWTMKVg71RT7JUATyAee56-oA6d7iFiI4VkKM9542Tc_6D6pFZroqbNi2ySbZgt4sbGFkMjA2RPuT4DvV71Q2S2aXCv3NjvbIaqfwCtk-ml9pN6oxGJoWzZLaRKtWTynCiqekalvN1xur3dtEadgNUT1GYDmvNkfrvXm-ec0E3jfrvAn8-AzTowUQB0PGXLY6OlRh8sJ2ycO_2OT4uvdph26lWWQvV1ZWGbj1G11AIVYNgxBM3Y8AKBu9RH385PwQy862Uf-zqFoW3fpmcURXpij5xJiqye1uM-5fgfFt4cIR7MO4ZeXYaBMzFZpWJny-46uhZrlVej-hhfIB3pJqUsIrXsir6fFzgeu8BQgBp7uUtQYr-iruYM5fy6j1-BXb45MVkktzhkn0uF77S3u18betuFhRt92giQOmWdiambk_aVqihu2fc9uixR_m7FdYMXxvX2poh-9SrhUkkI7kvM-37wSJm9O6cdFr5eMQk3R8OY13Ovu50Ohyb1iepehoc4ffosi2tp6-sb75yfMlVysS-mddyZQvi4ruXYUpBOt6qwd6ohgRvlqhxmRr04uh8u7awRW561MxsBdjq91B7agl60_26z1vkJUQq2VRR_Bz5VhlXYrjUYqt_5zbBi8ZiQWaap6jWm-ws9bBXvk2a24VjVzot3j8pQp42VYznJjQuWq1jzvFSk4smpMol0RbcgS3rhUXs3Roexlqq8MFfXgn6xnQ5hb-it4YFUVnb__dI5nJVX73-9p140JUrpzdY7-9-Jt-ec6lU732cdryQYFjiRU6481mUnUu8aMw82YmhM13yJy69imaRX-WjUp7wM57_j2W-b1rSqb30Zjpqwm66JSyyqqk1U1p-wWQz5eO8ihZpYxh6aaa")
            .patch(requestBody)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                e.printStackTrace()
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                println("Inventory Add/Update Response: $responseBody")
            }
        })
    }

    private fun addDocument(userID: String, data: String) {
        val url = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/$collectionName/$userID"

        val bodyMap = mapOf(
            "fields" to mapOf(
                "category_ref" to mapOf(
                    "stringValue" to data
                ),
                "category_name" to mapOf(
                    "stringValue" to "Swallow"
                )
            )
        )


        val jsonBody = gson.toJson(bodyMap)

        val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            //.addHeader("Authorization", "Bearer bc27d09ca36382932af49524e44eb036f44c07f0")
            .patch(requestBody)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                e.printStackTrace()
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                println("Add/Update Response: $responseBody")
            }
        })
    }

    private fun showErrorToView(textViewName: String?, textMessage: String?) {
        when(textViewName){
            "btnBiometric" -> disbaleBtnBiometric(textViewName, textMessage)
            else -> {}
        }
    }

    private fun disbaleBtnBiometric(textViewName: String, textMessage: String?) {
        when(textMessage){
            "enable" -> biding.fingerprintLogin.visibility = View.VISIBLE
            else -> biding.fingerprintLogin.visibility = View.GONE
        }
    }


    private fun showAlertDialog(message: String, flag: Int?) {
        var msg = message
        if(message.contains("This phone number does not exist")){
            msg = "Invalid username. Please try again."
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {
                FlatFile.prefs.push(WPConvars.user_timeout_flag, true)
                startActivity(Intent(this@LoginActivity,HomeActivity::class.java))
                progressDialog.stop()
                finish()

            }
            2 ->  {

            }
            3 -> resetPassword()
            4 -> changeDevice()
            5 -> {}
            6 ->{
                val intent = Intent(this, CheckUpdateActivity::class.java)
                startActivity(intent)
            }
            7 -> {
                val intent = Intent(this, InternetCheckActivity::class.java)
                startActivity(intent)
            }

        }
    }
    private fun  resetPassword(){

    }
    private fun changeDevice(){
        val alert = ChangeDeviceDialog()
        val message = "Are you sure you want to change to this device?"
        alert.showDialog(this as Activity?, message, object : DialogBoxCallBackInterface {
            override fun onCancelClcik() {

            }
            override fun onOkClick() {
                val resetPassword = Intent(this@LoginActivity,OtpActivity::class.java)
                resetPassword.putExtra(WPConvars.signup_reset_devicechange,2) //change Device 2 and change pin is  3 while 1 is Reset Password
                resetPassword.putExtra(WPConvars.phone_number_key,loginViewModel.userDetail.value?.username) //change Device
                startActivity(resetPassword)
                progressDialog.stop()
                finish()
            }
        })
        progressDialog.stop()
    }
    private fun showTimeout(){
      try{
          val alert = OkDialog()
          val boxImage = R.drawable.timeout_icon
          val titleColor = R.color.green
          val messageColor = R.color.black
          val message = "It seems you have been away for a while." ; val title = "Session Timeout"
          alert.showDialog(this,boxImage,  message,"", title,"Ok",titleColor, messageColor, object :
              DialogOkBoxCallBackInterface {
              override fun onOkClick() {
                  ////showDashboard(activityName)
              }

          })
          progressDialog.stop()
      }catch (ex:Exception){}
    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

/*    var doubleBackToExitPressedOnce = false

    override fun onBackPressed() {
        if (doubleBackToExitPressedOnce) {
            //super.onBackPressed();
            moveTaskToBack(true)
            //return;
        }
        doubleBackToExitPressedOnce = true
        toastMessage("Please click BACK again to exit")
        Handler(Looper.getMainLooper()).postDelayed({ doubleBackToExitPressedOnce = false }, 2000)
    }*/

    override fun onResume() {
        super.onResume()
        getCurrentDate()
    }

    override fun onStart() {
        super.onStart()
        getCurrentDate()
    }

    private fun getCurrentDate(){
        val currentDate = Calendar.getInstance().time
        //FlatFile.prefs.push(WPConvars.get_current_time, currentDate)
    }

    private fun askNotificationPermission() {
    try{
        // This is only necessary for API Level > 33 (TIRAMISU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // FCM SDK (and your app) can post notifications.
            } else {
                // Directly ask for the permission
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }catch(ex:Exception){}
    }

    var doubleBackToExitPressedOnce = false

    override fun onBackPressed() {
        if (doubleBackToExitPressedOnce) {
            //super.onBackPressed();
            moveTaskToBack(true)
            //return;
        }
        doubleBackToExitPressedOnce = true
        toastMessage("Please click BACK again to exit")
        Handler(Looper.getMainLooper()).postDelayed({ doubleBackToExitPressedOnce = false }, 2000)
    }

    private fun isServiceRunning(serviceClass: Class<*>): Boolean {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningServices = manager.getRunningServices(Integer.MAX_VALUE)
        for (service in runningServices) {
            if (serviceClass.name == service.service.className) {
                return true
            }
        }
        return false
    }

    override fun onDestroy() {
        super.onDestroy()
        textAnimationHelper.stopAnimation() // Clear all pending messages to prevent memory leaks
        smoothTextTransitionHelper.stopAnimation()
    }


}