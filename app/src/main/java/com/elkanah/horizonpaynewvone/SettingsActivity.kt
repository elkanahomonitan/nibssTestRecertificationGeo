package com.elkanah.horizonpaynewvone

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaynewvone.databinding.ActivityPurchaseBinding
import com.elkanah.horizonpaynewvone.databinding.ActivitySettingsBinding
import com.elkanah.horizonpaynewvone.etlutil.CustomProgressDialog
import com.elkanah.horizonpaynewvone.etlutil.ETLPerform
import com.elkanah.horizonpaynewvone.factory.SelectAccountFactory
import com.elkanah.horizonpaynewvone.models.WPConvars
import com.elkanah.horizonpaynewvone.models.WebSocketMessage
import com.elkanah.horizonpaynewvone.repository.DashboardRepository
import com.elkanah.horizonpaynewvone.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaynewvone.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson
import com.mecofinder.socketapp.MessageViewModel
import com.mecofinder.socketapp.MyWebSocketClient
import com.mecofinder.socketapp.WebSocketManager

class SettingsActivity : AppCompatActivity() {
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivitySettingsBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""

    private val messageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.yourapp.MESSAGE_RECEIVED") {
                val extraMessage = intent.getStringExtra("amount")

                if(!repoMaster.isNumericOrDouble(extraMessage!!)){
                    showMsg(extraMessage)
                    updateUIConnectionStatus()
                }else{
                    updateUIConnectionStatus()
                }

            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        biding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(SelectAccountViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmSettings = posViewModel
        biding.lifecycleOwner = this

        initialisedActions()

        val intentFilter = IntentFilter("com.yourapp.MESSAGE_RECEIVED")
        registerReceiver(messageReceiver, intentFilter)


    }

    private fun initialisedActions() {
        val versionCode = repoMaster.getAppVersionCode(this) // 'this' is the context of your application
        biding.appVersion.text = "Version $versionCode"
        updateUIConnectionStatus()
        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG -> stopProgressDilogAndDisplayMessage(it.flagCode, it.textMessage)
                //is VMEvent.SHOW_RECEIPT -> showReceiptDialog(it.history)
                else -> {}
            }
        })
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {}
            2 -> {finish()}
            3 -> {reConnect()}
            4 -> {
                val intent = Intent(this, TransactionHistoryActivity::class.java)
                startActivity(intent)
            }
            else -> {}
        }
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }
    private fun stopProgressDilogAndDisplayMessage(flagCode: Int?, textMessage: String?) {
        if (progressDialog != null)  progressDialog.stop()
        if (textMessage != null) {
            when(flagCode){
                //WPConvars.bluetooth_response_code -> displayBluetoothDevicePaired(textMessage)
                else -> { ShowMessage(textMessage) }
            }
        }
    }
    private fun ShowMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun reConnect(){

        val alertDialogBuilder = AlertDialog.Builder(this)
        alertDialogBuilder.setMessage("Do you want to reconnect?")
        alertDialogBuilder.setPositiveButton("Yes") { dialog, which ->
            dialog.dismiss()
            val webSocketManager = WebSocketManager.getInstance()
            webSocketManager.reconnectWebSocket()
            ShowMessage("Reconnecting...")
        }
        alertDialogBuilder.setNegativeButton("No") { dialog, which ->

            dialog.dismiss()
        }

        val alertDialog = alertDialogBuilder.create()
        alertDialog.show()

    }

    private fun updateUIConnectionStatus() {
        val sharedPref = this.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
        val retrievedValue = sharedPref.getBoolean(WPConvars.socket_status_status, false)
        val retrievedValueSN = sharedPref.getString(WPConvars.device_serial, "0")
        println("updateUIConnectionStatus: $retrievedValue")
        val networkStatus = repoMaster.sharedPreferencesManager.getString(WPConvars.network_status)
        val networkType = repoMaster.sharedPreferencesManager.getString(WPConvars.network_type)
            biding.networkStatus.text = networkStatus; biding.networkType.text = networkType
        val connectionStatusTextView = biding.connectionStatus
        val pingStatusTextView = biding.pingStatus
        val deviceSerialTextView = biding.deviceSerial

        if (retrievedValue) {
            connectionStatusTextView.text = "Active"
            pingStatusTextView.text = "Processing"
            connectionStatusTextView.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
        } else {
            connectionStatusTextView.text = "Not-Active"
            pingStatusTextView.text = "Paused"
            connectionStatusTextView.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
        }
        if(!retrievedValueSN.isNullOrBlank()){
            deviceSerialTextView.text = retrievedValueSN
        }
    }

    fun showMsg(msg:String){
        showSnack(biding.llPdfMain, msg)
    }


    fun showSnack(view: View, msg: String) {
        val duration = Snackbar.LENGTH_SHORT
        Snackbar.make(view, msg, duration).show()
    }


}