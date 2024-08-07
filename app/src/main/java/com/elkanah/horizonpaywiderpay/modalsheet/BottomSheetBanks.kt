package com.elkanah.horizonpaywiderpay.modalsheet

import android.content.Context
import android.content.res.Resources
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatButton
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.lifecycle.*
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.adapters.BankAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.BankItemCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.BottomSheetListener
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.repository.MasterRespository
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch
import java.util.*

class BottomSheetBanks(private val contex:Context, private var adapter: BankAdapter, private var myListData: kotlin.collections.List<Banks_entity>) : BottomSheetDialogFragment() ,
    BankItemCallBackInterface {


    private var recyclerView: RecyclerView? = null
    var v: View? = null
    var bottomSheetInternal: View? = null
    var d: BottomSheetDialog? = null
    private lateinit var repo: MasterRespository
    private val progressDialog by lazy { CustomProgressDialog(contex) }
    private lateinit var mproxy: DashboardRepository
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<View>

    var listener: BottomSheetListener? = null




    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        v = inflater.inflate(R.layout.bottom_sheet_banks, container, false )
        dialog!!.setOnShowListener { dialog ->
            d = dialog as BottomSheetDialog
            bottomSheetInternal = d!!.findViewById(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetInternal!!)
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetBehavior.isDraggable = false
        }
        repo = MasterRespository(v!!.context)
        mproxy = DashboardRepository(v!!.context)
        val close_button = v!!.findViewById<ImageView>(R.id.close_icon)
        close_button.setOnClickListener { dismiss() }
        val refreshList = v!!.findViewById<AppCompatButton>(R.id.refresh_list)
        recyclerView = v!!.findViewById(R.id.recyclerView)
        recyclerView?.setHasFixedSize(true)
        recyclerView?.layoutManager = LinearLayoutManager(v!!.context)
        recyclerView?.adapter = adapter
        val searchField = v!!.findViewById<EditText>(R.id.search_field)
        searchField.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {}
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
        })
        refreshList.setOnClickListener(){ v ->
        lifecycleScope.launch {
            try {
                showProgressBar("Please wait...",1); repo.refreshBanks()// The coroutine has completed successfully
            } catch (e: Exception) {// An exception was thrown //Log.e(TAG, "Error refreshing banks: ${e.message}")
            } finally {
                // This code will be executed when the coroutine is done
                getBanks()
             }
           }
        }
        ///configureOnClickRecyclerView()
        return v
    }

    private fun setAdapter(adapter: BankAdapter) {
        this.adapter = adapter
    }

    private fun setMyListData(myListData: List<Banks_entity>) {
        this.myListData = myListData
    }

    private fun filter(text: String) {
        // creating a new array list to filter our data.
        val filteredlist: ArrayList<Banks_entity> = ArrayList<Banks_entity>()

        // running a for loop to compare elements.
        for (item in myListData) {
            // checking if the entered string matched with any item of our recycler view.
            if (item.bankname.lowercase(Locale.getDefault()).contains(text.lowercase(Locale.getDefault()))) {
                // if the item is matched we are
                // adding it to our filtered list.
                filteredlist.add(item)
            }
        }
        if (filteredlist.isEmpty()) {
            // if no item is added in filtered list we are
            // displaying a toast message as no data found.
            Toast.makeText(v!!.context, "No Data Found..", Toast.LENGTH_SHORT).show()
        } else {
            // at last we are passing that filtered
            // list to our adapter class.
            adapter.filterList(filteredlist)

            //keep fullscreen
            val layout = d!!.findViewById<CoordinatorLayout>(R.id.main_parent)!!
            layout.minimumHeight = Resources.getSystem().displayMetrics.heightPixels
        }
    }



    override fun onAttach(context: Context) {
        super.onAttach(context)
        try {
           // mOnInputListener = activity as OnInputListener?
        } catch (e: ClassCastException) {
            //Log.e(TAG, "onAttach: ClassCastException: "+ e.getMessage());...
        }
    }

    fun showDialog() {
        val bottomSheet = BottomSheetDialog(requireActivity())
        val bottomSheetBehavior: BottomSheetBehavior<View>
        val bottomSheetView: View =
            LayoutInflater.from(requireActivity()).inflate(R.layout.bottom_sheet_banks, null)
        bottomSheet.setContentView(bottomSheetView)
        bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetView.parent as View)
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        val layout = bottomSheet.findViewById<CoordinatorLayout>(R.id.main_parent)!!
        layout.minimumHeight = Resources.getSystem().displayMetrics.heightPixels
        bottomSheet.show()
    }

    override fun ItemClick(bankItem: Banks_entity?) {
        dismiss()
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }

    private fun getBanks(){
        lifecycleScope.launch {
            try {
                val mresponse = mproxy.getBanks()
                if (mresponse != null){
                    val adapter = BankAdapter(mresponse, object: BankItemCallBackInterface {
                        override fun ItemClick(bankItem: Banks_entity?) {
                            listener?.onBankItemClicked(bankItem)
                            bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
                        }
                    })
                    setMyListData(mresponse)
                    setAdapter(adapter)
                    recyclerView?.adapter = adapter
                    showProgressBar("Done",0)
                    //bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
                    Toast.makeText(v!!.context, "Bank list refreshed.", Toast.LENGTH_SHORT).show()
                }
            }
            catch (e: NoConnectivityException){
                e.let { }
            }catch (e:Exception){
                e.let { }
            }
        }

    }
}