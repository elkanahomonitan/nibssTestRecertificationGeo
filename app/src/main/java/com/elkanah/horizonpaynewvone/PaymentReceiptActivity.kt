package com.elkanah.horizonpaynewvone

import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.RemoteException
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaynewvone.databinding.ActivityPaymentReceiptBinding
import com.elkanah.horizonpaynewvone.databinding.ActivitySettingsBinding
import com.elkanah.horizonpaynewvone.etlutil.CustomProgressDialog
import com.elkanah.horizonpaynewvone.factory.SelectAccountFactory
import com.elkanah.horizonpaynewvone.models.POSTransactionResponse
import com.elkanah.horizonpaynewvone.models.UssdResponseGetRef
import com.elkanah.horizonpaynewvone.models.WPConvars
import com.elkanah.horizonpaynewvone.repository.DashboardRepository
import com.elkanah.horizonpaynewvone.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaynewvone.viewmodels.viewModelEvent.VMEvent
import com.horizonpay.smartpossdk.aidl.printer.AidlPrinterListener
import com.horizonpay.smartpossdk.aidl.printer.IAidlPrinter
import com.horizonpay.smartpossdk.data.PrinterConst
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PaymentReceiptActivity : AppCompatActivity() {

    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivityPaymentReceiptBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""
    var printer: IAidlPrinter? = null
    private var response: POSTransactionResponse? = null
    private var pageName: String? = ""


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        biding = ActivityPaymentReceiptBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(
            SelectAccountViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmReceipt = posViewModel
        biding.lifecycleOwner = this

        try {
            printer = DeviceHelper.getPrinter()
        } catch (e: RemoteException) {
            e.printStackTrace()
        }

        pageName = intent.getStringExtra(WPConvars.pos_Interface_title)

        response = intent.getParcelableExtra<POSTransactionResponse>(WPConvars.receipt)
        initialisedActions()
        changeViewReceit(response)
        print(response)
        ShowMessage(response?.responseDescription!!)
        biding.printBtn.setOnClickListener{
            print(response)
        }

        biding.backBtn.setOnClickListener {
            goActivity()
        }
    }

    private fun initialisedActions() {
        posViewModel.modelToshowReceipt.value = response
        if(!response!!.amount.isNullOrBlank()){
            val amount = response!!.amount!!.toDouble()
            posViewModel.modelToshowReceipt.value!!.amount = String.format("%.2f", amount)
        }

        //posViewModel.modelToshowReceipt.value!!.amount =  String.format("%.2f", response!!.amount)
        posViewModel.oberservationModel.observe(this){
            changeViewReceit(it)
        }

        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG -> stopProgressDilogAndDisplayMessage(it.flagCode, it.textMessage)
                //is VMEvent.SHOW_RECEIPT -> showReceiptDialog(it.history)
                else -> {}
            }
        })
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {}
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

    private fun print(it: POSTransactionResponse?) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                //ShowMessage(it?.responseDescription!!)

                printer!!.printBmp(
                    true,
                    false,
                    repoMaster.generateTestBitmap(it!!),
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


    private fun changeViewReceit(it: POSTransactionResponse?) {
        try{
            val rawResId = when (it!!.responseCode) {
                "P01" -> R.raw.pending_ani
                "00" -> R.raw.success
                else -> R.raw.failed
            }
            biding.animationView.setAnimation(rawResId)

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
}