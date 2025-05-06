package com.elkanah.horizonpaywiderpay

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.elkanah.horizonpaywiderpay.databinding.ActivityPurchaseBinding
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.SalesReceiptFactory
import com.elkanah.horizonpaywiderpay.factory.SelectAccountFactory
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog
import com.elkanah.horizonpaywiderpay.models.*
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.services.BroadcastReceiverManager
import com.elkanah.horizonpaywiderpay.services.WebSocketManager
import com.elkanah.horizonpaywiderpay.viewmodels.MessageViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.SalesReceiptViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class PurchaseActivity : AppCompatActivity() {
    ///My Comment 234
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivityPurchaseBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private lateinit var textView: TextView
    private lateinit var banks: List<Banks_entity>

    private val progressDialog by lazy { CustomProgressDialog(this) }

    private var AL: ArrayList<HashMap<String, Any>> = ArrayList()
    private lateinit var messageViewModel: MessageViewModel
    private var msg: String = ""
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var sharedPref: SharedPreferences
    private var transactionType: String = ""
    private var  amount:String ="0"
    private lateinit var salesRepoMaster: InventoryRepository
    private lateinit var salesReceiptViewModel: SalesReceiptViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //setContentView(R.layout.activity_purchase)

        biding = ActivityPurchaseBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(
            this,
            SelectAccountFactory(repoMaster)
        ).get(SelectAccountViewModel::class.java)

        salesRepoMaster = InventoryRepository(this)
        salesReceiptViewModel = ViewModelProvider(
            this,
            SalesReceiptFactory(salesRepoMaster)
        ).get(SalesReceiptViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmSelectAccount = posViewModel
        biding.lifecycleOwner = this

        sharedPref = this.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)

        amount = intent.getStringExtra("amount") ?: "0"
        transactionType = intent.getStringExtra(WPConvars.transactionType) ?: ""
        Log.e("CartManager", "Transaction Type: $transactionType")
        if (amount != null) {
            //posViewModel.setAmount("200", "63463646346364")
            updateUIWithMessage(amount)
        } else {
            //I alway change this section inorder to test
            //posViewModel.setAmount("2", "63463646346364")
            updateUIWithMessage("0")
        }

        initialisedActions()

        mediaPlayer = MediaPlayer.create(this, R.raw.click_sound)
        if (mediaPlayer?.isPlaying == true) {
            //mediaPlayer?.stop() //mediaPlayer?.prepare()
        } else { //mediaPlayer?.start()
        }

    }

    private fun initialisedActions() {
        posViewModel.viewModelEvent.observe(this, Observer {
            when (it) {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_LONG).show()
                }

                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG -> stopProgressDilogAndDisplayMessage(
                    it.flagCode,
                    it.textMessage
                )

                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYRESPONSE -> stopProgressDilogAndDisplayReceipt(
                    it.flagCode,
                    it.response
                )
                //is VMEvent.SHOW_RECEIPT -> showReceiptDialog(it.history)
                is VMEvent.PROCESSDONEDIALOG -> processDone(it.messageone, it.messagetwo)
                else -> {}
            }
        })
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when (flag) {
            1 -> {
                val intent = Intent(this, SettingsActivity::class.java)
                //intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
            }

            2 -> {}
            else -> {}
        }
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when (flag) {
            1 -> {
                progressDialog.start(message); BroadcastReceiverManager.setIsProcessing(true)
            }

            0 -> {
                progressDialog.stop(); BroadcastReceiverManager.setIsProcessing(false)
            }

            else -> {}
        }
    }

    private fun stopProgressDilogAndDisplayMessage(flagCode: Int?, textMessage: String?) {
        if (progressDialog != null) {
            progressDialog.stop()
        }
        BroadcastReceiverManager.setIsProcessing(false)
        if (textMessage != null) {
            failedResponse(POSTransactionResponse(), textMessage)
        }
    }

    private fun stopProgressDilogAndDisplayReceipt(
        flagCode: Int?,
        response: POSTransactionResponse
    ) {
        try {
            if (progressDialog != null) {
                progressDialog.stop()
            }
            BroadcastReceiverManager.setIsProcessing(false)
            if (response.amount.isNullOrBlank()) response.amount = "0"
            if (progressDialog != null) progressDialog.stop()
            if (response.amount.isNullOrBlank()) response.amount = "0"
            if (response.rrn.isNullOrBlank()) response.rrn = "0"
            if (!response.responseDescription.isNullOrBlank() && !response.amount.isNullOrBlank() && !response.rrn.isNullOrBlank()) {
                showReceiptDialog(response)
                runOnUiThread {
                    updateUIWithMessage("0")
                    repoMaster.sharedPreferencesManager.saveString(WPConvars.previous_amount, "0")
                }
                lifecycleScope.launch {
                    val description = response.responseDescription;
                    val rrn = response.rrn
                    if (!description.isNullOrEmpty() && !rrn.isNullOrEmpty()) {
                        //repoMaster.logOnlineFB(rrn + "_" + description, 0, "POSTransactionResponse")
                    }
                }
                /*               var intent = Intent(this@PurchaseActivity, PaymentReceiptActivity::class.java)
                               intent.putExtra(WPConvars.receipt, response)
                               intent.putExtra(WPConvars.receipt_view_type, "1")
                               startActivity(intent)
                               finish()*/

            } else {
                failedResponse(response, "")
            }
        } catch (ex: Exception) {
        }
    }

    private fun processDone(balance: String, pan: String) {
        try {
            if (progressDialog != null) {
                progressDialog.stop()
            }
            if (!balance.isNullOrBlank()) {
                val alert = OkDialog()
                val boxImage = R.drawable.ic_naira
                val titleColor = R.color.purple
                val messageColor = R.color.black
                val message = balance;
                val title = posViewModel?.accountBalanceTitle?.value  //"Account Balance"
                val panMasked = "Masked PAN:\n$pan"
                alert.showDialog(
                    this,
                    boxImage,
                    message,
                    panMasked,
                    title,
                    "OK",
                    titleColor,
                    messageColor,
                    object :
                        DialogOkBoxCallBackInterface {
                        override fun onOkClick() {
                            //showDashboard(activityName)
                            finish()
                        }

                    })
            }
        } catch (ex: Exception) {
        }
        // if(!message.isNullOrBlank()){Toast.makeText(this, message, Toast.LENGTH_SHORT).show()}
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    fun showSnack(view: View, msg: String) {
        val duration = Snackbar.LENGTH_SHORT
        Snackbar.make(view, msg, duration).show()
    }

    private fun updateUIWithMessage(message: String) {
        if (repoMaster.isNumericOrDouble(message)) {

            GlobalScope.launch(Dispatchers.IO) {
                withContext(Dispatchers.Main) {
                    val paymentRef = sharedPref.getString(WPConvars.payment_ref, "0")
                    posViewModel.setAmount(message, paymentRef)
                    //println("updateUIWithMessage Setting amount ${message + "--" + paymentRef}")
                }
            }

        } else {
            showSnack(biding.mainme, message)
        }
    }

    private fun showDialog(msg: String) {

        try {
            val alert = OkDialog()
            val boxImage = R.drawable.failed_trx
            val title = "Information"
            val titleColor = R.color.green
            val messageColor = R.color.black
            alert.showDialog(
                this,
                boxImage,
                msg,
                "",
                title,
                "OK",
                titleColor,
                messageColor,
                object :
                    DialogOkBoxCallBackInterface {
                    override fun onOkClick() {
                        //showDashboard(activityName)
                    }

                })
            if (progressDialog != null) progressDialog.stop()
        } catch (ex: Exception) {
        }

    }

    private fun showReceiptDialog(his: POSTransactionResponse) {
        try {
            if (progressDialog != null) progressDialog.stop()
            val alert = OkDialog()
            val responseCode = his.responseCode
            var title = when (responseCode) {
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

            val transactionData = when (responseCode) {
                "00" -> "Transaction Successful"
                "P01" -> "Transaction Pending"
                else -> "Transaction Failed"
            }

            if (transactionType.isNotEmpty() && transactionType.equals(TransactionType.INVENTORY.name)) {
                title = "Order Receipt"
            }

            if(transactionType.isNotEmpty() && transactionType.equals(TransactionType.INVENTORY.name)) {
                progressDialog.start("Processing...")
                val cartItems = CartManager.getCart()
                val discount = intent.getDoubleExtra(WPConvars.transactionDiscount, 0.0)
                val transactionType = intent.getStringExtra(WPConvars.transactionType) ?: "Unknown"

                //save to db if inventory
                //salesReceiptViewModel.salesData.value?.paymentResponse = transactionData
                //receiptViewModel.salesData.value?.totalAmount = tot_amount

                val amt = intent.getStringExtra("amount") ?: "0"
                val amountPaid = amt.toDoubleOrNull() ?: 0.0
                salesReceiptViewModel.salesData.value?.amountPaid = amountPaid
                salesReceiptViewModel.salesData.value?.discount = discount
                salesReceiptViewModel.salesData.value?.paymentResponse = transactionData
                salesReceiptViewModel.salesData.value?.paymentMethod = "POS"
                salesReceiptViewModel.salesData.value?.paymentStatus = ""
                salesReceiptViewModel.cartItem.value = cartItems

                salesReceiptViewModel.addNewSales()

            }
            alert.showDialog(
                this,
                boxImage,
                msg,
                "",
                title,
                "View Receipt",
                titleColor,
                messageColor,
                object :
                    DialogOkBoxCallBackInterface {
                    override fun onOkClick() {
                        transactionType = intent.getStringExtra(WPConvars.transactionType) ?: "Unknown"
                        if(transactionType.isNotEmpty() && transactionType.equals(TransactionType.INVENTORY.name)){

                            val amt  = amount?.toDoubleOrNull()
                            //val amount = intent.getDoubleExtra("amount", 0.0)
                            Log.e("CartManager", "Transaction Type: $transactionType")
                            Log.e("CartManager", "Amount: $amount")

                            // Simulate a successful payment (replace with actual payment logic)
                            // For demo purposes, we'll assume the payment is successful
                            val discount = intent.getDoubleExtra(WPConvars.transactionDiscount, 0.0) // Pass discount if available
                            val intent = Intent(this@PurchaseActivity, OrderReceiptActivity::class.java).apply {
                                putExtra("amount", amt)
                                putExtra("saleData", Gson().toJson(salesReceiptViewModel.salesData.value))
                                putExtra(WPConvars.transactionData, transactionData)
                                putExtra(WPConvars.transactionDiscount, discount)
                                putExtra(WPConvars.transactionType, TransactionType.POS.name)
                            }
                            startActivity(intent)
                            finish()
                        }else{
                            //showDashboard(activityName)
                            var intent =
                                Intent(this@PurchaseActivity, PaymentReceiptActivity::class.java)
                            intent.putExtra(WPConvars.receipt, his)
                            intent.putExtra(WPConvars.receipt_view_type, "1")
                            startActivity(intent)
                            finish()
                        }

                    }

                })

        } catch (ex: Exception) {
        }


    }

    private fun failedResponse(response: POSTransactionResponse, textMsg: String) {
        try {
            val amt = sharedPref.getString(WPConvars.previous_amount, "0")
            val payref = sharedPref.getString(WPConvars.payment_ref, "0")
            val textMessage = response.responseDescription ?: textMsg
            val failedResponse = POSTransactionResponse()
            failedResponse.accountType = response.accountType ?: "00"
            failedResponse.responseCode = response.responseCode ?: "X01"
            failedResponse.responseDescription = response.responseDescription ?: textMsg
            failedResponse.rrn = response.rrn ?: "000000000000"
            failedResponse.amount = amt
            failedResponse.transRef = payref

            //sendToWeb(failedResponse, textMessage!!,false)
            //showMessage(textMessage!!)
            showDialog(textMessage!!)
            //updateUIWithMessage("0")
            showSnack(biding.mainme, textMessage)
        } catch (ex: Exception) {
        }
    }

    private fun sendToWeb(response: POSTransactionResponse?, msg: String, flag: Boolean) {
        val webSocketManager = WebSocketManager.getInstance()
        //Send to web
        if (webSocketManager.isWebSocketConnected()) {

            val deviceSN =
                repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.device_serial, "")
            val jsonMsgData = Gson().toJson(response)
            val webSocketMessage = WebSocketMessage("join", deviceSN, jsonMsgData)
            val jsonMessage = Gson().toJson(webSocketMessage)
            webSocketManager.sendMessage(jsonMessage)

        } else {
            showSnack(biding.mainme, "Not connected to server.")
        }
    }

    private fun runOnUiThread(action: () -> Unit) {
        Handler(Looper.getMainLooper()).post(action)
    }

    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        if (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) {
            posViewModel.startPOSTransaction()
            return true
        }
        return super.dispatchKeyEvent(event)
    }


}