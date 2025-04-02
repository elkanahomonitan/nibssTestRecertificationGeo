package com.elkanah.horizonpaywiderpay

import android.animation.ObjectAnimator
import android.app.Activity
import android.app.ActivityManager
import android.app.DatePickerDialog
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.RemoteException
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.View
import android.view.WindowInsets
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.elkanah.horizonpaywiderpay.adapters.TransactionHistoryAdapter
import com.elkanah.horizonpaywiderpay.adapters.currencyFormatter
import com.elkanah.horizonpaywiderpay.callbackinterface.*
import com.elkanah.horizonpaywiderpay.databinding.ActivityHomeBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.factory.SelectAccountFactory
import com.elkanah.horizonpaywiderpay.modalsheet.AdminLoginDialog
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetPrint
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetQuickLink
import com.elkanah.horizonpaywiderpay.modalsheet.LogoutDialog
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog
import com.elkanah.horizonpaywiderpay.modalsheet.RadioDialog
import com.elkanah.horizonpaywiderpay.modalsheet.TransferOkDialog
import com.elkanah.horizonpaywiderpay.models.BoardMessage
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.Transaction_History
import com.elkanah.horizonpaywiderpay.models.TransferType
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.services.BroadcastReceiverManager
import com.elkanah.horizonpaywiderpay.services.MyForegroundService
import com.elkanah.horizonpaywiderpay.viewmodels.MessageViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.horizonpay.smartpossdk.aidl.printer.AidlPrinterListener
import com.horizonpay.smartpossdk.aidl.printer.IAidlPrinter
import com.horizonpay.smartpossdk.data.PrinterConst
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : BaseActivity() {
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
    private var isRadioDialogShowing: Boolean = false
    private var radioDialog: RadioDialog? = null
    private var isPrintDone: Boolean = false
    private var msg: String = ""
    private lateinit var sharedPref: SharedPreferences
    private lateinit var messageViewModel: MessageViewModel
    private var mediaPlayer: MediaPlayer? = null
    private var listofMessages:List<BoardMessage>? = null
    private lateinit var homeLayoutTwoParams: LinearLayout.LayoutParams


///
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(SelectAccountViewModel::class.java)

        biding.vmHome = posViewModel
        biding.lifecycleOwner = this

    if (!isServiceRunning(MyForegroundService::class.java)) {
        val serviceIntent = Intent(this, MyForegroundService::class.java)
        serviceIntent.putExtra("message", msg)
        startService(serviceIntent)
    }

    sharedPref = this.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)

    val horizontalScrollView: HorizontalScrollView = biding.homeLayoutTwo.horizontalScrollView
    val gridLayout: GridLayout = biding.homeLayoutTwo.gridLayout
// Ensure the GridLayout measures its height
    gridLayout.post {
        val gridLayoutHeight = gridLayout.height
        val params = horizontalScrollView.layoutParams
        params.height = gridLayoutHeight
        horizontalScrollView.layoutParams = params
    }

    val data = intent.getStringExtra("amount")
    if (data != null && repoMaster.isValidJson(data)) {
        //posViewModel.setAmount("200", "634636463465676")
        val jsonObject = JSONObject(data)
        val amount = jsonObject.getDouble("amount")
        val customerName = jsonObject.getString("customerName")

        //log trx
        var request = Transaction_History()
        request.authCode = "3"
        request.gatewayID = TransferType.NIP_TRANSFER.ID; request.narration = jsonObject.getString("userNarration")
        request.amount = amount; request.local_reference = jsonObject.getString("requestReference")
        request.customerName = jsonObject.getString("customerName"); request.customerPhoneNo = jsonObject.getString("useraccount")
        request.transDate = jsonObject.getString("transacDate"); request.transTime = jsonObject.getString("transTime")
        request.responseCode = "00"; request.remote_reference = jsonObject.getString("requestReference"); request.responseMessage = "Transfer Received"
        posViewModel.storeTransferNotification(request)

        println("Amount: $amount")
        println("Customer Name: $customerName")
        val mainAmount = repoMaster.currencyFormatter(amount)
        val msg = "Your account has been credited."


        mediaPlayer = MediaPlayer.create(this, R.raw.notification_sound)
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.stop()
            mediaPlayer?.prepare()
        }else{
            mediaPlayer?.start()
        }

        showDialog(msg,"₦$mainAmount".toString(),customerName)

    }


    messageViewModel = ViewModelProvider(this).get(MessageViewModel::class.java)
    messageViewModel.messageLiveData.observe(this, Observer { message ->
        updateUIWithMessage(message)
    })


    //change by display
    // Get the screen height
    val displayMetrics = resources.displayMetrics
    val screenHeight = displayMetrics.heightPixels

    //showMessage(screenHeight.toString())

    // Calculate weights based on screen height
    val weightOne = if (screenHeight >= 1280) 2f else 3f
    val weightTwo = if (screenHeight >= 1280) 4.2f else 5.8f

    // Get references to the layouts
    val homeLayoutOneParams = findViewById<View>(R.id.home_layout_one).layoutParams as LinearLayout.LayoutParams
    homeLayoutTwoParams = findViewById<View>(R.id.home_layout_two).layoutParams as LinearLayout.LayoutParams

    // Set the layout weights
    homeLayoutOneParams.weight = weightOne
    homeLayoutTwoParams.weight = weightTwo

    // Apply the changes
    //findViewById<View>(R.id.home_layout_one).layoutParams = homeLayoutOneParams
    //findViewById<View>(R.id.home_layout_two).layoutParams = homeLayoutTwoParams


    //change by display end
    val info: PackageInfo = this.packageManager.getPackageInfo(this.packageName, 0)
    posViewModel.versionCode = "V ${info.versionName}"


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

        lifecycleScope.launch {
            val existingParameterDownload = FlatFile.prefs.pull(WPConvars.existingParameterDownload, "")
            if(existingParameterDownload.isNullOrBlank()){
                //download param
                posViewModel.downloadParameter()

            }
        }

        posViewModel.ListOfBoardMessages.observe(this){
            listofMessages = it
            listofMessages?.let { it1 -> updateNoticeBoard(it1) }

            if(it?.isNotEmpty()!!){
                val topMarginInPixels = 1 // 16dp top margin
                homeLayoutTwoParams.topMargin = topMarginInPixels.dpToPx(resources.displayMetrics)

                val paddingInPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP, 50f, biding.root.resources.displayMetrics
                ).toInt()

                biding.homeLayoutOne.homeTwo.setPadding(
                    biding.homeLayoutOne.homeTwo.paddingLeft,  // Keep existing left padding
                    biding.homeLayoutOne.homeTwo.paddingBottom, // Keep existing top padding
                    biding.homeLayoutOne.homeTwo.paddingRight, // Keep existing right padding
                    paddingInPx,  // Apply new bottom padding
                )

            }
        }

        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> showMessage(it.message)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.ALERTDIALOG -> processDone(it.message, it.flag)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG -> stopProgressDilogAndDisplayMessage(it.flagCode, it.textMessage)

                else -> {}
            }
        })
    }



    private fun updateUIWithMessage(message: String) {
        try{

                GlobalScope.launch(Dispatchers.IO) {
                    withContext(Dispatchers.Main) {

                        //println("updateUIWithMessage Setting amount ${message + "--" + paymentRef}")
                    }
                }

        }catch (ex:Exception){}
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {
                val intent = Intent(this, PosActivity::class.java)
                startActivity(intent)
            }
            2 -> {
                //adminLogin("Supervisor Login","Enter supervisor PIN then click login or close to dismiss.","Enter supervisor PIN", 1,1)
                if(activityName.equals("2_137")) {
                    showSupportBottomSheet()
                }else{
                    adminLogin("Enter your PIN","Please enter your PIN then click Proceed or Close to dismiss.","Enter PIN", 2,7)
                }
            }
            3 -> {showMessage("Feature coming soon")}
            4 -> {
                //adminLogin("Enter your PIN","Please enter your PIN then click Proceed or Close to dismiss.","Enter PIN", 2,8)
                if(activityName.equals("4_137")) {
                    adminLogin("Admin Login","Enter administrator password then click login or close to dismiss.","Enter admin password", 0,0)
                }else{
                    adminLogin("Enter your PIN","Please enter your PIN then click Proceed or Close to dismiss.","Enter PIN", 2,8)
                }
            }
            5 -> {
                //adminLogin("Supervisor Login","Enter supervisor PIN then click login or close to dismiss.","Enter supervisor PIN", 1,2)
                //adminLogin("Enter your PIN","Please enter your PIN then click Proceed or Close to dismiss.","Enter PIN", 2,6)
                if(activityName.equals("5_137")) {
                    val intent = Intent(this@HomeActivity, TransactionHistoryActivity::class.java)
                    startActivity(intent)
                }else{
                    adminLogin("Enter your PIN","Please enter your PIN then click Proceed or Close to dismiss.","Enter PIN", 2,6)
                }
            }
            10 -> {
                startActivity(Intent(this, TransferBankActivity::class.java))
            }
            11 -> {repoMaster.copyToClipboard(this,"Copied", activityName!!); showMessage("Copied to clipboard")}
            12 -> {
                confirmLogout()
                 }
            13 -> {
                val bottomSheet = BottomSheetQuickLink()
                bottomSheet.isCancelable = true
                bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
            }
            14 -> {
                startActivity(Intent(this, TransferWiderpayActivity::class.java))
            }
            15 -> {
                adminLogin("Enter your PIN",
                    "Please enter your PIN then click Proceed or Close to dismiss.",
                    "Enter PIN", 2,3)
            }
            16 -> {
                var amt = 0
                val intent = Intent(this, PurchaseActivity::class.java)
                intent.putExtra("amount", amt)
                startActivity(intent)
            }
            17 -> {
                //val intent = Intent(this, CheckUpdateActivity::class.java)
                //startActivity(intent)
            }
            18 -> {
                //navigate Online History
                //adminLogin("Supervisor Login","Enter supervisor PIN then click login or close to dismiss.","Enter supervisor PIN", 1,4)
                if(activityName.equals("18_137")) {
                    val intent = Intent(this@HomeActivity, TransactionHistoryOnlineActivity::class.java)
                    startActivity(intent)
                }else{
                    adminLogin("Enter your PIN","Please enter your PIN then click Proceed or Close to dismiss.","Enter PIN", 2,5)
                }

            }
            19 -> {
                showMessage("Feature coming soon.")
                //val intent = Intent(this@HomeActivity, InventoryActivity::class.java)
                //startActivity(intent)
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
                        3 -> {
                            if (!enteredPassword.isNullOrBlank()  || enteredPassword.length == 4 ) {
                                posViewModel.getBalanceDetail(enteredPassword)

                            } else {
                                showMessage("Please enter your four digits PIN")
                            }
                        }
                        4 -> {
                            val adminPwd =
                                repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.supervisor_password, WPConvars.supervisor_default_password)
                            if (!enteredPassword.isNullOrBlank() && enteredPassword == adminPwd ) {
                                val intent = Intent(this@HomeActivity, TransactionHistoryOnlineActivity::class.java)
                                startActivity(intent)
                            } else {
                                showMessage("Incorrect Supervisor PIN")
                            }
                        }
                        5,6,7,8 -> {
                            if (!enteredPassword.isNullOrBlank()  || enteredPassword.length == 4 ) {
                                posViewModel.verifyPinWithBalance(enteredPassword, flag)
                            } else {
                                showMessage("Please enter your four digits PIN")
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

    private fun showDialog(msg:String, amount:String, sender:String) {

        try{
            val alert = TransferOkDialog()
            val boxImage = R.drawable.success_icon
            val title = "Transfer Received"
            val titleColor = R.color.green
            alert.showDialog(this,boxImage, msg,amount,sender, title,"View Receipt", titleColor, object :
                DialogTransferOkBoxCallBackInterface {
                override fun onCancelClick() {

                }
                override fun onOkClick() {
                    //showDashboard(activityName)
                    val intent = Intent(this@HomeActivity, TransactionHistoryActivity::class.java)
                    startActivity(intent)
                }

            })
            if (progressDialog != null)  progressDialog.stop()
        }catch (ex:Exception){}

    }


    override fun onResume() {
        super.onResume()
        reloadTransaction()
    }

    private fun reloadTransaction(){
        try {

            posViewModel.getLatest();
            lifecycleScope.launch {
                posViewModel.getEOD(repoMaster.getCurrentDate())
            }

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
                    val mAmount = data.totamount?.let {
                        val formattedAmount = currencyFormatter(it)
                        if (!formattedAmount?.contains(".")!!) "$formattedAmount.00" else formattedAmount
                    } ?: "0.00"
                    val totAmt = "NGN $mAmount"
                    //biding.homeLayoutOne.totAmount.setText(totAmt)
                    //biding.homeLayoutOne.totCount.setText(data.totCount)
                    biding.homeLayoutOne.totCountApproved.setText(data.totCountApproved)
                    biding.homeLayoutOne.totCountFailed.setText(data.totCountFailed)

                }
            })
        }catch (ex:Exception){}
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message); BroadcastReceiverManager.setIsProcessing(true)}
            0 -> {progressDialog.stop(); BroadcastReceiverManager.setIsProcessing(false)}
            else -> {}
        }
    }
    private fun showMessage(message: String){
        if(!message.isNullOrBlank()){Toast.makeText(this, message, Toast.LENGTH_SHORT).show()}
    }

    private fun processDone(balance: String, flag:Int?){
        try{
          if(balance.isNotBlank()){

              when(flag){

                  0 -> {
                      val alert = OkDialog()
                      val boxImage = R.drawable.ic_naira
                      val titleColor = R.color.purple
                      val messageColor = R.color.black
                      val message = balance; val title = "Account Balance"
                      alert.showDialog(this,boxImage, message,"", title, "OK",titleColor,messageColor, object :
                          DialogOkBoxCallBackInterface {
                          override fun onOkClick() {
                              //showDashboard(activityName)
                          }

                      })
                  }
                  5 ->{
                      val intent = Intent(this@HomeActivity, TransactionHistoryOnlineActivity::class.java)
                      startActivity(intent)
                  }
                  6 ->{
                      val intent = Intent(this@HomeActivity, TransactionHistoryActivity::class.java)
                      startActivity(intent)
                  }
                  7 ->{
                      showSupportBottomSheet()
                  }
                  8 ->{
                      val intent = Intent(this@HomeActivity, SettingsActivity::class.java)
                      startActivity(intent)
                  }

                  else ->{

                  }
              }
          }

        }catch (ex:Exception){}
       // if(!message.isNullOrBlank()){Toast.makeText(this, message, Toast.LENGTH_SHORT).show()}
    }

    private fun showSupportBottomSheet() {
        reloadTransaction()
        if (!isBottomDialogShowing) {
            val bottomSheet = BottomSheetPrint(object :
                DialogBoxCallBackInterfacePrint {
                override fun onLastClick() {
                    lifecycleScope.launch {
                       var resp =  posViewModel.getLast()
                        if(!resp?.responseCode.isNullOrBlank()){
                            if (!lastClickAlreadyObserved) {
                                lastClickAlreadyObserved = true

                                // Observe the LiveData on the main thread
                                posViewModel.ViewTransactionHistoryOne.observe(this@HomeActivity) { listofViewHistoryTransacOne ->
                                    if (!lastClickExecuted && listofViewHistoryTransacOne != null) {
                                        lastClickExecuted = true
                                        listofViewHistoryTransacOne.amount = listofViewHistoryTransacOne.realAmount?.toString() ?: listofViewHistoryTransacOne.amount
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

                                // Trigger the LiveData observation
                                //posViewModel.getLast()
                            }
                        }else{
                            showMessage("No transaction found")
                        }
                    }


                    isBottomDialogShowing = false
                }
                override fun onEndClick() {
                    showRadioButtonDialogNew("Choose an option", "Choose an option", "Choose an option", 0, true)
                    isBottomDialogShowing = false
                }

                override fun onEndSummaryClick() {
                    //showRadioButtonDialog(false)
                    showRadioButtonDialogNew("Choose an option", "Choose an option", "Choose an option", 0, false)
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
    private fun print(it: List<POSTransactionResponse>?, flag: Boolean) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                var printerR = DeviceHelper.getPrinter()
                var endOfDaySummarryText = if (flag) "Printing END OF DAY" else "Printing END OF DAY SUMMARY"

                val chunkSize = if (flag && it!!.size >=1) 1 else it!!.size
                val chunks = it!!.chunked(chunkSize)
                var currentChunkIndex = 0

                fun printChunk(index: Int) {
                    if (index >= chunks.size) {
                        runOnUiThread {
                            progressDialog.stop()
                            isPrintDone = false
                            ShowMessage(getString(R.string.msg_print_succ))
                        }
                        return
                    }

                    val chunk = chunks[index]
                    printerR!!.printBmp(
                        true,
                        false,
                        repoMaster.generateEODBitmap(chunk!!, flag, index, chunks.size - 1),
                        0,
                        object : AidlPrinterListener.Stub() {

                            @Throws(RemoteException::class)
                            override fun onError(i: Int) {
                                runOnUiThread {
                                    when (i) {
                                        PrinterConst.RetCode.ERROR_PRINT_NOPAPER -> {
                                            ShowMessage(
                                                getString(R.string.msg_print_paper)
                                            )
                                        }
                                        PrinterConst.RetCode.ERROR_DEV -> ShowMessage(
                                            getString(R.string.msg_print_device)
                                        )
                                        PrinterConst.RetCode.ERROR_DEV_IS_BUSY -> ShowMessage(
                                            getString(R.string.msg_print_busy)
                                        )
                                        PrinterConst.RetCode.ERROR_BATTERY_LOW -> ShowMessage(
                                            getString(R.string.msg_print_battery_low)
                                        )
                                        PrinterConst.RetCode.ERROR_PRINT_ILLIGALARGUMENT -> ShowMessage(
                                            getString(R.string.msg_print_illegal_arg)
                                        )
                                        PrinterConst.RetCode.ERROR_HIGHTEMP -> ShowMessage(
                                            getString(R.string.msg_print_high_temp)
                                        )
                                        PrinterConst.RetCode.ERROR_PRINT_BITMAP_WIDTH_OVERFLOW -> ShowMessage(
                                            getString(R.string.msg_print_width_overflow)
                                        )
                                        PrinterConst.RetCode.ERROR_OTHER -> {
                                            ShowMessage(
                                                getString(R.string.msg_print_other)
                                            )
                                        }
                                        else -> {
                                            ShowMessage(getString(R.string.msg_print_other_unknown))
                                            lifecycleScope.launch {
                                                repoMaster.logFailedPrinting(it, 0, endOfDaySummarryText)
                                            }
                                        }


                                    }

                                    if(i != -6){
                                        //Push Log
                                        lifecycleScope.launch {
                                            repoMaster.logFailedPrinting(it, i, endOfDaySummarryText)
                                        }
                                    }

                                    progressDialog.stop()
                                    isPrintDone = false
                                }
                            }

                            @Throws(RemoteException::class)
                            override fun onPrintSuccess() {
                                runOnUiThread {
                                    if (index != chunks.size - 1) {
                                        progressDialog.start(endOfDaySummarryText)
                                    }
                                    printChunk(index + 1)
                                }
                            }
                        })
                }

                // Start the printing process with the first chunk
                printChunk(currentChunkIndex)

            } catch (e: RemoteException) {
                e.printStackTrace()
            } finally {
                //button.setEnabled(true)
            }
        }
    }

    private fun printOld(it: List<POSTransactionResponse>?, flag:Boolean) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                var printerR = DeviceHelper.getPrinter()
                //ShowMessage(it?.responseDescription!!)
                var endOfDaySummarryText =  if (flag) "Printing END OF DAY" else "Printing END OF DAY SUMMARY"

                val  chunkSize = if(flag) 5 else it!!.size
                val chunks = it!!.chunked(chunkSize)
                var countz = 0

                for (chunk in chunks) {
                    ++countz
                    printerR!!.printBmp(
                        true,
                        false,
                        repoMaster.generateEODBitmap(chunk!!, flag,3, chunkSize),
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
                                        PrinterConst.RetCode.ERROR_BATTERY_LOW -> ShowMessage( getString(R.string.msg_print_battery_low))
                                        PrinterConst.RetCode.ERROR_PRINT_ILLIGALARGUMENT -> ShowMessage( getString(R.string.msg_print_illegal_arg))
                                        PrinterConst.RetCode.ERROR_OTHER -> ShowMessage(getString(R.string.msg_print_other))
                                        else ->  ShowMessage(getString(R.string.msg_print_other))
                                    }
                                    progressDialog.stop()
                                    isPrintDone = false
                                }

                            }

                            @Throws(RemoteException::class)
                            override fun onPrintSuccess() {
                                runOnUiThread {


                                    if(countz != chunks.size) {
                                        progressDialog.start(endOfDaySummarryText)
                                    }else{

                                        progressDialog.stop()
                                        isPrintDone = false
                                        ShowMessage(getString(R.string.msg_print_succ))
                                    }

                                }


                            }
                        })
                }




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
    private fun showRadioButtonDialogNew(title:String?, message:String?, hint_text:String?, type:Int?, flag:Boolean) {
        if (!isRadioDialogShowing) {
            var endOfDaySummarryText =  if (flag) "Printing END OF DAY" else "Printing END OF DAY SUMMARY"
            val alert = RadioDialog(this)
            alert.showRadioDialog(title, message, hint_text, type, object : RadioDialogBox {
                override fun onCancel() {
                    isRadioDialogShowing = false
                }
                override fun onOk() {
                    isRadioDialogShowing = false
                }
                override fun onOptionSelected(selectedIndex: Int, selectedValue: String) {
                    when(selectedIndex){
                        0 ->{
                            //Today
                            val currentDate = repoMaster.getCurrentDate()
                            lifecycleScope.launch {
                               var resp =  posViewModel.getEOD(currentDate)

                                if(!resp.isNullOrEmpty()){
                                    posViewModel.ViewTransactionHistoryEOD.observe(this@HomeActivity, Observer { data ->
                                        if(data != null && !data.isEmpty()) listofVewHistoryTransacEOD = data
                                    })
                                    if(listofVewHistoryTransacEOD != null && listofVewHistoryTransacEOD!!.isNotEmpty()){

                                        val filteredTransactions = listofVewHistoryTransacEOD!!.filter { it.transDate == currentDate }
                                        val chunkSize = 200
                                        if( !isPrintDone && !filteredTransactions.isEmpty() && filteredTransactions.size >= 1 ){
                                            progressDialog.start(endOfDaySummarryText)
                                            print(filteredTransactions, flag!!)
                                        }else{
                                            showMessage("No transaction found")
                                        }
                                    }else{
                                        showMessage("No transaction found")
                                    }
                                }else{showMessage("No transaction found")}
                            }


                        }
                        1 -> {
                            //Yesterday
                            val yesterdayDate = repoMaster.getYesterdayDate()
                            lifecycleScope.launch {
                                var resp =  posViewModel.getEOD(yesterdayDate)
                                if(!resp.isNullOrEmpty()){
                                    if(listofVewHistoryTransacEOD != null && listofVewHistoryTransacEOD!!.isNotEmpty()){

                                        val filteredTransactions = listofVewHistoryTransacEOD!!.filter { it.transDate == yesterdayDate }
                                        if(!filteredTransactions.isEmpty() && filteredTransactions.size >= 1 ){
                                            progressDialog.start(endOfDaySummarryText)
                                            print(filteredTransactions, flag!!)
                                        }else{
                                            showMessage("No transaction found")
                                        }
                                    }else{
                                        showMessage("No transaction found")
                                    }
                                }else{showMessage("No transaction found")}
                            }

                        }
                        2 -> {
                            //calender
                            val calendar = Calendar.getInstance()

                            val datePickerDialog = DatePickerDialog(
                                this@HomeActivity,
                                { _, year, month, dayOfMonth ->
                                    val selectedDate = formatDate(year, month, dayOfMonth)
                                    //selectedDateButton.text = selectedDate
                                    lifecycleScope.launch {
                                        var resp =  posViewModel.getEOD(selectedDate)
                                        if(!resp.isNullOrEmpty()){
                                            posViewModel.ViewTransactionHistoryEOD.observe(this@HomeActivity, Observer { data ->
                                                if(data != null && !data.isEmpty()) {
                                                    listofVewHistoryTransacEOD = data
                                                }
                                            })
                                            if(listofVewHistoryTransacEOD != null && listofVewHistoryTransacEOD!!.isNotEmpty()){
                                                val filteredTransactions = listofVewHistoryTransacEOD!!.filter { it.transDate == selectedDate }
                                                if(!filteredTransactions.isEmpty() && filteredTransactions.size >= 1 ){
                                                    progressDialog.start(endOfDaySummarryText)
                                                    print(filteredTransactions, flag!!)
                                                }else{
                                                    showMessage("No transaction found")
                                                }
                                            }else{
                                                showMessage("No transaction found")
                                            }
                                        }else{showMessage("No transaction found")}
                                    }


                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            )

                            datePickerDialog.show()
                        }
                        else -> { showMessage("No option selected")}
                    }
                }

            })

            radioDialog = alert
            isRadioDialogShowing = true
        }
    }
    private fun showRadioButtonDialog(flag: Boolean?) {
        val options = arrayOf("TODAY", "YESTERDAY", "ENTER DATE")

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Choose an option")

        // Set up radio buttons
        builder.setSingleChoiceItems(options, -1) { dialog, which ->
            // Handle radio button selection
            // 'which' parameter contains the index of the selected item
        }

        // Set up "OK" button
        builder.setPositiveButton("OK") { dialog, which ->
            // Handle OK button click
            val selectedPosition = (dialog as AlertDialog).listView.checkedItemPosition
            if (selectedPosition != -1) {
                val selectedOption = options[selectedPosition]
                when(selectedPosition){

                    0 ->{
                      if(listofVewHistoryTransac != null && listofVewHistoryTransac!!.isNotEmpty()){
                          val currentDate = repoMaster.getCurrentDate()
                          val filteredTransactions = listofVewHistoryTransac!!.filter { it.transDate == currentDate }
                         if(!filteredTransactions.isEmpty() && filteredTransactions.size >= 1 ){
                             print(filteredTransactions, flag!!)
                         }else{
                             showMessage("No transaction found")
                         }
                         }else{
                             showMessage("No transaction found")
                         }
                    }
                    1 -> {
                        if(listofVewHistoryTransac != null && listofVewHistoryTransac!!.isNotEmpty()){
                            val yesterdayDate = repoMaster.getYesterdayDate()
                            val filteredTransactions = listofVewHistoryTransac!!.filter { it.transDate == yesterdayDate }
                            if(!filteredTransactions.isEmpty() && filteredTransactions.size >= 1 ){
                                print(filteredTransactions, flag!!)
                            }else{
                                showMessage("No transaction found")
                            }
                        }else{
                            showMessage("No transaction found")
                        }
                    }
                    2 -> {
                        val calendar = Calendar.getInstance()

                        val datePickerDialog = DatePickerDialog(
                            this,
                            { _, year, month, dayOfMonth ->
                                val selectedDate = formatDate(year, month, dayOfMonth)
                                //selectedDateButton.text = selectedDate
                                if(listofVewHistoryTransac != null && listofVewHistoryTransac!!.isNotEmpty()){
                                    val filteredTransactions = listofVewHistoryTransac!!.filter { it.transDate == selectedDate }
                                    if(!filteredTransactions.isEmpty() && filteredTransactions.size >= 1 ){
                                        print(filteredTransactions, flag!!)
                                    }else{
                                        showMessage("No transaction found")
                                    }
                                }else{
                                    showMessage("No transaction found")
                                }
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                        )

                        datePickerDialog.show()
                    }
                    else -> {}
                }
            } else {
                // No option selected
                showMessage("No option selected")
            }
            dialog.dismiss()
        }
        builder.setNegativeButton("Cancel") { dialog, which ->
            dialog.dismiss()
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }
    private fun formatDate(year: Int, month: Int, day: Int): String {
        val calendar = Calendar.getInstance()
        calendar.set(year, month, day)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(calendar.time)
    }

    private fun confirmLogout(){
        val alert = LogoutDialog()
        val message = "Are you sure you want to logout?" ; val title = "Confirmation"
        alert.showDialog(this@HomeActivity, message, title, object : DialogBoxCallBackInterface {
            override fun onCancelClcik() {

            }
            override fun onOkClick() {
                val goLogin = Intent(this@HomeActivity, LoginActivity::class.java)
                startActivity(goLogin)
                finishAffinity()

            }
        })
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

    private fun isServiceRunning(serviceClass: Class<*>): Boolean {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningServices = manager.getRunningServices(Integer.MAX_VALUE)
        for (service in runningServices) {
            if (serviceClass.name == service.service.className) {
                return true
            }
        }
        return false
    }

    private fun getScreenHeight(): Int {
        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowMetrics = windowManager.currentWindowMetrics
            val insets = windowMetrics.windowInsets

            val displayInsets = insets.getInsets(WindowInsets.Type.displayCutout())
            displayMetrics.heightPixels - displayInsets.bottom
        } else {
            displayMetrics.heightPixels
        }
    }

    private fun updateNoticeBoard(messages: List<BoardMessage>) {
        val noticeBoard = biding.homeLayoutOne.noticeBoard
        val messageContainer = biding.homeLayoutOne.messageContainer
        val scrollView = biding.homeLayoutOne.scrollView

        val handler = Handler(Looper.getMainLooper())
        var autoScrollRunnable: Runnable? = null

        // Show notice board if there are active messages, otherwise hide it
        noticeBoard.visibility = if (messages.isNotEmpty()) View.VISIBLE else View.GONE

        // Clear previous messages
        messageContainer.removeAllViews()

        // Add messages dynamically
        messages.forEachIndexed { index, msg ->
            val textView = TextView(this).apply {
                text = msg.message
                setTextColor(ContextCompat.getColor(context, R.color.black))
                setPadding(20, 10, 20, 10)
                setBackgroundDrawable(ContextCompat.getDrawable(context, R.drawable.curved_effects_one_one))
                tag = index

                // Set OnClickListener to pause scrolling and show an alert dialog
                setOnClickListener {
                    // Pause scrolling
                    handler.removeCallbacks(autoScrollRunnable!!)

                    // Show dialog
                    try{
                        val alert = OkDialog()
                        val boxImage = R.drawable.information_icon
                        //val message = "It seems you have been away for a while." ;
                        val title = "Notice"

                        val titleColor = R.color.green
                        val messageColor = R.color.black

                        alert.showDialog(this@HomeActivity,boxImage,  msg.details,"", title,"Ok",titleColor, messageColor, object :
                            DialogOkBoxCallBackInterface {
                            override fun onOkClick() {
                                //showDashboard(activityName)
                                handler.postDelayed(autoScrollRunnable!!, 1000)
                            }

                        })
                        progressDialog.stop()
                    }catch (ex:Exception){}
                }
            }
            // Create LayoutParams to set margins between TextViews
            val layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(10, 0, 10, 0) // Add horizontal margins (16dp left and right)
            }

            textView.layoutParams = layoutParams
            messageContainer.addView(textView)
        }

        // Start auto-scrolling
        //autoScroll(scrollView, messageContainer)
        autoScrollRunnable = autoScroll(scrollView, messageContainer, handler)
        handler.postDelayed(autoScrollRunnable, 1000)
    }


    private fun autoScroll(scrollView: HorizontalScrollView, messageContainer: LinearLayout, handler: Handler): Runnable {
        var currentIndex = 0

        return object : Runnable {
            override fun run() {
                if (messageContainer.childCount == 0) return

                // Reset all backgrounds to gray
                for (i in 0 until messageContainer.childCount) {
                    val child = messageContainer.getChildAt(i) as TextView
                    child.background = ContextCompat.getDrawable(child.context, R.drawable.curved_effects_one_one)
                }

                // Highlight the current item with green background
                val currentChild = messageContainer.getChildAt(currentIndex) as TextView
                currentChild.background = ContextCompat.getDrawable(currentChild.context, R.drawable.curved_effects_btn_green)

                // Scroll to the current item
                val targetScrollX = currentChild.left - scrollView.paddingLeft
                ObjectAnimator.ofInt(scrollView, "scrollX", targetScrollX).apply {
                    duration = 800 // Smooth transition (0.8 seconds)
                    interpolator = AccelerateDecelerateInterpolator()
                    start()
                }

                // Move to next message or reset if at the end
                currentIndex = (currentIndex + 1) % messageContainer.childCount
                handler.postDelayed(this, 4000)
            }
        }
    }


    fun Int.dpToPx(displayMetrics: DisplayMetrics): Int {
        return (this * displayMetrics.density).toInt()
    }

    private fun stopProgressDilogAndDisplayMessage(flagCode: Int?, textMessage: String?) {
        when(flagCode){
            1 -> { progressDialog.start(textMessage!!)}
            0 -> {progressDialog.stop()
               // if(textMessage!!.contains("Successful")) showDialog(textMessage!!, R.drawable.success_icon)
                if(!textMessage.isNullOrEmpty()){
                    showMessage(textMessage!!)
                    showDialog(textMessage, R.drawable.information_icon)
                    FlatFile.prefs.push(WPConvars.existingParameterDownload, textMessage)
                }

            }
            else -> {}
        }
    }

    private fun showDialog(msg:String, img:Int) {

        try{
            val alert = OkDialog()
            val boxImage = img //R.drawable.failed_trx
            val title = "Information"
            val titleColor = R.color.green
            val messageColor = R.color.black
            alert.showDialog(this,boxImage, msg,"", title, "OK",titleColor, messageColor, object :
                DialogOkBoxCallBackInterface {
                override fun onOkClick() {
                    //finish()
                }

            })

        }catch (ex:Exception){}

    }



}