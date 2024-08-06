package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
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
import com.elkanah.horizonpaywiderpay.models.UssdResponseGetRef
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.TransferBankViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.textfield.TextInputEditText
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.*

class TransferBankActivity : BaseActivity(), BottomSheetListener {
    private lateinit var transferBankViewModel: TransferBankViewModel
    private lateinit var biding: ActivityTransferBankBinding
    private lateinit var banks: List<Banks_entity>
    private lateinit var beneficiaries: List<CustomerAccountDetail>
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private lateinit var editText: TextInputEditText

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
                is VMEvent.ERRORTEXTVIEW -> showErrorToView(it.textViewName, it.textMessage);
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
            else -> {}


        }
    }

    private fun displayReceipt(it: POSTransactionResponse?) {
        var intent = Intent(this@TransferBankActivity, PaymentReceiptActivity::class.java)
        intent.putExtra(WPConvars.receipt, it)
        intent.putExtra(WPConvars.pos_Interface_title, "com.elkanahtech.ewallet.ui.TransferActivity")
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
}


