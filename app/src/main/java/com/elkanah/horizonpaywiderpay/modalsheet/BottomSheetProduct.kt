package com.elkanah.horizonpaywiderpay.modalsheet

import android.app.Activity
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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.adapters.VasProductAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.BottomSheetListener
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.models.VasProductFromBiller
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.repository.MasterRespository
import com.elkanah.horizonpaywiderpay.viewmodels.TopupViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch
import java.util.*


class BottomSheetProduct(private val contex:Context,private val adapter: VasProductAdapter, private val myListData: kotlin.collections.List<VasProductFromBiller>) : BottomSheetDialogFragment() {
    private var recyclerView: RecyclerView? = null
    var v: View? = null
    var bottomSheetInternal: View? = null
    var d: BottomSheetDialog? = null

    private lateinit var repo: MasterRespository
    private val progressDialog by lazy { CustomProgressDialog(contex) }
    private lateinit var mproxy: DashboardRepository
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<View>

    var listener: BottomSheetListener? = null
    private lateinit var topupViewModel: TopupViewModel
    val activity = contex as? Activity
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        v = inflater.inflate(R.layout.bottom_sheet_select_product, container, false )
        dialog!!.setOnShowListener { dialog ->
            d = dialog as BottomSheetDialog
            bottomSheetInternal = d!!.findViewById(com.google.android.material.R.id.design_bottom_sheet)
            val bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetInternal!!)
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetBehavior.isDraggable = false
        }

        mproxy = DashboardRepository(v!!.context)
        topupViewModel = ViewModelProvider(requireActivity())[TopupViewModel::class.java]

        val close_button = v!!.findViewById<ImageView>(R.id.close_icon)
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
        if (activity != null && activity.localClassName != "ui.UtilityActivity") {
            refreshList.setOnClickListener(){ v ->
                lifecycleScope.launch {
                    try {
                        topupViewModel.populateProductItems(false)
                    } catch (e: Exception) {// An exception was thrown //Log.e(TAG, "Error refreshing banks: ${e.message}")
                    } finally {}
                }
            }

        }

        // Observe LiveData from ViewModel
        topupViewModel.isProductItemsUpdated.observe(viewLifecycleOwner) { isUpdated ->
            if (isUpdated) {
                //Toast.makeText(requireContext(), "List items refreshed.", Toast.LENGTH_SHORT).show()
            }
        }

        close_button.setOnClickListener { dismiss() }

        return v
    }

    private fun filter(text: String) {
        // creating a new array list to filter our data.
        val filteredlist: ArrayList<VasProductFromBiller> = ArrayList<VasProductFromBiller>()

        // running a for loop to compare elements.
        for (item in myListData) {
            // checking if the entered string matched with any item of our recycler view.
            if (item.productName.lowercase(Locale.getDefault()).contains(text.lowercase(Locale.getDefault()))) {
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
            //mOnInputListener = activity as OnInputListener?
        } catch (e: ClassCastException) {
            //Log.e(TAG, "onAttach: ClassCastException: "+ e.getMessage());...
        }
    }

}