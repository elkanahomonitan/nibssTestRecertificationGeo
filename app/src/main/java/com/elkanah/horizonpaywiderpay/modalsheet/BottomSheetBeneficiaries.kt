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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.adapters.BeneficiariesAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.BeneficiariesItemCallBackInterface
import com.elkanah.horizonpaywiderpay.models.CustomerAccountDetail
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.util.*


class BottomSheetBeneficiaries(private val adapter: BeneficiariesAdapter, private val myListData: kotlin.collections.List<CustomerAccountDetail>) : BottomSheetDialogFragment() ,
    BeneficiariesItemCallBackInterface {


    private var recyclerView: RecyclerView? = null
    var v: View? = null
    var bottomSheetInternal: View? = null
    var d: BottomSheetDialog? = null
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        v = inflater.inflate(R.layout.bottom_sheet_beneficiaries, container, false )
        dialog!!.setOnShowListener { dialog ->
            d = dialog as BottomSheetDialog
            bottomSheetInternal = d!!.findViewById(com.google.android.material.R.id.design_bottom_sheet)
            val bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetInternal!!)
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetBehavior.isDraggable = false
        }
        val close_button = v!!.findViewById<ImageView>(R.id.close_icon)
        close_button.setOnClickListener { dismiss() }
        val refreshList = v!!.findViewById<AppCompatButton>(R.id.refresh_list)
        recyclerView = v!!.findViewById(R.id.recyclerView)
        recyclerView?.setHasFixedSize(true)
        recyclerView?.setLayoutManager(LinearLayoutManager(v!!.context))

        recyclerView?.setAdapter(adapter)
        val searchField = v!!.findViewById<EditText>(R.id.search_field)
        searchField.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {}
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
        })
        ///configureOnClickRecyclerView()
        return v
    }

    private fun filter(text: String) {
        // creating a new array list to filter our data.
        val filteredlist: ArrayList<CustomerAccountDetail> = ArrayList<CustomerAccountDetail>()

        // running a for loop to compare elements.
        for (item in myListData) {
            // checking if the entered string matched with any item of our recycler view.
            if (item.accountName!!.lowercase(Locale.getDefault()).contains(text.lowercase(Locale.getDefault()))) {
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
            LayoutInflater.from(requireActivity()).inflate(R.layout.bottom_sheet_beneficiaries, null)
        bottomSheet.setContentView(bottomSheetView)
        bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetView.parent as View)
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        val layout = bottomSheet.findViewById<CoordinatorLayout>(R.id.main_parent)!!
        layout.minimumHeight = Resources.getSystem().displayMetrics.heightPixels
        bottomSheet.show()
    }

    override fun ItemClick(beneficiaryItem: CustomerAccountDetail?) {
        dismiss()
    }
}