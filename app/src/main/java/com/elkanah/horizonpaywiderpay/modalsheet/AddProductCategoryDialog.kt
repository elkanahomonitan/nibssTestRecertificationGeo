package com.elkanah.horizonpaywiderpay.modalsheet

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.LayoutInflater
import android.view.Window
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.AddProductCategoryDialogBinding
import com.google.android.material.textfield.TextInputEditText

 class AddProductCategoryDialog(private val activity: Activity) {
    private val dialog = Dialog(activity)
//
    fun showDialog(title:String?, message:String?,hint_text:String?, type:Int?, callback: DialogBoxCallBackInterface?) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)
        val binding: AddProductCategoryDialogBinding = AddProductCategoryDialogBinding.inflate(LayoutInflater.from(activity))
        //binding.text_message = message
        dialog.setContentView(binding.root)
        binding.titleText.text = title
        binding.textMessage.text = message
        binding.categoryNameMain.hint = hint_text
        //binding.categoryName.hint = hint_text
        when(type){
            0 -> {}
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

    fun getEnteredNCategory(): String {
        val nameEditText = dialog?.findViewById<TextInputEditText>(
            R.id.category_name)
        return nameEditText?.text.toString()
    }
}
