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
import com.elkanah.horizonpaywiderpay.databinding.BottomSheetOnlineTransactionDetailsBinding
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.Payment_Method
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.viewmodels.TransactionsViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.TransferBankViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class BottomSheetOnlineTransactionDetails(vm : TransactionsViewModel): BottomSheetDialogFragment() {


}