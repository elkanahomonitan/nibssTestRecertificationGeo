package com.elkanah.horizonpaywiderpay.modalsheet

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.OkDialogBinding

class OkDialog {

    var dialog: Dialog? = null
    fun showDialog(activity: Activity?, boxImage:Int, message:String?,message_two:String?, title:String?, button_text:String?,title_color:Int?, message_color:Int?, callback: DialogOkBoxCallBackInterface?) {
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

        if (title!!.lowercase().contains("balance".lowercase())) {
            binding.textTitle.setTextColor(title_color)
            binding.textTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            binding.textMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            binding.textMessage.setTextColor(message_color!!)
            binding.textMessage.setTypeface(null, Typeface.BOLD)

        }
        if(!message_two.isNullOrBlank()){
            binding.panTextMessage.visibility = View.VISIBLE
            binding.panTextMessage.text = message_two
            binding.panTextMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            binding.panTextMessage.setTextColor(message_color!!)
            binding.panTextMessage.setTypeface(null, Typeface.BOLD)
        }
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