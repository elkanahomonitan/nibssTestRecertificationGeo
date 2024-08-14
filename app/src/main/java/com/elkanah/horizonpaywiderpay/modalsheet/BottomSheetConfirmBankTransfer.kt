package com.elkanah.horizonpaywiderpay.modalsheet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.elkanah.horizonpaywiderpay.callbackinterface.CloseBottomSheetListener
import com.elkanah.horizonpaywiderpay.databinding.BottomSheetConfirmBankTransferBinding
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.Payment_Method
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.viewmodels.TransferBankViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class BottomSheetConfirmBankTransfer(vm : TransferBankViewModel): BottomSheetDialogFragment() {

    var bottomSheetInternal: View? = null
    var d: BottomSheetDialog? = null
    private var vmModel:TransferBankViewModel = vm
    private lateinit var biding: BottomSheetConfirmBankTransferBinding
    var listener: CloseBottomSheetListener? = null
    var tot_amount:Double = 0.00

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            try{
                if (intent.action == "showPin") {
                    vm.showPinView.value = true
                }else if(intent.action == "processByPin"){
                    var pinData = FlatFile.prefs.pull(WPConvars.biometric_flag_pay_pin, "")
                    if(!pinData.isNullOrBlank()){
                        vmModel.finalProcess(pinData, activity as AppCompatActivity)
                    }
                }
            }catch (ex:Exception){}
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle? ): View? {
        /*v = inflater.inflate(R.layout.bottom_sheet_confirm_bank_transfer, container, false)*/
        biding = BottomSheetConfirmBankTransferBinding.inflate(inflater, container, false)
        biding.vmTransfer = vmModel
        //use it to full the screen
        dialog!!.setOnShowListener { dialog ->

            d = dialog as BottomSheetDialog
            bottomSheetInternal = d!!.findViewById(com.google.android.material.R.id.design_bottom_sheet)
            val bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetInternal!!)
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetBehavior.isDraggable = false
        }
        biding.closeIcon.setOnClickListener {
            dismiss()
            listener?.onCloseClicked()
        }
        /*val bene = v?.findViewById<TextView>(R.id.tv_benefiaciary)
        bene?.text = vmModel.p_accountName.value
        val ok_btn = v?.findViewById<AppCompatButton>(R.id.ok_btn)
        val close_button = v?.findViewById<ImageView>(R.id.close_icon)
        close_button?.setOnClickListener { dismiss() }*/
        vmModel.paymentMethod.value = Payment_Method.WALLET //By Default
        val walletMethod = biding.paymentMethodLayout.walletMethod
        val cardMethod = biding.paymentMethodLayout.cardMethod
        val bonusMethod = biding.paymentMethodLayout.bonusMethod
        val walletOption = biding.paymentMethodLayout.walletOption
        val cardOption = biding.paymentMethodLayout.cardOption
        val bonusOption = biding.paymentMethodLayout.bonusOption
        val walletBalance = biding.paymentMethodLayout.walletBalance
        val bonusBalance = biding.paymentMethodLayout.bonusBalance
        val ok_btn = biding.okBtn
        val pin_view_label = biding.pinMainViewLabel
        val pin_view = biding.pinMainView

        val oFlag:Double = FlatFile.prefs.pull(WPConvars.balance_flag, 0.00)
        val oFlagBonus:Double = FlatFile.prefs.pull(WPConvars.bonus_flag, 0.00)

        try{
            walletBalance?.text = "Wallet Balance (₦$oFlag)"
            bonusBalance?.text = "Bonus Balance (₦$oFlagBonus)"


            walletOption?.isChecked = true; ok_btn?.isVisible = true
            var lastClickTime: Long = 0
            val throttleTimeInMillis = 1000

            ok_btn?.setOnClickListener {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastClickTime >= throttleTimeInMillis) {
                    lastClickTime = currentTime
                    vmModel.finalProcess(biding.fieldPin?.text.toString(), activity as AppCompatActivity)
                }
            }

            if(vmModel?.totAmount?.value!! > oFlag){
                //toastMessage("Insufficient wallet balance")
                walletBalance?.setTextColor(Color.parseColor("#FF0000"))
                walletMethod?.isEnabled = !(walletMethod?.isEnabled)!!
                walletOption?.isChecked  = false;
            }
            if(vmModel?.totAmount?.value!! > oFlagBonus){
                //toastMessage("Insufficient bonus balance")
                bonusBalance?.setTextColor(Color.parseColor("#FF0000"))
                bonusMethod?.isEnabled = !(bonusMethod?.isEnabled)!!
                bonusOption?.isChecked = false ;
            }

            walletMethod?.setOnClickListener {
                vmModel.paymentMethod.value = Payment_Method.WALLET
                walletOption?.isChecked  = true; cardOption?.isChecked  = false; bonusOption?.isChecked  = false; ok_btn?.isVisible = true
            }
            bonusMethod?.setOnClickListener {
                vmModel.paymentMethod.value = Payment_Method.BONUS
                bonusOption?.isChecked = true; walletOption?.isChecked  = false; cardOption?.isChecked  = false; ok_btn?.isVisible = true
            }
            cardMethod?.setOnClickListener {
                vmModel.paymentMethod.value = Payment_Method.WEB_PAYMENT
                cardOption?.isChecked  = true; walletOption?.isChecked  = false; bonusOption?.isChecked  = false;
                ok_btn?.isVisible = false
                toastMessage("Card method coming soon")
            }




            vmModel.showPinView.observe(viewLifecycleOwner) { showPin ->
                if (showPin) {
                    pin_view?.visibility = View.VISIBLE; pin_view_label?.visibility = View.VISIBLE
                } else {
                    // Hide the pin view
                    pin_view.visibility= View.GONE; pin_view_label?.visibility= View.GONE
                }
            }

            if(vmModel?.totAmount?.value!! > oFlag && vmModel?.totAmount?.value!! > oFlagBonus){ok_btn?.isVisible = false}

            LocalBroadcastManager.getInstance(requireContext()).registerReceiver(receiver, IntentFilter("showPin"))
            LocalBroadcastManager.getInstance(requireContext()).registerReceiver(receiver, IntentFilter("processByPin"))


            //override
            walletOption?.isChecked  = true; cardOption?.isChecked  = false; bonusOption?.isChecked  = false; ok_btn?.isVisible = true

        }catch (ex:Exception){}

        return biding.root
    }

    private fun disableBottomSheetDraggableBehavior() {
        this.isCancelable = false
        this.dialog?.setCanceledOnTouchOutside(false)
    }
    private fun toastMessage(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        biding.fieldPin.setText("")

    }

}