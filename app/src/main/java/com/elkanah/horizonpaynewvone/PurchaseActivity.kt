package com.elkanah.horizonpaynewvone

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaynewvone.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaynewvone.databinding.ActivityPurchaseBinding
import com.elkanah.horizonpaynewvone.etlutil.CustomProgressDialog
import com.elkanah.horizonpaynewvone.factory.SelectAccountFactory
import com.elkanah.horizonpaynewvone.modalsheet.OkDialog
import com.elkanah.horizonpaynewvone.models.*
import com.elkanah.horizonpaynewvone.repository.DashboardRepository
import com.elkanah.horizonpaynewvone.services.BroadcastReceiverManager
import com.elkanah.horizonpaynewvone.services.MyForegroundService
import com.elkanah.horizonpaynewvone.services.MyWebSocketClient
import com.elkanah.horizonpaynewvone.services.WebSocketManager
import com.elkanah.horizonpaynewvone.viewmodels.MessageViewModel
import com.elkanah.horizonpaynewvone.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaynewvone.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson


class PurchaseActivity : AppCompatActivity() {
    //My Comment 234
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivityPurchaseBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private lateinit var textView: TextView
    private lateinit var banks: List<Banks_entity>

    private val progressDialog by lazy { CustomProgressDialog(this) }

    private lateinit var webSocketClient: MyWebSocketClient
    private var AL: ArrayList<HashMap<String, Any>> = ArrayList()
    private lateinit var messageViewModel: MessageViewModel
    private var msg: String = ""
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var sharedPref: SharedPreferences
    /*
    private val messageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.yourapp.MESSAGE_RECEIVED") {
                mediaPlayer = MediaPlayer.create(context, R.raw.click_sound)

                // Launch the activity when a message is received
                val extraMessage = intent.getStringExtra("amount")
                updateUIWithMessage(extraMessage!!)

                val packageName = context?.packageName
                val activityManager = context?.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

                // Check if the target activity is already in the foreground
                val tasks = activityManager.appTasks
                for (task in tasks) {
                    val taskInfo = task.taskInfo
                    if (taskInfo.baseActivity?.packageName == packageName &&
                        taskInfo.baseActivity?.className == PurchaseActivity::class.java.name
                    ) {
                        // The target activity is already running, do nothing
                        //updateUIWithMessage(extraMessage ?: "0")
                        return
                    }
                }

                val targetActivityClass = if (extraMessage == "137137137") {
                    SettingsActivity::class.java
                } else {
                    PurchaseActivity::class.java
                }

                // If not in the foreground, start the target activity
                val intent = Intent(context, targetActivityClass)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK

                // Put the message as an extra in the intent
                intent.putExtra("amount", extraMessage ?: "0")
                if(repoMaster.isNumericOrDouble(extraMessage)){
                    context?.startActivity(intent)
                }

            }
        }
    }

     */

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //setContentView(R.layout.activity_purchase)

        biding = ActivityPurchaseBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(SelectAccountViewModel::class.java)

        ///textView = biding.fragmentOne.mainAmount
        biding.vmSelectAccount = posViewModel
        biding.lifecycleOwner = this

        sharedPref = this.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)

        val amount = intent.getStringExtra("amount")
        if (amount != null) {
            //posViewModel.setAmount("200", "63463646346364")
            updateUIWithMessage(amount)
        }else{
            //I alway change this section inorder to test
             //posViewModel.setAmount("2", "63463646346364")
             updateUIWithMessage("0")
        }


       messageViewModel = ViewModelProvider(this).get(MessageViewModel::class.java)
        messageViewModel.messageLiveData.observe(this, Observer { message ->
           updateUIWithMessage(message)
        })

        initialisedActions()

        mediaPlayer = MediaPlayer.create(this, R.raw.click_sound)
        if (mediaPlayer?.isPlaying == true) {
            //mediaPlayer?.stop() //mediaPlayer?.prepare()
        }else{ //mediaPlayer?.start()
        }

        if (!isServiceRunning(MyForegroundService::class.java)) {
            val serviceIntent = Intent(this, MyForegroundService::class.java)
            serviceIntent.putExtra("message", msg)
            startService(serviceIntent)
        }

    }

    private fun initialisedActions() {
        val versionCode = repoMaster.getAppVersionCode(this) // 'this' is the context of your application
        biding.fragmentTwo.appVersion.setText("Version $versionCode")
        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG -> stopProgressDilogAndDisplayMessage(it.flagCode, it.textMessage)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE -> stopProgressDilogAndDisplayReceipt(it.flagCode, it.response)
                //is VMEvent.SHOW_RECEIPT -> showReceiptDialog(it.history)
                else -> {}
            }
        })
    }

    private fun showMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {
                val intent = Intent(this, SettingsActivity::class.java)
                //intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
            }
            2 -> {}
            else -> {}
        }
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message); BroadcastReceiverManager.setIsProcessing(true)}
            0 -> {progressDialog.stop(); BroadcastReceiverManager.setIsProcessing(false)}
            else -> {}
        }
    }
    private fun stopProgressDilogAndDisplayMessage(flagCode: Int?, textMessage: String?) {
        if (progressDialog != null){progressDialog.stop()}
        BroadcastReceiverManager.setIsProcessing(false)
        if (textMessage != null) {
            val amt = sharedPref.getString(WPConvars.previous_amount, "0")
            val payref = sharedPref.getString(WPConvars.payment_ref, "0")
            val failedResponse = POSTransactionResponse()
            failedResponse.accountType = "00"
            failedResponse.responseCode = "X01"
            failedResponse.responseDescription = textMessage
            failedResponse.rrn = "000000000000"
            failedResponse.amount = amt
            failedResponse.transRef = payref
            sendToWeb(failedResponse, textMessage,false)
            showMessage(textMessage)
            showDialog(textMessage)
            updateUIWithMessage("0")
            /*when(flagCode){
                //WPConvars.bluetooth_response_code -> displayBluetoothDevicePaired(textMessage)
                else -> { ShowMessage(textMessage) }
            }*/
        }
    }

    private fun stopProgressDilogAndDisplayReceipt(flagCode: Int?, response: POSTransactionResponse) {
        try{
            if (progressDialog != null){progressDialog.stop()}
            BroadcastReceiverManager.setIsProcessing(false)
            if(response.amount.isNullOrBlank()) response.amount = "0"
            if (progressDialog != null)  progressDialog.stop()
            if(response.amount.isNullOrBlank()) response.amount = "0"
            if(!response.responseDescription.isNullOrBlank() && !response.amount.isNullOrBlank() && !response.rrn.isNullOrBlank()){
                runOnUiThread {
                    //showMessage(response.responseDescription!!)

                    //send to web
                    sendToWeb(response, "",true)
                    updateUIWithMessage("0")
                    repoMaster.sharedPreferencesManager.saveString(WPConvars.previous_amount, "0")
                    var intent = Intent(this, PaymentReceiptActivity::class.java)
                    intent.putExtra(WPConvars.receipt, response)
                    startActivity(intent)
                }

                /*
                var intent = Intent(this, PaymentReceiptActivity::class.java)
                intent.putExtra(WPConvars.receipt, response)
                //intent.putExtra(WPConvars.pos_Interface_title, "com.elkanahtech.ewallet.ui.TransferActivity")
                startActivity(intent)
                 */
            }else{
                val amt = sharedPref.getString(WPConvars.previous_amount, "0")
                val payref = sharedPref.getString(WPConvars.payment_ref, "0")
                val textMessage = response.responseDescription
                val failedResponse = POSTransactionResponse()
                failedResponse.accountType = "00"
                failedResponse.responseCode = response.responseCode
                failedResponse.responseDescription = response.responseDescription
                failedResponse.rrn = "000000000000"
                failedResponse.amount = amt
                failedResponse.transRef = payref
                sendToWeb(failedResponse, textMessage!!,false)
                showMessage(textMessage!!)
                showDialog(textMessage!!)
                updateUIWithMessage("0")
                showSnack(biding.mainme, textMessage)
            }
        }catch (ex:Exception){}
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
        mediaPlayer?.release()
        super.onDestroy()
        //Unregister the BroadcastReceiver when the activity is destroyed
        //unregisterReceiver(messageReceiver)
    }

    fun showSnack(view: View, msg: String) {
        val duration = Snackbar.LENGTH_SHORT
        Snackbar.make(view, msg, duration).show()
    }

    private fun updateUIWithMessage(message: String) {
      if (repoMaster.isNumericOrDouble(message)) {
          val paymentRef = sharedPref.getString(WPConvars.payment_ref, "0")
            posViewModel.setAmount(message,paymentRef)
          //println("updateUIWithMessage Setting amount ${message + "--" + paymentRef}")
        } else {
            showSnack(biding.mainme, message)
        }
    }

    private fun showDialog(msg:String) {

        try{
            val alert = OkDialog()
            val boxImage = R.drawable.failed_trx
            val title = "Information"
            alert.showDialog(this,boxImage, msg, title, object :
                DialogOkBoxCallBackInterface {
                override fun onOkClick() {
                    //showDashboard(activityName)
                }

            })
            progressDialog.stop()
        }catch (ex:Exception){}

    }

    private fun sendToWeb(response: POSTransactionResponse?, msg:String, flag:Boolean){
        val webSocketManager = WebSocketManager.getInstance()
        //Send to web
        if(webSocketManager.isWebSocketConnected()){

                val deviceSN = repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.device_serial,"")
                val jsonMsgData= Gson().toJson(response)
                val webSocketMessage = WebSocketMessage("join", deviceSN, jsonMsgData)
                val jsonMessage = Gson().toJson(webSocketMessage)
                webSocketManager.sendMessage(jsonMessage)

        }else{showSnack(biding.mainme, "Not connected to server.") }
    }

    private fun runOnUiThread(action: () -> Unit) {
        Handler(Looper.getMainLooper()).post(action)
    }

    var doubleBackToExitPressedOnce = false
    override fun onBackPressed() {
        if (doubleBackToExitPressedOnce) {
            //super.onBackPressed();
            moveTaskToBack(true)
            //return;
        }
        doubleBackToExitPressedOnce = true
        showMessage("Please click BACK again to exit")
        Handler(Looper.getMainLooper()).postDelayed({ doubleBackToExitPressedOnce = false }, 2000)
    }


}