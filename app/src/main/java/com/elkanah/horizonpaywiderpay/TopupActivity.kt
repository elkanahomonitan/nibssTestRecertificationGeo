package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.os.Bundle
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.adapters.VasProductAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.VasProductCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivityTopupBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetProduct
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetTopup
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.TopupViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.factory.TopupFactory
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent

class TopupActivity : BaseActivity() {
    private lateinit var topupViewModel: TopupViewModel
    private lateinit var biding: ActivityTopupBinding
    private var oFlag:Double = 0.0
    private val progressDialog by lazy { CustomProgressDialog(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityTopupBinding.inflate(layoutInflater)
        setContentView(biding.root)
        val repo = DashboardRepository(this)
        topupViewModel = ViewModelProvider(this, TopupFactory(repo))[TopupViewModel::class.java]
        biding.vmTopup = topupViewModel
        biding.lifecycleOwner = this

        val titilename = intent.getStringExtra(WPConvars.pos_Interface_title)
        titilename.let { setTitle(it.toString()) }
        if (titilename.isNullOrBlank()) setTitle("Topup")

        val horizontalScrollView: HorizontalScrollView = biding.horizontalScrollView
        val gridLayout: GridLayout = biding.gridLayout
// Ensure the GridLayout measures its height
        gridLayout.post {
            val gridLayoutHeight = gridLayout.height
            val params = horizontalScrollView.layoutParams
            params.height = gridLayoutHeight
            horizontalScrollView.layoutParams = params
        }

        initialisedActions()
    }

    private fun initialisedActions() {

        oFlag = FlatFile.prefs.pull(WPConvars.balance_flag, 0.00)
        val mm = intent.getStringExtra(WPConvars.vas_determine_bottonClick)
        determineButtonActivityClick(mm)
        topupViewModel.viewModelEvent.observe(this){
            when(it)
            {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.SHOW_RECEIPT -> showReceipt(it.history)
                else -> {}
            }
        }
    }
    private fun showReceipt(his: Transaction_History) {
        if (progressDialog != null)  progressDialog.stop()
        var intent = Intent(this@TopupActivity, PaymentReceiptActivity::class.java)
        var auth_code = ""
        if(his.authCode.isNullOrEmpty()){
            auth_code = his.gatewayID.toString()
        }else{
            auth_code = his.authCode.toString()
        }
         //using batchno for gatewayID
        var receiptModel = POSTransactionResponse(his.responseCode,his.responseMessage,"VAS Transaction",his.aid,"", his.customerName
        ,"","",his.terminalId,his.transDate,his.transTime,his.local_reference,"",his.amount.toString(),his.amount,his.customerName,auth_code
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
               if (vasButtonclick == Vas_Home_ButtonClick.AIRTIME_AND_DATA) setTitle("Buy Data/Topup")
               topupViewModel.determineButtonClick(vasButtonclick)

           }
       } catch (e:Exception){

       }
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> showFinalStage()
            2 -> activityName?.let { showBottomSheetVasProductFromBiller(it) }
            else -> {}

        }
    }
    private var bottomSheet: BottomSheetProduct? = null
    private fun showBottomSheetVasProductFromBiller(name:String) {
        try {
            // 🔹 Close existing BottomSheet if it's open
            bottomSheet?.dismiss()
            bottomSheet = null  // Ensure reference is cleared

            val adapter = VasProductAdapter(
                topupViewModel.p_productListSelectedByBillerID.value!!,
                object : VasProductCallBackInterface {
                    override fun onItemClick(vasProduct: VasProductFromBiller) {
                        topupViewModel.setVasProductSelected(vasProduct)
                        bottomSheet?.dismiss()
                    }
                }
            )

            if(!name.isNullOrEmpty() && name.equals("refreshList")){toastMessage("List updated successfully.")}

            // 🔹 Create a new BottomSheetProduct instance
            bottomSheet = BottomSheetProduct(this, adapter, topupViewModel.p_productListSelectedByBillerID.value!!)
            bottomSheet?.isCancelable = false
            bottomSheet?.show(supportFragmentManager, "ModalBottomSheet")

        } catch (ex: Exception) {
            ex.printStackTrace()  // 🔹 Log errors instead of swallowing them
        }
    }
    private fun showFinalStage() {
            val bottomSheet = BottomSheetTopup(topupViewModel)
            bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

}