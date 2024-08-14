package com.elkanah.horizonpaywiderpay.modalsheet

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import androidx.appcompat.widget.LinearLayoutCompat
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.TopupActivity
import com.elkanah.horizonpaywiderpay.TransferBankActivity
import com.elkanah.horizonpaywiderpay.UtilityActivity
import com.elkanah.horizonpaywiderpay.databinding.BottomSheetQuicklinkBinding
import com.elkanah.horizonpaywiderpay.models.Vas_Home_ButtonClick
import com.elkanah.horizonpaywiderpay.models.*
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment


class BottomSheetQuickLink: BottomSheetDialogFragment() {
    var v: View? = null
    var bottomSheetInternal: View? = null
    var d: BottomSheetDialog? = null
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {

        val binding = BottomSheetQuicklinkBinding.inflate(layoutInflater, container, false)
        v = binding.root
        dialog!!.setOnShowListener { dialog ->
            d = dialog as BottomSheetDialog
            bottomSheetInternal = d!!.findViewById(com.google.android.material.R.id.design_bottom_sheet)
            val bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetInternal!!)
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetBehavior.isDraggable = false
        }

        val closeBtn = v!!.findViewById<ImageView>(R.id.close_icon)
        val buyData = v!!.findViewById<LinearLayoutCompat>(R.id.buy_data)
        val airtimeTopup = v!!.findViewById<LinearLayoutCompat>(R.id.airtime_topup)

        val horizontalScrollView: HorizontalScrollView = binding.horizontalScrollView
        val gridLayout: GridLayout = binding.gridLayout
// Ensure the GridLayout measures its height
        gridLayout.post {
            val gridLayoutHeight = gridLayout.height
            val params = horizontalScrollView.layoutParams
            params.height = gridLayoutHeight
            horizontalScrollView.layoutParams = params
        }

        binding.closeIcon.setOnClickListener { v ->
            dismiss()
        }
        binding.buyData.setOnClickListener { v ->
            val intent = Intent(activity, TopupActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.AIRTIME_AND_DATA.name)
            intent.putExtra(WPConvars.pos_Interface_title, "Data Topup")
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        binding.airtimeTopup.setOnClickListener { v ->
            val intent = Intent(activity, TopupActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.TOP.name)
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        binding.electricityBill.setOnClickListener { v ->
            val intent = Intent(activity, UtilityActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.ELECTRIC_DISCO.name)
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        binding.cableTv.setOnClickListener { v ->
            val intent = Intent(activity, UtilityActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.PAY_TV.name)
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        binding.collectionsButton.setOnClickListener { v ->
            val intent = Intent(activity, UtilityActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.COLLECTION.name)
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        binding.transportButton.setOnClickListener { v ->
            val intent = Intent(activity, UtilityActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.TRANSPORT_TOLL_PAYMENT.name)
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        binding.bettingButton.setOnClickListener { v ->
            val intent = Intent(activity, UtilityActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.BETTING_AND_LOTTERY.name)
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        binding.churchButton.setOnClickListener { v ->
            val intent = Intent(activity, UtilityActivity::class.java)
            intent.putExtra(WPConvars.vas_determine_bottonClick, Vas_Home_ButtonClick.CHURCH_COLLECTION.name)
            startActivity(intent)
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }

        binding.fundTransfer.setOnClickListener { v ->
            startActivity(Intent(activity, TransferBankActivity::class.java))
            (activity as Activity).overridePendingTransition(R.anim.enter_animation, R.anim.exit_animation)
        }
        return v
    }

}