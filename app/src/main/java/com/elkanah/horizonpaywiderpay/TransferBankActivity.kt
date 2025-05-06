package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.adapters.BankAdapter
import com.elkanah.horizonpaywiderpay.adapters.BeneficiariesAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.BankItemCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.BeneficiariesItemCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.BottomSheetListener
import com.elkanah.horizonpaywiderpay.databinding.ActivityTransferBankBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.TransferBankFactory
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetBanks
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetBeneficiaries
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetConfirmBankTransfer
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.models.CustomerAccountDetail
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.TransferBankViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.textfield.TextInputEditText
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.*
import androidx.appcompat.app.AlertDialog
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog

class TransferBankActivity : BaseActivity(), BottomSheetListener {
    private lateinit var transferBankViewModel: TransferBankViewModel
    private lateinit var biding: ActivityTransferBankBinding
    private lateinit var banks: List<Banks_entity>
    private lateinit var beneficiaries: List<CustomerAccountDetail>
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private lateinit var editText: TextInputEditText
    private var trxData: POSTransactionResponse? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityTransferBankBinding.inflate(layoutInflater)
        setContentView(biding.root)
        val repo = DashboardRepository(this)
        transferBankViewModel = ViewModelProvider(this, TransferBankFactory(repo)).get(TransferBankViewModel::class.java)
        biding.vmTransferBank = transferBankViewModel
        biding.lifecycleOwner = this
        editText = findViewById(R.id.amount)
        editText.addTextChangedListener(onTextChangedListener());

        trxData = intent.getParcelableExtra<POSTransactionResponse>(WPConvars.receipt)
        if(trxData != null &&  trxData!!.amount != null){
            transferBankViewModel.posData.value = trxData
            transferBankViewModel.amountText.value = trxData!!.amount; transferBankViewModel.reversalRequestFlag.value = true
            setTitle("Request Reversal"); biding.transferBankLayoutOne.selectBeneficiary.visibility = View.GONE;
            biding.transferBankLayoutOne.amount.setText(trxData!!.amount);
            biding.transferBankLayoutOne.amount.apply {
                isFocusable = false
                isClickable = false
                isCursorVisible = false // Optional: Hide the cursor
            }
            biding.transferBankLayoutOne.phoneNumberMainView.visibility = View.VISIBLE
            biding.transferBankLayoutOne.amountError.visibility = View.GONE;
            biding.transferBankLayoutOne.tvAmountCharges.visibility = View.GONE; biding.transferBankLayoutTwo.remarkMainView.visibility = View.GONE;
            biding.transferBankLayoutTwo.saveBeneficiaryView.visibility = View.GONE;
            biding.transferBankLayoutTwo.infoText.setText("Please ensure you enter correct customer information")


            val sData = transferBankViewModel.getRecordByClientTransId(trxData?.transRef!!)
            if(sData != null){
                biding.transferBankLayoutOne.storedRef.visibility = View.VISIBLE
                transferBankViewModel.storedEmvCardData.value = sData
                transferBankViewModel.storedRef.value = transferBankViewModel.storedEmvCardData.value!!.studentdata!!.client_trans_id!!
            }else{
                processDone("Reversal request could not be processed at this time. Please contact the administrator for assistance.",1)
            }

        }

        initialisedActions()
    }

    private fun initialisedActions() {
        transferBankViewModel.transferFlag.value = true
        transferBankViewModel.setSortCodeType("BANK")
        transferBankViewModel.TransferBankViewModel()
        transferBankViewModel.banksList.observe(this){
            it?.let {
                banks = it
            }
        }
        transferBankViewModel.beneficiariesList.observe(this){
            it?.let {
                beneficiaries = it
            }
        }

        transferBankViewModel.viewModelEvent.observe(this){
            when(it)
            {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.ALERTDIALOG -> showAlertDialog(it.message, it.flag)
                is VMEvent.ERRORTEXTVIEW -> showErrorToView(it.textViewName, it.textMessage)
                is VMEvent.ALERTDIALOGDONE -> processDone(it.message, it.flag!!)
                else -> {}
            }
        }
    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showErrorToView(textViewName: String?, textMessage: String?) {
        when(textViewName){
            "btnBiometric" -> {        }
            "quitPos" -> quitPOSAndDisplayMessage(textMessage)
            else -> {}
        }
    }
    private fun quitPOSAndDisplayMessage(textMessage: String?) {
        Toast.makeText(this, textMessage, Toast.LENGTH_SHORT).show()
        this@TransferBankActivity.finish()
    }

    private fun showAlertDialog(message: String, flag: Int?) {
        when(flag){
            1 -> ""
            else -> {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()}
        }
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
            1 -> showBottonSheetBanks()
            2-> {
                val bottomSheet = BottomSheetConfirmBankTransfer(transferBankViewModel)
                bottomSheet.isCancelable = false
                bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
            }
            3 -> {
                displayReceipt(transferBankViewModel.posResponse.value)
            }
            4 -> showBottomSheetBeneficiaries()
            5 -> {
                showAreYouSureDialog(transferBankViewModel)
            }
            else -> {}


        }
    }

    private fun displayReceipt(it: POSTransactionResponse?) {
        var intent = Intent(this@TransferBankActivity, PaymentReceiptActivity::class.java)
        intent.putExtra(WPConvars.receipt, it)
        intent.putExtra(WPConvars.pos_Interface_title, "com.elkanah.horizonpaywiderpay.HomeActivity")
        startActivity(intent)
    }
    private fun showBottonSheetBanks() {
        var bottomSheet : BottomSheetBanks? = null
        try{
            if(!banks.isNullOrEmpty()){
                val adapter = BankAdapter(banks, object: BankItemCallBackInterface {
                    override fun ItemClick(bankItem: Banks_entity?) {
                        transferBankViewModel.getSelectedBank(bankItem)
                        if (bottomSheet != null && bottomSheet?.isHidden == false){
                            bottomSheet?.dismiss()
                        }
                    }

                })
                bottomSheet = BottomSheetBanks(this, adapter, banks)
                bottomSheet.isCancelable = true
                bottomSheet.listener = this
                bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
            }else{
                //Reload banks

            }
        }catch (ex:Exception){}
    }

    private fun showBottomSheetBeneficiaries() {
        var bottomSheet : BottomSheetBeneficiaries? = null
        try{
            val adapter = BeneficiariesAdapter(beneficiaries, object:
                BeneficiariesItemCallBackInterface {
                override fun ItemClick(beneficiaryItem: CustomerAccountDetail?) {
                    transferBankViewModel.getSelectedBeneficiary(beneficiaryItem)
                    if (bottomSheet != null && bottomSheet?.isHidden == false){
                        bottomSheet?.dismiss()
                    }
                }

            })
            bottomSheet = BottomSheetBeneficiaries(adapter, beneficiaries)
            bottomSheet.isCancelable = true
            bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
        }catch (ex:Exception){}
    }


    private fun onTextChangedListener(): TextWatcher? {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                editText.removeTextChangedListener(this)
                try {
                    var originalString = s.toString()
                    val longval: Long
                    if (originalString.contains(",")) {
                        originalString = originalString.replace(",".toRegex(), "")
                    }
                    longval = originalString.toLong()
                    val formatter: DecimalFormat =
                        NumberFormat.getInstance(Locale.US) as DecimalFormat
                    formatter.applyPattern("#,###,###,###")
                    val formattedString: String = formatter.format(longval)

                    //setting text after format to EditText
                    editText.setText(formattedString)
                    editText.setSelection(editText.text!!.length)
                } catch (nfe: NumberFormatException) {
                    nfe.printStackTrace()
                }
                editText.addTextChangedListener(this)
            }
        }
    }

    override fun onBankItemClicked(bankItem: Banks_entity?) {
        transferBankViewModel.getSelectedBank(bankItem)
    }

    private fun processDone(message: String, flag: Int){
        try{
            if(!message.isNullOrBlank()){
                val alert = OkDialog()
                var boxImage = R.drawable.success_icon
                if(flag == 1){boxImage = R.drawable.failed_trx}
                val titleColor = R.color.purple
                val messageColor = R.color.black
                val title = "Information!"
                alert.showDialog(this,boxImage, message,"", title, "OK",titleColor,messageColor, object :
                    DialogOkBoxCallBackInterface {
                    override fun onOkClick() {
                        //showDashboard(activityName)
                        finish()
                    }

                })
            }
        }catch (ex:Exception){}
        // if(!message.isNullOrBlank()){Toast.makeText(this, message, Toast.LENGTH_SHORT).show()}
    }
    fun showAreYouSureDialog(transferBankViewModel: TransferBankViewModel) {
        val builder = AlertDialog.Builder(this) // Replace `context` with your activity/fragment context
        builder.setTitle("Confirmation")
        builder.setMessage("Are you sure you want to request reversal to ${transferBankViewModel.p_accountName.value}?")

        // Positive Button
        builder.setPositiveButton("Yes") { dialog, which ->
            transferBankViewModel.RequestReversal()
        }

        // Negative Button
        builder.setNegativeButton("No") { dialog, which ->
            // Action for "No"
            //Toast.makeText(this, "You chose No.", Toast.LENGTH_SHORT).show()
        }

        // Show the AlertDialog
        builder.setCancelable(false)
        builder.create().show()
    }
}


