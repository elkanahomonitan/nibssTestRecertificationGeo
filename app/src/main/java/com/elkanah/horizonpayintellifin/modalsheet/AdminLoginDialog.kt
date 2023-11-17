package com.elkanah.horizonpayintellifin.modalsheet

import android.app.Activity
import android.app.Dialog
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.LayoutInflater
import android.view.Window
import com.elkanah.horizonpayintellifin.R
import com.elkanah.horizonpayintellifin.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpayintellifin.databinding.AdminLoginDialogBinding
import com.google.android.material.textfield.TextInputEditText

public class AdminLoginDialog(private val activity: Activity) {
    private val dialog = Dialog(activity)
//
    fun showDialog(title:String?, message:String?,hint_text:String?, type:Int?, callback: DialogBoxCallBackInterface?) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)
        val binding: AdminLoginDialogBinding = AdminLoginDialogBinding.inflate(LayoutInflater.from(activity))
        //binding.text_message = message
        dialog.setContentView(binding.root)
        binding.titleText.text = title
        binding.textMessage.text = message
        binding.rPassword.hint = hint_text
        binding.password.hint = hint_text
        when(type){
            0 -> {binding.password.inputType = InputType.TYPE_TEXT_VARIATION_PASSWORD}
            1 -> {
                binding.password.setRawInputType(InputType.TYPE_CLASS_NUMBER)
                binding.password.inputType = InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
        }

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

    fun getEnteredPassword(): String {
        val passwordEditText = dialog?.findViewById<TextInputEditText>(
            R.id.password)
        return passwordEditText?.text.toString()
    }
}
