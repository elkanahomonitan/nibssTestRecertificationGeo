package com.elkanah.horizonpaywiderpay.modalsheet

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.UpdateDialogBinding
import com.elkanah.horizonpaywiderpay.models.AppUpdateType


class UpdateDialog {
    var dialog: Dialog? = null
    fun showDialog(activity: Activity?, vappUpdate: AppUpdateType?, message:String?, title:String?, callback: DialogBoxCallBackInterface?) {
        dialog = Dialog(activity!!)
        dialog!!.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog!!.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog!!.setCancelable(false)
        val binding: UpdateDialogBinding = UpdateDialogBinding.inflate(LayoutInflater.from(activity))
        //binding.text_message = message
        dialog!!.setContentView(binding.root)
        binding.textMessage.text = message
        binding.textTitle.text = title
        if (vappUpdate == AppUpdateType.FORCE) binding.btnCancel.visibility = View.GONE
        binding.btnOk.setOnClickListener {v ->
            callback?.onOkClick()
            //dialog.dismiss()
        }
        binding.btnCancel.setOnClickListener {v ->
            callback?.onCancelClcik()
            dialog!!.dismiss()
        }

        dialog!!.show()
    }

}