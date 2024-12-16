package com.elkanah.horizonpaywiderpay.modalsheet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.isVisible
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.Payment_Method
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.viewmodels.TopupViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment


class BottomSheetTopup(private var vm: TopupViewModel): BottomSheetDialogFragment() {
    var v: View? = null
    var bottomSheetInternal: View? = null
    var d: BottomSheetDialog? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            try{
                if (intent.action == "showPin") {
                    vm.showPinView.value = true
                }else if(intent.action == "processByPin"){
                    var pinData = FlatFile.prefs.pull(WPConvars.biometric_flag_pay_pin, "")
                    if(!pinData.isNullOrBlank()){
                        vm.processVasPayment(pinData, activity as AppCompatActivity)
                    }
                }
            }catch (ex:Exception){}
        }
    }


    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle? ): View? {
        v = inflater.inflate(R.layout.bottom_sheet_topup, container, false)
        //use it to full the screen
        dialog!!.setOnShowListener { dialog ->
            d = dialog as BottomSheetDialog
            bottomSheetInternal = d!!.findViewById(com.google.android.material.R.id.design_bottom_sheet)
            val bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetInternal!!)
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetBehavior.isDraggable = false
        }
        val ok_btn = v?.findViewById<AppCompatButton>(R.id.ok_btn)
        val tv_pin = v?.findViewById<EditText>(R.id.tv_pin)
        val close_button = v?.findViewById<ImageView>(R.id.close_icon)
        val amountText = v?.findViewById<TextView>(R.id.amount)
        val tv_description = v?.findViewById<TextView>(R.id.tv_description)
        amountText?.text = "₦${vm.p_amountEntered.value}"
        ok_btn?.text = "PAY ₦${vm.p_amountEntered.value}"
        tv_description?.text = "${vm.p_network_selected.value} - ${vm.p_phoneno.value}"

        val walletMethod = v?.findViewById<LinearLayout>(R.id.wallet_method)
        val cardMethod = v?.findViewById<LinearLayout>(R.id.card_method)
        val bonusMethod = v?.findViewById<LinearLayout>(R.id.bonus_method)
        val walletOption = v?.findViewById<RadioButton>(R.id.wallet_option)
        val cardOption = v?.findViewById<RadioButton>(R.id.card_option)
        val bonusOption = v?.findViewById<RadioButton>(R.id.bonus_option)
        val walletBalance = v?.findViewById<TextView>(R.id.wallet_balance)
        val bonusBalance = v?.findViewById<TextView>(R.id.bonus_balance)
        val pin_view_label = v?.findViewById<TextView>(R.id.pin_main_view_label)
        val pin_view = v?.findViewById<LinearLayout>(R.id.pin_main_view)


        val oFlag:Double = FlatFile.prefs.pull(WPConvars.balance_flag, 0.00)
        val oFlagBonus:Double = FlatFile.prefs.pull(WPConvars.bonus_flag, 0.00)
        var lastClickTime: Long = 0
        val throttleTimeInMillis = 1000 // Time window in milliseconds

        walletBalance?.text = "Wallet Balance (₦$oFlag)"
        bonusBalance?.text = "Bonus Balance (₦$oFlagBonus)"


        close_button?.setOnClickListener { dismiss() }


        ok_btn?.setOnClickListener {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastClickTime >= throttleTimeInMillis) {
                lastClickTime = currentTime
                vm.processVasPayment(tv_pin?.text.toString(), activity as AppCompatActivity)
                //dismiss()
            }
        }

        if(vm.p_amountEntered.value!! > oFlag){
            //toastMessage("Insufficient balance")
            walletBalance?.setTextColor(Color.parseColor("#FF0000"))
            walletMethod?.isEnabled = !(walletMethod?.isEnabled)!!
            ok_btn?.isVisible = false
        }else if(vm.p_amountEntered.value!! > oFlagBonus){
            bonusBalance?.setTextColor(Color.parseColor("#FF0000"))
            bonusMethod?.isEnabled = !(bonusMethod?.isEnabled)!!
            ok_btn?.isVisible = false
        }else{
            walletOption?.isChecked = true; ok_btn?.isVisible = true
        }
        walletOption?.isChecked = true; ok_btn?.isVisible = true

        walletMethod?.setOnClickListener {
            vm.p_payment_type.value = Payment_Method.WALLET
            walletOption?.isChecked  = true; cardOption?.isChecked  = false; bonusOption?.isChecked  = false; ok_btn?.isVisible = true
        }
        bonusMethod?.setOnClickListener {
            vm.p_payment_type.value = Payment_Method.BONUS
            bonusOption?.isChecked = true; walletOption?.isChecked  = false; cardOption?.isChecked  = false; ok_btn?.isVisible = true
        }
        cardMethod?.setOnClickListener {
            vm.p_payment_type.value = Payment_Method.WEB_PAYMENT
            cardOption?.isChecked  = true; walletOption?.isChecked  = false; bonusOption?.isChecked  = false;
            ok_btn?.isVisible = false
            toastMessage("Card method coming soon")
        }
        vm.showPinView.observe(viewLifecycleOwner) { showPin ->
            if (showPin) {
                pin_view?.visibility = View.VISIBLE; pin_view_label?.visibility = View.VISIBLE
            } else {
                // Hide the pin view
                pin_view?.visibility= View.GONE; pin_view_label?.visibility= View.GONE
            }
        }
        LocalBroadcastManager.getInstance(requireContext()).registerReceiver(receiver, IntentFilter("showPin"))
        LocalBroadcastManager.getInstance(requireContext()).registerReceiver(receiver, IntentFilter("processByPin"))

        return v
    }

    private fun disableBottomSheetDraggableBehavior() {
        this.isCancelable = false
        this.dialog?.setCanceledOnTouchOutside(false)
    }
    private fun toastMessage(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
    }


}