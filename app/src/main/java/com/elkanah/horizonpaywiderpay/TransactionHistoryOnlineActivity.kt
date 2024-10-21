package com.elkanah.horizonpaywiderpay

import android.app.DatePickerDialog
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.elkanah.horizonpaywiderpay.adapters.TransactionHistoryAdapter
import com.elkanah.horizonpaywiderpay.adapters.TransactionHistoryOnlineAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.HistoryItemCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.HistoryOnlineItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivityTransactionHistoryBinding
import com.elkanah.horizonpaywiderpay.databinding.ActivityTransactionHistoryOnlineBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.TransactionsFactory
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.TransactionOnline
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.TransactionsViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import java.text.SimpleDateFormat
import java.util.ArrayList
import java.util.Calendar
import java.util.Locale

class TransactionHistoryOnlineActivity : AppCompatActivity() {
    private lateinit var transactionViewModel: TransactionsViewModel
    private lateinit var biding: ActivityTransactionHistoryOnlineBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""

    private var listofVewHistoryTransac:List<TransactionOnline>? = null
    private var vAdapter: TransactionHistoryOnlineAdapter? = null

    //
    val cldr = Calendar.getInstance()
    var day = cldr[Calendar.DAY_OF_MONTH]
    var month = cldr[Calendar.MONTH]
    var year = cldr[Calendar.YEAR]
    var picker: DatePickerDialog? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        biding = ActivityTransactionHistoryOnlineBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        transactionViewModel = ViewModelProvider(this, TransactionsFactory(repoMaster)).get(
            TransactionsViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmTransactions = transactionViewModel
        biding.lifecycleOwner = this

        initialisedActions()

        biding.transactionLayoutTwo.mainRecycler.setOnRefreshListener {
            refreshAction()
            biding.transactionLayoutTwo.mainRecycler.isRefreshing = false   // reset the SwipeRefreshLayout (stop the loading spinner)
        }

        biding.transactionLayoutOne.rrnTid.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {}
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
        })
    }

    private fun refreshAction() {
        transactionViewModel.getOnlineTransaction()
        initialisedActions()
    }


    private fun initialisedActions() {
        transactionViewModel.ViewTransactionHistoryOnline.observe(this){
            if(!it.isNullOrEmpty() && it.size > 1){
                biding.transactionLayoutTwo.emptyBox.visibility = View.GONE
                biding.transactionLayoutTwo.recyclerView?.visibility = View.VISIBLE
            }
            listofVewHistoryTransac = it
            vAdapter = listofVewHistoryTransac?.let { TransactionHistoryOnlineAdapter(it, object :
                HistoryOnlineItemCallBackInterface {
                override fun ItemClick(transHistory: TransactionOnline) {
                    //transHistory.realAmount = 2000.00; transHistory.amount = "2000"
                    //transHistory.transactionAmount = transHistory.realAmount?.toString() ?: transHistory.amount
                    var intent = Intent(this@TransactionHistoryOnlineActivity, PaymentReceiptOnlineActivity::class.java)

                   try{
                       if (!transHistory.transacTime.isNullOrEmpty()) {
                           // Input time format with milliseconds
                           val inputFormat = SimpleDateFormat("HH:mm:ss.SSSSSSS", Locale.getDefault())
                           // Output format with AM/PM
                           val outputFormat = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
                           val date = inputFormat.parse(transHistory.transacTime)
                           val formattedTime = outputFormat.format(date!!)
                           transHistory.transacTime = "${transactionViewModel.startDate.value} $formattedTime"
                       }
                   }catch (ex:Exception){

                   }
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
                    //toastMessage(year.toString() + "-" + (monthOfYear + 1) + "-" + dayOfMonth.toString() )
                    transactionViewModel.startDate.value = year.toString() + "-" + String.format("%02d", monthOfYear + 1)+ "-" + String.format("%02d", dayOfMonth)
                }, year, month, day)
                picker!!.show()
            }
            2 -> {

                picker = DatePickerDialog(root.context, { view, year, monthOfYear, dayOfMonth -> biding.transactionLayoutOne.dateTo.setText(dayOfMonth.toString() + "/" + (monthOfYear + 1) + "/" + year)
                    //toastMessage(year.toString() + "-" + (monthOfYear + 1) + "-" + dayOfMonth.toString() )
                    transactionViewModel.endDate.value = year.toString() + "-" + String.format("%02d", monthOfYear + 1) + "-" + String.format("%02d", dayOfMonth)
                }, year, month, day)
                picker!!.show()
            }
            3 -> {
                try{
                    if(!transactionViewModel.startDate.value.isNullOrBlank()){
                        transactionViewModel.endDate.value = transactionViewModel.startDate.value
                    }
                    if(!transactionViewModel.startDate.value.isNullOrBlank() && !transactionViewModel.endDate.value.isNullOrBlank()){
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val startDate = sdf.parse(transactionViewModel.startDate.value)
                        val endDate = sdf.parse(transactionViewModel.endDate.value)


                        if (endDate.before(startDate)) {
                            refreshAction()
                            //toastMessage("End date is earlier than start date.")
                        } else {
                            refreshAction()
                            //toastMessage("End date is not earlier than start date.")
                        }
                    }else{
                        toastMessage("Please select valid dates and try again.")
                    }
                }catch (ex:Exception){}
            }
        }
    }

    private fun filter(text: String) {
        try{
            // creating a new array list to filter our data.
            val filteredlist: ArrayList<TransactionOnline> = ArrayList<TransactionOnline>()

            // running a for loop to compare elements.
            for (item in listofVewHistoryTransac!!) {
                if(!item.transactionType.isNullOrBlank()){
                    if (item.transactionType?.lowercase(Locale.getDefault())!!.contains(text.lowercase(Locale.getDefault()))) {
                        filteredlist.add(item)
                    }
                }
            }
            if (filteredlist.isEmpty() && text.length >= 2) {
                toastMessage("No Data Found..")
                biding.transactionLayoutTwo.emptyBox.visibility = View.VISIBLE
                biding.transactionLayoutTwo.recyclerView?.visibility = View.GONE
            } else {
                biding.transactionLayoutTwo.emptyBox.visibility = View.GONE
                biding.transactionLayoutTwo.recyclerView?.visibility = View.VISIBLE
                vAdapter?.filterList(filteredlist)
                biding.transactionLayoutTwo.recyclerView?.adapter = vAdapter
                biding.transactionLayoutTwo.recyclerView?.setHasFixedSize(true)
                biding.transactionLayoutTwo.recyclerView?.setLayoutManager(LinearLayoutManager(this))
            }
        }catch (ex:Exception){
            var err = ex.message
        }
    }

}