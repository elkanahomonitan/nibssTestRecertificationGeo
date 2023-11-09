package com.elkanah.horizonpayintellifin

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpayintellifin.databinding.ActivityDownloadParameterBinding
import com.elkanah.horizonpayintellifin.databinding.ActivityHomeBinding
import com.elkanah.horizonpayintellifin.etlutil.CustomProgressDialog
import com.elkanah.horizonpayintellifin.factory.SelectAccountFactory
import com.elkanah.horizonpayintellifin.models.POSTransactionResponse
import com.elkanah.horizonpayintellifin.models.WPConvars
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.services.BroadcastReceiverManager
import com.elkanah.horizonpayintellifin.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent

class DownloadParameterActivity : AppCompatActivity() {
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivityDownloadParameterBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private lateinit var textView: TextView

    private val progressDialog by lazy { CustomProgressDialog(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityDownloadParameterBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(SelectAccountViewModel::class.java)


        biding.vmDownload = posViewModel
        biding.lifecycleOwner = this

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
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE -> stopProgressDilogAndDisplayReceipt(it.flagCode, it.response)
                //is VMEvent.SHOW_RECEIPT -> showReceiptDialog(it.history)
                else -> {}
            }
        })
    }
    private fun stopProgressDilogAndDisplayMessage(flagCode: Int?, textMessage: String?) {
        when(flagCode){
            1 -> { progressDialog.start(textMessage!!)}
            0 -> {progressDialog.stop(); showMessage(textMessage!!) }
            else -> {}
        }
    }

    private fun stopProgressDilogAndDisplayReceipt(flagCode: Int?, response: POSTransactionResponse) {
        try{}catch (ex:Exception){}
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
    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {
                //display message and quit the form
                showMessage("The setup profile has not been configured. Please ensure it's set up before downloading the parameters.")
                finish()
            }
            else -> {}
        }
    }

}