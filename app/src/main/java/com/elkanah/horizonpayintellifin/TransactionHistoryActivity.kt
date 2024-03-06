package com.elkanah.horizonpayintellifin

import android.app.DatePickerDialog
import android.content.Intent
import android.content.res.Resources
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.elkanah.horizonpayintellifin.adapters.TransactionHistoryAdapter
import com.elkanah.horizonpayintellifin.callbackinterface.HistoryItemCallBackInterface
import com.elkanah.horizonpayintellifin.databinding.ActivityTransactionHistoryBinding
import com.elkanah.horizonpayintellifin.etlutil.CustomProgressDialog
import com.elkanah.horizonpayintellifin.factory.TransactionsFactory
import com.elkanah.horizonpayintellifin.models.POSTransactionResponse
import com.elkanah.horizonpayintellifin.models.WPConvars
import com.elkanah.horizonpayintellifin.repository.DashboardRepository
import com.elkanah.horizonpayintellifin.viewmodels.TransactionsViewModel
import com.elkanah.horizonpayintellifin.viewmodels.viewModelEvent.VMEvent
import java.text.SimpleDateFormat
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

        biding.transactionLayoutOne.rrnTid.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {}
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
        })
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
                    //transHistory.realAmount = 2000.00; transHistory.amount = "2000"
                    transHistory.amount = transHistory.realAmount?.toString() ?: transHistory.amount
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
                    if(!transactionViewModel.startDate.value.isNullOrBlank() && !transactionViewModel.endDate.value.isNullOrBlank()){
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val startDate = sdf.parse(transactionViewModel.startDate.value)
                        val endDate = sdf.parse(transactionViewModel.endDate.value)

                        if (endDate.before(startDate)) {
                            toastMessage("End date is earlier than start date.")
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
          val filteredlist: ArrayList<POSTransactionResponse> = ArrayList<POSTransactionResponse>()

          // running a for loop to compare elements.
          for (item in listofVewHistoryTransac!!) {
          if(!item.rrn.isNullOrBlank()){
              if (item.rrn?.lowercase(Locale.getDefault())!!.contains(text.lowercase(Locale.getDefault()))) {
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