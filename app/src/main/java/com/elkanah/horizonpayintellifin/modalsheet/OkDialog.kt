package com.elkanah.horizonpayintellifin.modalsheet

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.Window
import com.elkanah.horizonpayintellifin.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpayintellifin.databinding.OkDialogBinding

class OkDialog {

    var dialog: Dialog? = null
    fun showDialog(activity: Activity?, boxImage:Int, message:String?, title:String?, button_text:String?,title_color:Int?, callback: DialogOkBoxCallBackInterface?) {
        dialog = Dialog(activity!!)
        dialog!!.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog!!.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog!!.setCancelable(false)
        val binding: OkDialogBinding = OkDialogBinding.inflate(LayoutInflater.from(activity))
        //binding.text_message = message
        dialog!!.setContentView(binding.root)
        binding.textMessage.text = message
        binding.textTitle.text = title
        binding.textTitle.setTextColor(title_color!!)
        binding.btnOk.text = button_text
        binding.boxImage.setImageResource(boxImage)
        binding.btnOk.setOnClickListener {v ->
            callback?.onOkClick()
            dialog!!.dismiss()
        }

        dialog!!.show()

    }
    fun dismissDialog() {
        if (dialog != null && dialog!!.isShowing) {
            dialog!!.dismiss()
        }
    }



}