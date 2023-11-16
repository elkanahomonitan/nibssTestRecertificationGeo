package com.elkanah.horizonpayintellifin

import android.content.Intent
import android.opengl.Visibility
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpayintellifin.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpayintellifin.databinding.ActivityHomeBinding
import com.elkanah.horizonpayintellifin.databinding.ActivitySetupProfileBinding
import com.elkanah.horizonpayintellifin.etlutil.CustomProgressDialog
import com.elkanah.horizonpayintellifin.factory.SelectAccountFactory
import com.elkanah.horizonpayintellifin.modalsheet.OkDialog
import com.elkanah.horizonpayintellifin.models.POSTransactionResponse
import com.elkanah.horizonpayintellifin.models.WPConvars
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.services.BroadcastReceiverManager
import com.elkanah.horizonpayintellifin.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent

class SetupProfileActivity : AppCompatActivity() {
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivitySetupProfileBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private lateinit var textView: TextView

    private val progressDialog by lazy { CustomProgressDialog(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivitySetupProfileBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(
            SelectAccountViewModel::class.java)

        biding.vmProfile = posViewModel
        biding.lifecycleOwner = this
        initialisedActions()

        val pageTitle = intent.getStringExtra("page_title")
        val pageFlag = intent.getStringExtra("page_flag")
        if(!pageTitle.isNullOrBlank())  supportActionBar?.title = pageTitle

        if(!pageFlag.isNullOrBlank() && pageFlag == "1"){
            biding.hostView.visibility = View.GONE
            biding.merchantView.visibility = View.VISIBLE
            posViewModel.isMerchantViewVisible = true
        }else{biding.hostView.visibility = View.VISIBLE
            biding.merchantView.visibility = View.GONE
            posViewModel.isMerchantViewVisible = false}

    }

    private fun initialisedActions() {
        posViewModel.iniDisplay()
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
            2 -> {showDialog(activityName!!)}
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
    }
    private fun stopProgressDilogAndDisplayReceipt(flagCode: Int?, response: POSTransactionResponse) {
        if (progressDialog != null){
            progressDialog.stop()
        }
    }

    private fun showDialog(msg:String) {

        try{
            val alert = OkDialog()
            val boxImage = R.drawable.success_icon
            val title = "Information"
            val titleColor = R.color.green
            alert.showDialog(this,boxImage, msg, title,"OK",titleColor, object :
                DialogOkBoxCallBackInterface {
                override fun onOkClick() {
                    //showDashboard(activityName)
                }

            })

        }catch (ex:Exception){}

    }
}



