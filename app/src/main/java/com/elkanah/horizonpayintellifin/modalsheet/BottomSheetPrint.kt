package com.elkanah.horizonpayintellifin.modalsheet

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.widget.LinearLayoutCompat
import androidx.core.content.ContextCompat
import com.elkanah.horizonpayintellifin.R
import com.google.android.material.bottomsheet.BottomSheetDialogFragment


class BottomSheetPrint: BottomSheetDialogFragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val v = inflater.inflate(
            R.layout.bottom_sheet_print,
            container, false
        )

        val closeBtn = v.findViewById<ImageView>(R.id.close_btn)
        val lastBtn = v.findViewById<LinearLayoutCompat>(R.id.last_btn)
        val endBtn = v.findViewById<LinearLayoutCompat>(R.id.end_btn)


        closeBtn.setOnClickListener { v ->
            dismiss()
        }
        lastBtn.setOnClickListener { v ->
            dismiss()
            try {
                Toast.makeText(
                    requireActivity(),
                    "Printing Last...",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: PackageManager.NameNotFoundException) {
                Toast.makeText(
                    requireActivity(),
                    "Error printing",
                    Toast.LENGTH_SHORT
                ).show()
                e.printStackTrace()
            }
        }
        endBtn.setOnClickListener { v ->
            dismiss()
            try {
                Toast.makeText(
                    requireActivity(),
                    "Printing...",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: PackageManager.NameNotFoundException) {
                Toast.makeText(
                    requireActivity(),
                    "Error printing",
                    Toast.LENGTH_SHORT
                ).show()
                e.printStackTrace()
            }
        }

        return v
    }

}