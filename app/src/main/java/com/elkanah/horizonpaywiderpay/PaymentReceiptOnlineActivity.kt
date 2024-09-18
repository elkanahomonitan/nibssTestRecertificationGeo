package com.elkanah.horizonpaywiderpay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.RemoteException
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.adapters.currencyFormatter
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivityPaymentReceiptBinding
import com.elkanah.horizonpaywiderpay.databinding.ActivityPaymentReceiptOnlineBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.ReceiptFactory
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog
import com.elkanah.horizonpaywiderpay.models.GateWayValuesDefault
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.TransactionOnline
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.ReceiptViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.horizonpay.smartpossdk.aidl.printer.AidlPrinterListener
import com.horizonpay.smartpossdk.aidl.printer.IAidlPrinter
import com.horizonpay.smartpossdk.data.PrinterConst
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch



class PaymentReceiptOnlineActivity : AppCompatActivity() {

    private lateinit var posViewModel: ReceiptViewModel
    private lateinit var biding: ActivityPaymentReceiptOnlineBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""
    var printer: IAidlPrinter? = null
    private var response: TransactionOnline? = null
    private var pageName: String? = ""
    private var viewType: String? = "0"
    private var printBtnFlag: Int = 0
    private var printBtnMerchant: Int = 1
    private var oneViewFlag: Int = 2
    private var isFirstClick = true

    private var printCount: Int = 0


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        biding = ActivityPaymentReceiptOnlineBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, ReceiptFactory(repoMaster)).get(
            ReceiptViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmDetails = posViewModel
        biding.lifecycleOwner = this

        try {
            printer = DeviceHelper.getPrinter()
        } catch (e: RemoteException) {
            e.printStackTrace()
        }

        pageName = intent.getStringExtra(WPConvars.pos_Interface_title)
        viewType = intent.getStringExtra(WPConvars.receipt_view_type)
        if(viewType.isNullOrBlank()){viewType = "0"}

        response = intent.getParcelableExtra<TransactionOnline>(WPConvars.receipt)
        //response?.realAmount = 2000.00; response?.amount = "2000"
        initialisedActions()
        changeViewReceit(response, viewType!!)
        //print(response)
        //ShowMessage(response?.responseDescription!!)
        biding.printBtn.setOnClickListener{
            printBtnFlag = 0; progressDialog.start("Printing Customer Copy")
            print(response, "CUSTOMER COPY", printBtnFlag)
        }
        biding.printBtnMerchant.setOnClickListener{
            printBtnMerchant = 1; progressDialog.start("Printing Merchant Copy")
            val printLabel = if (isFirstClick) {
                isFirstClick = false
                "MERCHANT COPY"
            } else {
                "RE-PRINT $printCount"
            }
            print(response, printLabel, printBtnMerchant)
        }
        biding.oneView.setOnClickListener{
            oneViewFlag = 2; progressDialog.start("Printing Re-print Copy")
            print(response, "RE-PRINT", oneViewFlag)
        }

        biding.backBtn.setOnClickListener {
            goActivity()
        }
    }

    private fun initialisedActions() {
        posViewModel.modelToshowOnlineReceipt.value = response
        if(response!!.transactionAmount != null){

        }
        //posViewModel.unwantedControlVasWithToken.value = response?.authcode.toString() == GateWayValuesDefault.VasGatewayID.toString()


        //posViewModel.modelToshowReceipt.value!!.amount =  String.format("%.2f", response!!.amount)
        posViewModel.oberservationOnlineModel.observe(this){
            if(it?.transactionType.equals("Purchase")){
                showReceiptDialog(it!!)
            }else{changeViewReceit(it, viewType!!)}

        }

        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG -> stopProgressDilogAndDisplayMessage(it.flagCode, it.textMessage)
                //is VMEvent.SHOW_RECEIPT_POS -> showReceiptDialog(it.history)
                else -> {}
            }
        })
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {}
            2 -> copyToClipboard(activityName, flag)
            else -> {}
        }
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }
    private fun stopProgressDilogAndDisplayMessage(flagCode: Int?, textMessage: String?) {
        if (progressDialog != null)  progressDialog.stop()
        if (textMessage != null) {
            when(flagCode){
                //WPConvars.bluetooth_response_code -> displayBluetoothDevicePaired(textMessage)
                else -> { ShowMessage(textMessage) }
            }
        }
    }
    private fun ShowMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun print(it: TransactionOnline?, title:String?, btnFlag:Int) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                //ShowMessage(it?.responseDescription!!)
                var dataToPrint = POSTransactionResponse()

                printer!!.printBmp(
                    true,
                    false,
                    repoMaster.generateTestBitmap(dataToPrint!!, title!!),
                    0,
                    object : AidlPrinterListener.Stub() {

                        @Throws(RemoteException::class)
                        override fun onError(i: Int) {
                            runOnUiThread {
                                progressDialog.stop()
                                printCount++
                                when (i) {
                                    PrinterConst.RetCode.ERROR_PRINT_NOPAPER -> ShowMessage(
                                        getString(R.string.msg_print_paper)
                                    )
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
                                    PrinterConst.RetCode.ERROR_OTHER -> ShowMessage(
                                        getString(R.string.msg_print_other)
                                    )
                                    else -> ShowMessage(getString(R.string.msg_print_other_unknown))
                                }
                            }

                        }

                        @Throws(RemoteException::class)
                        override fun onPrintSuccess() {
                            runOnUiThread {
                                progressDialog.stop()
                                printCount = 0
                                when(btnFlag){
                                    0 -> {biding.printBtn.visibility = View.GONE}
                                    1 -> {biding.printBtnMerchant.visibility = View.GONE}
                                    2 -> {biding.oneView.visibility = View.GONE}
                                }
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


    private fun changeViewReceit(it: TransactionOnline?, type:String) {
        try{

            val amount = response?.transactionAmount?.let {
                val formattedAmount = currencyFormatter(it)
                if (!formattedAmount?.contains(".")!!) "$formattedAmount.00" else formattedAmount
            } ?: "0.00"
            biding.amount.text = "₦$amount" ;  biding.transactionAmountText.text = "₦$amount"


        /*    val rawResId = when (it!!.responseCode) {
                "P01" -> R.raw.pending_ani
                "00" -> R.raw.success
                else -> R.raw.failed
            }*/
            //biding.animationView.setAnimation(rawResId)

            when (type) {
                "0" -> {

                    biding.oneView.visibility = View.VISIBLE
                    biding.twoView.visibility = View.GONE

                }
                else -> {
                    biding.oneView.visibility = View.GONE
                    biding.twoView.visibility = View.VISIBLE
                }
            }

            if(it?.transactionType in listOf("NIP Transaction", "VAS Transaction","Widerpay Transfer Account") ){

            }
            if(it?.transactionType in listOf("NIP Transaction","Widerpay Transfer Account")){

            }


        }catch (ex:Exception){
            Log.d(ContentValues.TAG, ex.message.toString())
        }
    }

    private fun runOnUiThread(action: () -> Unit) {
        Handler(Looper.getMainLooper()).post(action)
    }

    private fun goActivity(){
        try{
            if(!pageName.isNullOrBlank()){
                pageName.let {
                    val intent = Intent(this, Class.forName(pageName))
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                    finish()
                }
            }else{finish()}
        }catch (ex:Exception){}
    }

    private fun showReceiptDialog(his: TransactionOnline){
        try{
            if (progressDialog != null)  progressDialog.stop()
            val alert = OkDialog()
            val responseCode = "505"
            val title = when (responseCode) {
                "00" -> "Payment Approved"
                "P01" -> "Payment Pending"
                else -> "Payment Failed"
            }
            val msg = when (responseCode) {
                "00" -> "Your transaction was successful."
                "P01" -> "Your transaction is pending."
                else -> "Your transaction failed."
            }
            val boxImage = when (responseCode) {
                "00" -> R.drawable.approved_trx
                "P01" -> R.drawable.pending_trx
                else -> R.drawable.failed_trx
            }
            val titleColor =
                when (responseCode) {
                    "00" -> R.color.green
                    else -> R.color.red
                }
            val messageColor = R.color.black
            alert.showDialog(this,boxImage, msg,"", title,"View Receipt",titleColor, messageColor, object :
                DialogOkBoxCallBackInterface {
                override fun onOkClick() {
                    //showDashboard(activityName)
                    var intent = Intent(this@PaymentReceiptOnlineActivity, PaymentReceiptActivity::class.java)
                    intent.putExtra(WPConvars.receipt, his)
                    intent.putExtra(WPConvars.receipt_view_type, "1")
                    startActivity(intent)
                    finish()
                }

            })
        }catch (ex:Exception){}



    }

    private fun copyToClipboard(text: String?, flag: Int) {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.HONEYCOMB) {
            val clipBoard =  this@PaymentReceiptOnlineActivity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipBoard.text = text
        } else {
            val clip = ClipData.newPlainText("Copied Text", text)
            val clipboard2 = this@PaymentReceiptOnlineActivity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard2.setPrimaryClip(clip)
        }
        Toast.makeText(this,"Token code copied", Toast.LENGTH_SHORT).show()
    }
}