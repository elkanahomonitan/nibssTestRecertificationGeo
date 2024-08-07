package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.databinding.ActivityOtpBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.otpFactory
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.VerifyPhoneRepository
import com.elkanah.horizonpaywiderpay.viewmodels.OtpViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent

class OtpActivity : BaseActivity() {
    private lateinit var viewModel: OtpViewModel
    private lateinit var biding: ActivityOtpBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var phoneNumber:String? = ""; private var signup_reset_changeDevice_other:Int = -1
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(biding.root)
        phoneNumber = intent.getStringExtra(WPConvars.phone_number_key)
        signup_reset_changeDevice_other = intent.getIntExtra(WPConvars.signup_reset_devicechange, -1)
        val repo = VerifyPhoneRepository(this)
        viewModel = ViewModelProvider(this, otpFactory(repo)).get(OtpViewModel::class.java)
        biding.vmOTPViewModel = viewModel
        biding.lifecycleOwner = this
        initialisedActions()
   }

    private fun initialisedActions() {
        if (signup_reset_changeDevice_other == -1)  viewModel.SendOtp(phoneNumber) //For Signup
        if (signup_reset_changeDevice_other == 1) viewModel.sendOTPForPasswordReset(phoneNumber) //For Reset Password
        if (signup_reset_changeDevice_other == 2) viewModel.SendOTPForChangeOfDevice(phoneNumber) // for Change of Device
        if (signup_reset_changeDevice_other == 3) viewModel.SendOTPForChangeOfPin(phoneNumber) // for Change of Pin
        if (signup_reset_changeDevice_other == 4) viewModel.SendOTPForVerifyOfPin(phoneNumber) // for Verify of Pin
        viewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.ALERTDIALOG -> showAlertDialog(it.message, it.flag)
                else -> {}
            }
        })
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
            1 -> showRegistrationActivity()
            2 -> showResetPasswordActivity()
            3 -> showDashboardActivity()
            4 -> showChangePinActivity()
            5 -> showVerifyPinActivity()
            else -> {}
        }

    }

    private fun showChangePinActivity() {
        val resetPINACT = Intent(this@OtpActivity,ResetPinActivity::class.java)
        resetPINACT.putExtra(WPConvars.otp_key, viewModel.otp.value)
        startActivity(resetPINACT)
        finish()
    }

    private fun showVerifyPinActivity() {
        val resetPINACT = Intent(this@OtpActivity,VerifyPinActivity::class.java)
        resetPINACT.putExtra(WPConvars.otp_key, viewModel.otp.value)
        startActivity(resetPINACT)
        finish()
    }

    private fun showDashboardActivity() {
        val dashboardActivity = Intent(this@OtpActivity,HomeActivity::class.java)
        startActivity(dashboardActivity)
        finish()
    }

    private fun showRegistrationActivity() {

    }

    private fun showResetPasswordActivity() {

    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}