package com.elkanah.horizonpaywiderpay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.adapters.VasBeneficiariesAdapter
import com.elkanah.horizonpaywiderpay.adapters.VasBillerFromGroupIDAdapter
import com.elkanah.horizonpaywiderpay.adapters.VasProductAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.VasBeneficiariesItemCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.VasBillerCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.VasProductCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivityUtilityBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetBeneficiariesVas
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetBiller
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetProduct
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetTopup
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.Transaction_History
import com.elkanah.horizonpaywiderpay.models.UssdResponseGetRef
import com.elkanah.horizonpaywiderpay.models.VasBillerFromGroup
import com.elkanah.horizonpaywiderpay.models.VasCustomerBase
import com.elkanah.horizonpaywiderpay.models.VasProductFromBiller
import com.elkanah.horizonpaywiderpay.models.Vas_Home_ButtonClick
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.TopupViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.factory.TopupFactory
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent

class UtilityActivity : BaseActivity() {

    private lateinit var binding: ActivityUtilityBinding
    private lateinit var utilityViewModel: TopupViewModel
    private lateinit var beneficiaries: List<VasCustomerBase>
    private val progressDialog by lazy { CustomProgressDialog(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUtilityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val repo = DashboardRepository(this)
        utilityViewModel = ViewModelProvider(this, TopupFactory(repo))[TopupViewModel::class.java]
        binding.vmUtility = utilityViewModel
        binding.lifecycleOwner = this
        initialisedActions()

    }

    private fun initialisedActions() {
        val mm = intent.getStringExtra(WPConvars.vas_determine_bottonClick)
        determineButtonActivityClick(mm)
        utilityViewModel.viewModelEvent.observe(this){
            when(it)
            {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.SHOW_RECEIPT -> showReceipt(it.history)
                else -> {}
            }
        }

        utilityViewModel.beneficiariesList.observe(this){
            it?.let {
                beneficiaries = it
            }
        }

    }
    private fun showReceipt(his: Transaction_History) {
        if (progressDialog != null)  progressDialog.stop()
        var intent = Intent(this@UtilityActivity, PaymentReceiptActivity::class.java)

    /*    var receiptModel = POSTransactionResponse(his.responseCode,his.responseMessage,"VAS Transaction","","", his.customerName
            ,"","",his.terminalId,his.transDate,his.transTime,his.local_reference,"",his.amount.toString(),his.amount,his.customerName,his.gatewayID.toString()
            ,"",his.customerPhoneNo,"",his.narration,his.rrn,his.gatewayID,his.gatewayID.toString(),"","",""
            ,"","",0,0,0.0,0.0
        )*/

        //using batchno for gatewayID
        var receiptModel = POSTransactionResponse(his.responseCode,his.responseMessage,"VAS Transaction",his.aid,"", his.customerName
            ,"","",his.terminalId,his.transDate,his.transTime,his.local_reference,"",his.amount.toString(),his.amount,his.customerName,his.authCode
            ,his.stan,his.customerPhoneNo,"",his.narration,his.rrn,his.gatewayID,his.gatewayID.toString(),"","",""
            ,"","",0,0,0.0,0.0
        )

        intent.putExtra(WPConvars.receipt, receiptModel)
        intent.putExtra(WPConvars.pos_Interface_title, "com.elkanah.horizonpaywiderpay.HomeActivity")
        startActivity(intent)
    }
    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }
    private fun determineButtonActivityClick(mm: String?) {
        try {
            if (!mm.isNullOrBlank()){
                val vasButtonclick  = Vas_Home_ButtonClick.valueOf(mm!!)
                if (vasButtonclick == Vas_Home_ButtonClick.ELECTRIC_DISCO) setTitle("Electricity")
                if (vasButtonclick == Vas_Home_ButtonClick.PAY_TV) setTitle("Cable TV")
                if (vasButtonclick == Vas_Home_ButtonClick.COLLECTION) setTitle(Vas_Home_ButtonClick.COLLECTION.name)
                if (vasButtonclick == Vas_Home_ButtonClick.TRANSPORT_TOLL_PAYMENT) setTitle(Vas_Home_ButtonClick.TRANSPORT_TOLL_PAYMENT.name)
                if (vasButtonclick == Vas_Home_ButtonClick.BETTING_AND_LOTTERY) setTitle("Betting and Lottery")
                if (vasButtonclick == Vas_Home_ButtonClick.CHURCH_COLLECTION) setTitle("Church Collection")
                utilityViewModel.determineButtonClick(vasButtonclick)
            }
        } catch (e:Exception){

        }
    }
    fun validateCustomer(){

    }
    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> showBottomSheetVasBillerfromGroup()
            2 -> showBottomSheetVasProductFromBiller()
            3 -> showFinalStage()
            4 -> showBottomSheetBeneficiaries()
            else -> {}
        }
    }
    private fun showFinalStage() {
        val bottomSheet = BottomSheetTopup(utilityViewModel)
        bottomSheet.show(supportFragmentManager, "ModalBottomSheet")

    }
    private fun showBottomSheetVasBillerfromGroup() {
        var bottomSheet : BottomSheetBiller? = null
        try{
            val adapter = VasBillerFromGroupIDAdapter(utilityViewModel.vlistOfVasBillerFromGroup.value!!, object:
                VasBillerCallBackInterface {
              override fun onItemClick(vasBiller: VasBillerFromGroup) {
                  utilityViewModel.setVasBillerSelected(vasBiller,true)
                  if (bottomSheet != null && bottomSheet?.isHidden == false){
                      bottomSheet?.dismiss()
                  }
                }

            })
            bottomSheet = BottomSheetBiller(adapter, utilityViewModel.vlistOfVasBillerFromGroup.value!!)
            bottomSheet.isCancelable = true
            bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
        }catch (ex:Exception){}
    }
    private fun showBottomSheetVasProductFromBiller() {
        var bottomSheet : BottomSheetProduct? = null
        try{
            val adapter = VasProductAdapter(utilityViewModel.p_productListSelectedByBillerID.value!!, object:
                VasProductCallBackInterface {
                override fun onItemClick(vasProduct: VasProductFromBiller) {
                    utilityViewModel.setVasProductSelected(vasProduct)
                    if (bottomSheet != null && bottomSheet?.isHidden == false){
                        bottomSheet?.dismiss()
                    }
                }

            })
            bottomSheet = BottomSheetProduct(this,adapter, utilityViewModel.p_productListSelectedByBillerID.value!!)
            bottomSheet.isCancelable = false
            bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
        }catch (ex:Exception){}
    }
    private fun showBottomSheetBeneficiaries() {
        var bottomSheet : BottomSheetBeneficiariesVas? = null
        try{
            val adapter = VasBeneficiariesAdapter(beneficiaries, object:
                VasBeneficiariesItemCallBackInterface {
                override fun ItemClick(beneficiaryItem: VasCustomerBase?) {
                    utilityViewModel.getSelectedBeneficiary(beneficiaryItem)
                    if (bottomSheet != null && bottomSheet?.isHidden == false){
                        bottomSheet?.dismiss()
                    }
                }

            })
            bottomSheet = BottomSheetBeneficiariesVas(adapter, beneficiaries)
            bottomSheet.isCancelable = true
            bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
        }catch (ex:Exception){}
    }
    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }


}