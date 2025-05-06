package com.elkanah.horizonpaywiderpay

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.RemoteException
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import com.elkanah.horizonpaywiderpay.bean.BackEndRequest
import com.elkanah.horizonpaywiderpay.bean.PaymentCardDetectMode
import com.elkanah.horizonpaywiderpay.databinding.ActivityMainBinding
import com.elkanah.horizonpaywiderpay.dialog.AppSelectDialog
import com.elkanah.horizonpaywiderpay.pay.*
import com.elkanah.horizonpaywiderpay.services.MyForegroundService
import com.google.firebase.FirebaseApp
import com.horizonpay.smartpossdk.aidl.emv.CandidateAID
import com.horizonpay.smartpossdk.aidl.emv.IAidlEmvL2
import com.horizonpay.smartpossdk.aidl.pinpad.IAidlPinpad

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding

    var mEmvL2: IAidlEmvL2? = null
    private var mPinPad: IAidlPinpad? = null
    private var isSupport = false
    private val handler = Handler(Looper.getMainLooper())
    private var payProcessor: PayProcessor? = null
    private var amount:Long  = 0
    private var msg: String = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        val navController = findNavController(R.id.nav_host_fragment_content_main)
        appBarConfiguration = AppBarConfiguration(navController.graph)
        setupActionBarWithNavController(navController, appBarConfiguration)


        try {
            handler!!.postDelayed({
                mEmvL2 = DeviceHelper.getEmvHandler()
                mPinPad = DeviceHelper.getPinpad()
                isSupport = mEmvL2!!.isSupport


                Log.d("HorizonPayCoraPay", isSupport.toString())
                //Log.d("HorizonPayCoraPay", "EMV" + DeviceHelper.getSysHandle().model)
                Log.d("HorizonPayCoraPay", "EMV" + mEmvL2);


            }, 3000)


        } catch (e: RemoteException) {
            e.printStackTrace()
        }

        binding.fab.setOnClickListener { view ->
            amount = "1200".toLong()
            payProcessor = PayProcessor()
            payProcessor!!.pay(amount, processorListener)
            Log.d("HorizonPayCoraPay", "Amount is " + amount)
            /*Snackbar.make(view, isSupport.toString(), Snackbar.LENGTH_LONG)
                .setAction("Action", null).show()*/
        }

    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        return when (item.itemId) {
            R.id.action_settings -> true
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration)
                || super.onSupportNavigateUp()
    }
    private val processorListener: PayProcessor.PayProcessorListener = object : PayProcessor.PayProcessorListener {
        override fun onRetry(retryFlag: Int) {
            if (retryFlag == 0) {
                Log.d("HorizonPayCoraPay", "Please insert card: ")
            } else {
                Log.d("HorizonPayCoraPay", "onRetry ")
                //showResult(textView, ">>>onRetry")
            }
        }

        override fun onCardDetected(cardReadMode: CardReadMode, creditCard: CreditCard) {
            //showResult(textView, ">>>onCardDetected: $cardReadMode")
            when (cardReadMode) {
                CardReadMode.SWIPE -> {
                    val builder = StringBuilder()
                    builder.append(
                        """
                        -----------
                        Card: ${creditCard.getCardNumber()}
                        """.trimIndent()
                    )
                    builder.append(
                        """
                        
                        Expiry Date: ${creditCard.getExpireDate()}
                        """.trimIndent()
                    )
                    builder.append(
                        """
                        
                        CardholderName: ${creditCard.getHolderName()}
                        """.trimIndent()
                    )
                    builder.append(
                        """
                        
                        CardSequenceNumber: ${creditCard.getCardSequenceNumber()}
                        """.trimIndent()
                    )
                    builder.append(
                        """
                        
                        Track1: ${creditCard.getMagData().getTrack1()}
                        """.trimIndent()
                    )
                    builder.append(
                        """
                        
                        Track2: ${creditCard.getMagData().getTrack2()}
                        """.trimIndent()
                    )
                    builder.append("-------------------\n")
                    //showResult(textView, "" + builder.toString())
                    payProcessor!!.magCardInputPIN(creditCard.getCardNumber())
                }
                CardReadMode.CONTACT, CardReadMode.CONTACTLESS -> {}
                else -> {}
            }
        }

        override fun confirmApplicationSelection(candidateList: List<CandidateAID>): CandidateAID? {
            var selectedIndex = 0
            try {
                selectedIndex = AppSelectDialog(this@MainActivity, candidateList).call()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            //showResult(textView, ">>>confirmApplicationSelection:" + candidateList[selectedIndex].aid)
            return candidateList[selectedIndex]
        }

        override fun onPerformOnlineProcessing(creditCard: CreditCard): OnlineRespEntitiy? {
           // showResult(textView, ">>>onPerformOnlineProcessing:")
            val request: BackEndRequest.TransRequest.BankTransInfoRequest =   BackEndRequest.TransRequest.BankTransInfoRequest()
            request.CardDetectMode = PaymentCardDetectMode.ICC
            request.CardNo = creditCard.getCardNumber()
            request.CardExpDate = creditCard.getExpireDate()
            request.CardSN = creditCard.getCardSequenceNumber()
            request.CardHolderName = creditCard.getHolderName()
            request.CardFallback = false
            request.MsgAmount = amount.toString()
            request.MsgCurrencyCode = "566"
            if (creditCard.getMagData() != null) {
//                request.msgTk1 = creditCard.getMagData().getTrack1();
                request.msgTk2 = creditCard.getMagData().getTrack2()
            }
            if (creditCard.getEmvData() != null) {
                request.msgTk1 = creditCard.getEmvData().getTrack1()
                request.msgTk2 = creditCard.getEmvData().getTrack2()
                request.IccData = creditCard.getEmvData().getIccData()
            }
            //val response: BackEndResponse.BankTransInfoResponse = OnlineTxn(request)
            val entitiy = OnlineRespEntitiy()
            //            entitiy.setRespCode("05");
            entitiy.setRespCode("00")
            entitiy.setIccData("")
           /* if (response != null) {
                entitiy.setRespCode(response.getMsgRespCode())
                entitiy.setIccData(response.getIccData())
            }*/
           /* if ("00" == entitiy.getRespCode()) {
                onCompleted(APPROVED_BY_ONLINE, creditCard)
            } else {
                onCompleted(DECLINED_BY_ONLINE, creditCard)
            }*/
            return entitiy
        }

        override fun onCompleted(result: TransactionResultCode?, creditCard: CreditCard?) {
            val resultText = StringBuilder()
            /*when (result) {
                APPROVED_BY_OFFLINE -> resultText.append(APPROVED_BY_OFFLINE.toString())
                APPROVED_BY_ONLINE -> resultText.append(APPROVED_BY_ONLINE.toString())
                DECLINED_BY_OFFLINE -> resultText.append(TransactionResultCode.DECLINED_BY_OFFLINE.toString())
                DECLINED_BY_ONLINE -> resultText.append(DECLINED_BY_ONLINE.toString())
                DECLINED_BY_TERMINAL_NEED_REVERSE -> resultText.append(TransactionResultCode.DECLINED_BY_TERMINAL_NEED_REVERSE.toString())
                ERROR_TRANSCATION_CANCEL -> resultText.append(TransactionResultCode.ERROR_TRANSCATION_CANCEL.toString())
                ERROR_UNKNOWN -> resultText.append(TransactionResultCode.ERROR_UNKNOWN.toString())
            }
            showResult(textView, ">>>onCompleted :$resultText")
            showResult(textView, "" + EmvUtil.showEmvTransResult().toString())*/
            if (result == TransactionResultCode.APPROVED_BY_OFFLINE || result == TransactionResultCode.APPROVED_BY_ONLINE || result ==  TransactionResultCode.DECLINED_BY_OFFLINE || result == TransactionResultCode.DECLINED_BY_ONLINE){
                var mpinn = creditCard?.pin;
                var mpin = payProcessor?.dukptDecryptPin(creditCard?.pin)
                //Toast.makeText(this, "message", Toast.LENGTH_SHORT).show()

            }
            stopEmvProcess()
        }
    }
    private fun stopEmvProcess() {
        runOnUiThread {
           // button.setEnabled(true)
            try {
                mEmvL2!!.stopEmvProcess()
            } catch (e: RemoteException) {
                e.printStackTrace()
            } catch (e: NullPointerException) {
                e.printStackTrace()
            }
        }
    }



}