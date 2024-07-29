package com.elkanah.horizonpaywiderpay.modalsheet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.widget.LinearLayoutCompat
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterfacePrint
import com.google.android.material.bottomsheet.BottomSheetDialogFragment


class BottomSheetPrint(private val callback: DialogBoxCallBackInterfacePrint): BottomSheetDialogFragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val v = inflater.inflate(
            R.layout.bottom_sheet_print,
            container, false
        )

        val closeBtn = v.findViewById<ImageView>(R.id.close_btn)
        val lastBtn = v.findViewById<LinearLayoutCompat>(R.id.last_btn)
        val endSummaryBtn = v.findViewById<LinearLayoutCompat>(R.id.end_summary_btn)
        val endBtn = v.findViewById<LinearLayoutCompat>(R.id.end_btn)


        closeBtn.setOnClickListener { v ->
            callback?.onCancelClick()
            dismiss()
        }
        lastBtn.setOnClickListener { v ->
            callback?.onLastClick()
            dismiss()
        }
        endSummaryBtn.setOnClickListener { v ->
            callback?.onEndSummaryClick()
            //dismiss()
        }
        endBtn.setOnClickListener { v ->
            callback?.onEndClick()
            //dismiss()
        }

        return v
    }

}