package com.elkanah.horizonpayintellifin

import android.content.*
import android.os.Bundle
import android.os.RemoteException
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpayintellifin.databinding.ActivitySettingsBinding
import com.elkanah.horizonpayintellifin.etlutil.CustomProgressDialog
import com.elkanah.horizonpayintellifin.factory.SelectAccountFactory
import com.elkanah.horizonpayintellifin.models.WPConvars
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.services.BroadcastReceiverManager
import com.elkanah.horizonpayintellifin.services.WebSocketManager
import com.elkanah.horizonpayintellifin.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.snackbar.Snackbar
import com.horizonpay.smartpossdk.data.SysConst.DeviceInfo
import com.horizonpay.utils.ToastUtils

class SettingsActivity : AppCompatActivity() {
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivitySettingsBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""
    private lateinit var sharedPrefC: SharedPreferences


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

        sharedPrefC = this.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)

        initialisedActions()


    }

    private fun initialisedActions() {
        posViewModel.displayDefaultProcessor()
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
            5 -> {
                var page_title = "" ;
                if(!activityName.isNullOrBlank() && activityName == "0"){page_title = "Setup Host Details";}
                else{page_title = "Setup Merchant Details";}
                val intent = Intent(this, SetupProfileActivity::class.java)
                intent.putExtra("page_title", page_title)
                intent.putExtra("page_flag", activityName)
                startActivity(intent)
            }
            6 -> {
                val intent = Intent(this, DownloadParameterActivity::class.java)
                startActivity(intent)
            }
            7 -> {
                val intent = Intent(this, DeviceInfoActivity::class.java)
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





    fun showMsg(msg:String){
        showSnack(biding.resetPasswordMain, msg)
    }


    fun showSnack(view: View, msg: String) {
        val duration = Snackbar.LENGTH_SHORT
        Snackbar.make(view, msg, duration).show()
    }

    private fun showAlert(title:String,msg: String) {
        val alertDialogBuilder = AlertDialog.Builder(this)

        alertDialogBuilder.setTitle(title)
        alertDialogBuilder.setMessage(msg)
        alertDialogBuilder.setCancelable(false)

        alertDialogBuilder.setPositiveButton("OK") { dialog, which ->
            // Handle the "OK" button click
            // You can perform some action here

        }

        val alertDialog = alertDialogBuilder.create()
        alertDialog.show()
    }


    protected fun showResult(textView: TextView, text: String) {
        runOnUiThread {
            textView.append(
                """
            $text
 
            """.trimIndent()
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}