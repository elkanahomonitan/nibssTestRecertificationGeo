package com.elkanah.horizonpayintellifin

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaPlayer
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.RemoteException
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.elkanah.horizonpayintellifin.adapters.TransactionHistoryAdapter
import com.elkanah.horizonpayintellifin.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpayintellifin.callbackinterface.DialogBoxCallBackInterfacePrint
import com.elkanah.horizonpayintellifin.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpayintellifin.callbackinterface.HistoryItemCallBackInterface
import com.elkanah.horizonpayintellifin.databinding.ActivityHomeBinding
import com.elkanah.horizonpayintellifin.databinding.ActivityPurchaseBinding
import com.elkanah.horizonpayintellifin.etlutil.CustomProgressDialog
import com.elkanah.horizonpayintellifin.factory.SelectAccountFactory
import com.elkanah.horizonpayintellifin.modalsheet.AdminLoginDialog
import com.elkanah.horizonpayintellifin.modalsheet.BottomSheetPrint
import com.elkanah.horizonpayintellifin.models.Banks_entity
import com.elkanah.horizonpayintellifin.models.POSTransactionResponse
import com.elkanah.horizonpayintellifin.models.WPConvars
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.services.BroadcastReceiverManager
import com.elkanah.horizonpayintellifin.viewmodels.MessageViewModel
import com.elkanah.horizonpayintellifin.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent
import com.horizonpay.smartpossdk.aidl.printer.AidlPrinterListener
import com.horizonpay.smartpossdk.aidl.printer.IAidlPrinter
import com.horizonpay.smartpossdk.data.PrinterConst
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivityHomeBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private lateinit var textView: TextView

    private val progressDialog by lazy { CustomProgressDialog(this) }


    private var listofVewHistoryTransac:List<POSTransactionResponse>? = null
    private var listofVewHistoryTransacEOD:List<POSTransactionResponse>? = null
    private var listofVewHistoryTransacOne:POSTransactionResponse? = null
    private var vAdapter: TransactionHistoryAdapter? = null
    private var dialog: Dialog? = null
    private var lastClickExecuted = false
    private var lastClickAlreadyObserved = false
    var printer: IAidlPrinter? = null
    private var adminLoginDialog: AdminLoginDialog? = null
    private var isDialogShowing: Boolean = false
    private var bottomSheetDialog: BottomSheetPrint? = null
    private var isBottomDialogShowing: Boolean = false

//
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

        biding.homeLayoutTwo.mainRecycler.setOnRefreshListener {
            refreshAction()
            biding.homeLayoutTwo.mainRecycler.isRefreshing = false   // reset the SwipeRefreshLayout (stop the loading spinner)
        }
    }

    private fun refreshAction() {
        posViewModel.getLatest()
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
            2 -> {
                adminLogin("Supervisor Login",
                    "Enter supervisor PIN then click login or close to dismiss.",
                    "Enter supervisor PIN", 1,1)
            }
            3 -> {showMessage("Feature coming soon")}
            4 -> {
                adminLogin("Admin Login",
                "Enter administrator password then click login or close to dismiss.",
                "Enter admin password", 0,0)
            }
            5 -> {
                adminLogin("Supervisor Login",
                    "Enter supervisor PIN then click login or close to dismiss.",
                    "Enter supervisor PIN", 1,2)
            }
            else -> {}
        }
    }


    private fun adminLogin(title:String?, message:String?, hint_text:String?, type:Int?, flag:Int?) {
        if (!isDialogShowing) {
            val alert = AdminLoginDialog(this)
            alert.showDialog(title, message, hint_text, type, object : DialogBoxCallBackInterface {
                override fun onCancelClcik() {
                    isDialogShowing = false
                }

                override fun onOkClick() {
                    val enteredPassword = alert.getEnteredPassword()
                    when(flag){
                        0 -> {
                            val adminPwd =
                                repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.admin_password, WPConvars.admin_default_password)
                            if (!enteredPassword.isNullOrBlank() && enteredPassword == adminPwd) {
                                val intent = Intent(this@HomeActivity, SettingsActivity::class.java)
                                startActivity(intent)
                            } else {
                                showMessage("Incorrect admin password")
                            }
                        }
                        1 -> {
                            val adminPwd =
                                repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.supervisor_password, WPConvars.supervisor_default_password)
                            if (!enteredPassword.isNullOrBlank() && enteredPassword == adminPwd ) {
                                showSupportBottomSheet()
                            } else {
                                showMessage("Incorrect Supervisor PIN")
                            }
                        }
                        2 -> {
                            val adminPwd =
                                repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.supervisor_password, WPConvars.supervisor_default_password)
                            if (!enteredPassword.isNullOrBlank() && enteredPassword == adminPwd ) {
                                val intent = Intent(this@HomeActivity, TransactionHistoryActivity::class.java)
                                startActivity(intent)
                            } else {
                                showMessage("Incorrect Supervisor PIN")
                            }
                        }
                    }

                    isDialogShowing = false
                }
            })

            adminLoginDialog = alert
            isDialogShowing = true
        }
    }



    override fun onResume() {
        super.onResume()

        posViewModel.getEOD()
        posViewModel.ViewTransactionHistoryEOD.observe(this, Observer { data ->
            if(data != null && !data.isEmpty()) listofVewHistoryTransacEOD = data
        })

        lastClickExecuted = false; lastClickAlreadyObserved = false;
        posViewModel.ViewTransactionHistory.observe(this){
            listofVewHistoryTransac = it
            vAdapter = listofVewHistoryTransac?.let { TransactionHistoryAdapter(it, object :
                HistoryItemCallBackInterface {
                override fun ItemClick(transHistory: POSTransactionResponse) {
                    var intent = Intent(this@HomeActivity, PaymentReceiptActivity::class.java)
                    intent.putExtra(WPConvars.receipt, transHistory)
                    intent.putExtra(WPConvars.pos_Interface_title, "")
                    intent.putExtra(WPConvars.otp_key, posViewModel.customerPhonenumber.value)
                    startActivity(intent)
                    //Toast.makeText(requireContext(), "Selected Item is ${transHistory.local_reference} and ${transHistory.remote_reference} and ${transHistory.amount}", Toast.LENGTH_SHORT).show()
                }
            }) }

            biding.homeLayoutTwo.recyclerView?.adapter = vAdapter
        }
        biding.homeLayoutTwo.recyclerView?.setHasFixedSize(true)
        biding.homeLayoutTwo.recyclerView?.layoutManager = LinearLayoutManager(this)

        posViewModel.getTotal()
        posViewModel.ViewTransactionHistoryTotal.observe(this, Observer { data ->
            if(data != null){
                var totAmt = data.totamount?.let { "NGN " + String.format("%.2f", it.toDouble()) } ?: "NGN 0.00"
                biding.homeLayoutOne.totAmount.setText(totAmt)
                biding.homeLayoutOne.totCount.setText(data.totCount)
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

        if (!isBottomDialogShowing) {
            val bottomSheet = BottomSheetPrint(object :
                DialogBoxCallBackInterfacePrint {
                override fun onLastClick() {

                    posViewModel.getLast()
                    if (!lastClickAlreadyObserved) {
                        lastClickAlreadyObserved = true

                        // Observe the LiveData on the main thread
                        posViewModel.ViewTransactionHistoryOne.observe(this@HomeActivity) { listofViewHistoryTransacOne ->
                            if (!lastClickExecuted && listofViewHistoryTransacOne != null) {
                                lastClickExecuted = true

                                val intent =
                                    Intent(this@HomeActivity, PaymentReceiptActivity::class.java)
                                intent.putExtra(WPConvars.receipt, listofViewHistoryTransacOne)
                                intent.putExtra(WPConvars.pos_Interface_title, "")
                                intent.putExtra(
                                    WPConvars.otp_key,
                                    posViewModel.customerPhonenumber.value
                                )
                                startActivity(intent)
                            }else{
                                //showMessage("No transaction found")
                            }
                        }

                        /// Trigger the LiveData observation
                        posViewModel.getLast()
                    }
                    isBottomDialogShowing = false
                }
                override fun onEndClick() {
                    if(listofVewHistoryTransacEOD != null && listofVewHistoryTransacEOD!!.isNotEmpty()){
                        print(listofVewHistoryTransacEOD, true)
                    }else{
                        showMessage("No transaction found")
                    }
                    isBottomDialogShowing = false
                }

                override fun onEndSummaryClick() {
                    if(listofVewHistoryTransacEOD != null && listofVewHistoryTransacEOD!!.isNotEmpty()){
                        print(listofVewHistoryTransacEOD, false)
                    }else{
                        showMessage("No transaction found")
                    }
                    isBottomDialogShowing = false
                }
                override fun onCancelClick() {
                    isBottomDialogShowing = false
                }

            })
            bottomSheet.setCancelable(false)
            bottomSheet.show(supportFragmentManager,"ModalBottomSheet")

            bottomSheetDialog = bottomSheet
            isBottomDialogShowing = true
        }

    }

    private fun print(it: List<POSTransactionResponse>?, flag:Boolean) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                var printerR = DeviceHelper.getPrinter()
                //ShowMessage(it?.responseDescription!!)

                printerR!!.printBmp(
                    true,
                    false,
                    repoMaster.generateEODBitmap(it!!, flag),
                    0,
                    object : AidlPrinterListener.Stub() {

                        @Throws(RemoteException::class)
                        override fun onError(i: Int) {
                            runOnUiThread {
                                when (i) {
                                    PrinterConst.RetCode.ERROR_PRINT_NOPAPER -> ShowMessage(
                                        getString(R.string.msg_print_paper)
                                    )
                                    PrinterConst.RetCode.ERROR_DEV -> ShowMessage(
                                        getString(R.string.msg_print_device)
                                    )
                                    PrinterConst.RetCode.ERROR_DEV_IS_BUSY -> ShowMessage( getString(R.string.msg_print_busy))
                                    PrinterConst.RetCode.ERROR_OTHER -> ShowMessage(getString(R.string.msg_print_other))
                                    else ->  ShowMessage(getString(R.string.msg_print_other))
                                }
                            }

                        }

                        @Throws(RemoteException::class)
                        override fun onPrintSuccess() {
                            runOnUiThread {
                                ShowMessage(getString(R.string.msg_print_succ))
                            }


                        }
                    })


            } catch (e: RemoteException) {
                e.printStackTrace()
            } finally {
                //button.setEnabled(true)
            }
        }


    }

    private fun ShowMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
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