package com.elkanah.horizonpayintellifin.modalsheet

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.RadioButton
import androidx.appcompat.widget.LinearLayoutCompat
import com.elkanah.horizonpayintellifin.R
import com.elkanah.horizonpayintellifin.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpayintellifin.callbackinterface.DialogBoxCallBackInterfacePrint
import com.elkanah.horizonpayintellifin.callbackinterface.RadioDialogBox
import com.elkanah.horizonpayintellifin.databinding.AdminLoginDialogBinding
import com.elkanah.horizonpayintellifin.databinding.DialogRadioButtonsBinding


class RadioDialog(private val activity: Activity) {
    private val dialog = Dialog(activity)
    fun showRadioDialog(title:String?, message:String?,hint_text:String?, type:Int?, callback: RadioDialogBox?) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)
        val binding: DialogRadioButtonsBinding = DialogRadioButtonsBinding.inflate(LayoutInflater.from(activity))
        //binding.text_message = message
        dialog.setContentView(binding.root)
        binding.title.text = title


        binding.buttonOk.setOnClickListener { v ->
            val selectedPosition = binding.radioGroup.checkedRadioButtonId
            if (selectedPosition != -1) {
                val selectedRadioButton = binding.radioGroup.findViewById<RadioButton>(selectedPosition)
                val selectedIndex = binding.radioGroup.indexOfChild(selectedRadioButton)
                val selectedValue = selectedRadioButton.text.toString()
                callback?.onOptionSelected(selectedIndex, selectedValue)
            } else {
                // No option selected
                callback?.onOptionSelected(selectedPosition, "")
            }
            callback?.onOk()
            dialog.dismiss()
        }
        binding.buttonCancel.setOnClickListener { v ->
            callback?.onCancel()
            dialog.dismiss()
        }


        dialog.show()
    }

}