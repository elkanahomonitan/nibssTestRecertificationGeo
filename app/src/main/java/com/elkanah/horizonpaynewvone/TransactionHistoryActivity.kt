package com.elkanah.horizonpaynewvone

import android.app.DatePickerDialog
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.elkanah.horizonpaynewvone.adapters.TransactionHistoryAdapter
import com.elkanah.horizonpaynewvone.callbackinterface.HistoryItemCallBackInterface
import com.elkanah.horizonpaynewvone.databinding.ActivitySettingsBinding
import com.elkanah.horizonpaynewvone.databinding.ActivityTransactionHistoryBinding
import com.elkanah.horizonpaynewvone.etlutil.CustomProgressDialog
import com.elkanah.horizonpaynewvone.factory.SelectAccountFactory
import com.elkanah.horizonpaynewvone.factory.TransactionsFactory
import com.elkanah.horizonpaynewvone.models.POSTransactionResponse
import com.elkanah.horizonpaynewvone.models.UssdResponseGetRef
import com.elkanah.horizonpaynewvone.models.ViewTransactionHistory
import com.elkanah.horizonpaynewvone.models.WPConvars
import com.elkanah.horizonpaynewvone.repository.DashboardRepository
import com.elkanah.horizonpaynewvone.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaynewvone.viewmodels.TransactionsViewModel
import com.elkanah.horizonpaynewvone.viewmodels.viewModelEvent.VMEvent
import java.util.*

class TransactionHistoryActivity : AppCompatActivity() {
    private lateinit var transactionViewModel: TransactionsViewModel
    private lateinit var biding: ActivityTransactionHistoryBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""

    private var listofVewHistoryTransac:List<POSTransactionResponse>? = null
    private var vAdapter: TransactionHistoryAdapter? = null

    //
    val cldr = Calendar.getInstance()
    var day = cldr[Calendar.DAY_OF_MONTH]
    var month = cldr[Calendar.MONTH]
    var year = cldr[Calendar.YEAR]
    var picker: DatePickerDialog? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        biding = ActivityTransactionHistoryBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        transactionViewModel = ViewModelProvider(this, TransactionsFactory(repoMaster)).get(TransactionsViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmTransactions = transactionViewModel
        biding.lifecycleOwner = this

        initialisedActions()

        biding.transactionLayoutTwo.mainRecycler.setOnRefreshListener {
            refreshAction()
            biding.transactionLayoutTwo.mainRecycler.isRefreshing = false   // reset the SwipeRefreshLayout (stop the loading spinner)
        }
    }

    private fun refreshAction() {
        transactionViewModel.getLatest()
        initialisedActions()
    }

    private fun initialisedActions() {
        transactionViewModel.ViewTransactionHistory.observe(this){
            listofVewHistoryTransac = it
            vAdapter = listofVewHistoryTransac?.let { TransactionHistoryAdapter(it, object :
                HistoryItemCallBackInterface {
                override fun ItemClick(transHistory: POSTransactionResponse) {
                    var intent = Intent(this@TransactionHistoryActivity, PaymentReceiptActivity::class.java)
                    intent.putExtra(WPConvars.receipt, transHistory)
                    intent.putExtra(WPConvars.pos_Interface_title, "")
                    intent.putExtra(WPConvars.otp_key, transactionViewModel.customerPhonenumber.value)
                    startActivity(intent)
                    //Toast.makeText(requireContext(), "Selected Item is ${transHistory.local_reference} and ${transHistory.remote_reference} and ${transHistory.amount}", Toast.LENGTH_SHORT).show()
                }
            }) }

            biding.transactionLayoutTwo.recyclerView?.adapter = vAdapter
        }
        biding.transactionLayoutTwo.recyclerView?.setHasFixedSize(true)
        biding.transactionLayoutTwo.recyclerView?.setLayoutManager(LinearLayoutManager(this))

        transactionViewModel.viewModelEvent.observe(this){
            when(it)
            {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.ALERTDIALOG -> showAlertDialog(it.message, it.flag)
                else -> {}
            }
        }

    }

    private fun showAlertDialog(message: String, flag: Int?) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }
    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }


    override fun onDestroy() {
        super.onDestroy()
        vAdapter = null
    }

    override fun onStart() {
        super.onStart()
        refreshAction()
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            1 -> {
                //"Date from"
                picker = DatePickerDialog(root.context, { view, year, monthOfYear, dayOfMonth -> biding.transactionLayoutOne.dateFrom.setText(dayOfMonth.toString() + "/" + (monthOfYear + 1) + "/" + year)
                    toastMessage(dayOfMonth.toString() + "/" + (monthOfYear + 1) + "/" + year)
                }, year, month, day)
                picker!!.show()
            }
            2 -> {
                picker = DatePickerDialog(root.context, { view, year, monthOfYear, dayOfMonth -> biding.transactionLayoutOne.dateTo.setText(dayOfMonth.toString() + "/" + (monthOfYear + 1) + "/" + year) }, year, month, day)
                picker!!.show()
            }
        }
    }


}