package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivityVerifyPinBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.ResetPinFactory
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.ResetPinViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import java.util.Objects


class VerifyPinActivity : BaseActivity() {

    private lateinit var viewModel: ResetPinViewModel
    private lateinit var biding: ActivityVerifyPinBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private lateinit var repo: DashboardRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityVerifyPinBinding.inflate(layoutInflater)
        setContentView(biding.root)
        repo = DashboardRepository(this)
        viewModel = ViewModelProvider(this, ResetPinFactory(repo))[ResetPinViewModel::class.java]
        biding.vmReset = viewModel
        biding.lifecycleOwner = this

        //used to enable back arrow
        Objects.requireNonNull(supportActionBar)?.setDisplayHomeAsUpEnabled(true)

        initialisedActions()
    }

    private fun initialisedActions() {
        viewModel.otp.value = intent.getStringExtra(WPConvars.otp_key)
        viewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.ALERTDIALOG -> showAlertDialog(it.message, it.flag)
                is VMEvent.ERRORTEXTVIEW -> showErrorText(it.textViewName, it.textMessage)
                else -> {}
            }
        })

    }

    private fun showErrorText(textViewName: String?, textMessage: String?) {

    }

    private fun showAlertDialog(message: String, flag: Int?) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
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
            1 -> {processComplete(activityName, true)}
            2 -> {processComplete(activityName, false)}
            else -> {}
        }
    }

    private fun showDashboard(message:String?) {
        //Display OK dialog to display message and when click on then goto Dashboard
        Toast.makeText(this,message, Toast.LENGTH_SHORT).show()
        val homeActivity = Intent(this@VerifyPinActivity, HomeActivity::class.java)
        startActivity(homeActivity)
        finish()
    }

    private fun processComplete(activityName: String?, mflag:Boolean) {
        val alert = OkDialog()
        val boxImage = R.drawable.success_icon
        val titleColor = R.color.green
        val messageColor = R.color.black
        var message = "Pay with fingerprint enabled successfully!" ;
        if(!mflag){message = "Pay with fingerprint disabled successfully!" ; }
        val title = "PIN Verified"
        alert.showDialog(this, boxImage, message,"", title,"Ok",titleColor, messageColor, object :
            DialogOkBoxCallBackInterface {
            override fun onOkClick() {
                showDashboard(activityName)
            }

        })

    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
    //For Back Button
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }
    override fun onBackPressed() {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            super.onBackPressed()
        }
    }
}