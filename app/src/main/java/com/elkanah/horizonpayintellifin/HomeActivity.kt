package com.elkanah.horizonpayintellifin

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaPlayer
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpayintellifin.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpayintellifin.databinding.ActivityHomeBinding
import com.elkanah.horizonpayintellifin.databinding.ActivityPurchaseBinding
import com.elkanah.horizonpayintellifin.etlutil.CustomProgressDialog
import com.elkanah.horizonpayintellifin.factory.SelectAccountFactory
import com.elkanah.horizonpayintellifin.modalsheet.AdminLoginDialog
import com.elkanah.horizonpayintellifin.modalsheet.BottomSheetPrint
import com.elkanah.horizonpayintellifin.models.Banks_entity
import com.elkanah.horizonpayintellifin.models.WPConvars
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.services.BroadcastReceiverManager
import com.elkanah.horizonpayintellifin.services.MyWebSocketClient
import com.elkanah.horizonpayintellifin.viewmodels.MessageViewModel
import com.elkanah.horizonpayintellifin.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent

class HomeActivity : AppCompatActivity() {
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivityHomeBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private lateinit var textView: TextView

    private val progressDialog by lazy { CustomProgressDialog(this) }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(SelectAccountViewModel::class.java)


        biding.vmHome = posViewModel
        biding.lifecycleOwner = this

        initialisedActions()
    }

    private fun initialisedActions() {
        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)

                else -> {}
            }
        })
    }


    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {
                val intent = Intent(this, PosActivity::class.java)
                startActivity(intent)
            }
            2 -> {showSupportBottomSheet()}
            3 -> {showMessage("Feature coming soon")}
            4 -> {
                adminLogin()

            }
            5 -> {
                val intent = Intent(this, TransactionHistoryActivity::class.java)
                startActivity(intent)
            }
            else -> {}
        }
    }

    private fun adminLogin(){
        val alert = AdminLoginDialog(this)
        val message = "Enter administrator password then click login or close to dismiss."
        alert.showDialog(message, object : DialogBoxCallBackInterface {
            override fun onCancelClcik() {

            }
            override fun onOkClick() {
                var defaultPwd = WPConvars.admin_default_password
                val adminPwd = repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.admin_password,"")
                val enteredPassword = alert.getEnteredPassword()
                if(!enteredPassword.isNullOrBlank() && (enteredPassword == adminPwd || enteredPassword == defaultPwd)){
                    val intent = Intent(this@HomeActivity, SettingsActivity::class.java)
                    startActivity(intent)
                }else{
                    showMessage("Incorrect admin password")
                }

            }
        })
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message); BroadcastReceiverManager.setIsProcessing(true)}
            0 -> {progressDialog.stop(); BroadcastReceiverManager.setIsProcessing(false)}
            else -> {}
        }
    }
    private fun showMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showSupportBottomSheet() {
        val bottomSheet = BottomSheetPrint()
        bottomSheet.setCancelable(false)
        bottomSheet.show(supportFragmentManager,"ModalBottomSheet")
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