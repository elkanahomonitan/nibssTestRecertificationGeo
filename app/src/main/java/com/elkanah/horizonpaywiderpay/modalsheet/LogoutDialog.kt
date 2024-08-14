package com.elkanah.horizonpaywiderpay.modalsheet

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.Window
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.LogoutDialogBinding

class LogoutDialog {
    fun showDialog(activity: Activity?,message:String?, title:String?, callback: DialogBoxCallBackInterface?) {
        val dialog = Dialog(activity!!)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)
        val binding: LogoutDialogBinding = LogoutDialogBinding.inflate(LayoutInflater.from(activity))
        //binding.text_message = message
        dialog.setContentView(binding.root)
        binding.textMessage.text = message
        binding.textTitle.text = title
        binding.btnOk.setOnClickListener {v ->
            callback?.onOkClick()
            dialog.dismiss()
        }
        binding.btnCancel.setOnClickListener {v ->
            callback?.onCancelClcik()
            dialog.dismiss()
        }

        dialog.show()
    }

}