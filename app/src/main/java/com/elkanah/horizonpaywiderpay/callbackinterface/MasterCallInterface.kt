package com.elkanah.horizonpaywiderpay.callbackinterface

import android.graphics.Bitmap
import com.elkanah.horizonpaywiderpay.models.*

interface MasterCallInterface {
}
interface DialogBoxCallBackInterface {
    fun onOkClick()
    fun onCancelClcik()
}
interface DialogBoxCallBackInterfacePrint {
    fun onLastClick()
    fun onEndSummaryClick()
    fun onEndClick()
    fun onCancelClick()
}
interface RadioDialogBox {
    fun onOk()
    fun onCancel()
    fun onOptionSelected(selectedIndex: Int, selectedValue: String)
}
interface BankItemCallBackInterface {
    fun ItemClick(bankItem: Banks_entity?)
}
interface BottomSheetListener {
    fun onBankItemClicked(bankItem: Banks_entity?)
}
interface CloseBottomSheetListener {
    fun onCloseClicked()
}
interface BluetoothCallBackInterface {
    fun ItemClick(bluetoothModel : BluetoothPairedDevice)
}
interface HistoryItemCallBackInterface{
    fun ItemClick(transHistory: POSTransactionResponse)
}
interface HistoryOnlineItemCallBackInterface{
    fun ItemClick(transHistory: TransactionOnline)
}
interface DialogOkBoxCallBackInterface {
    fun onOkClick()
}
interface DialogTransferOkBoxCallBackInterface {
    fun onCancelClick()
    fun onOkClick()
}
interface BeneficiariesItemCallBackInterface {
    fun ItemClick(beneficiariesItem: CustomerAccountDetail?)
}
interface VasProductCallBackInterface{
    fun onItemClick(vasProduct: VasProductFromBiller)
}
interface VasBillerCallBackInterface{
    fun onItemClick(vasBiller: VasBillerFromGroup)
}
interface VasBeneficiariesItemCallBackInterface {
    fun ItemClick(beneficiariesItem: VasCustomerBase?)
}
interface ProductCategoryItemCallBackInterface {
    fun ItemClick(prodCategoryItem: InventoryProductCategory?)
}
interface EmvCallbackInterface {
    fun emvReceivedSucccessful(emvData: EmvCardData?)
    fun emvReceivedFail(responseCode:Int?, responseDescription: String?)
    fun emvBluetoothConnectedsuccessFul(posID: String?)
    fun emvconfigxmlLoadedSuccessfully(isSuccess: Boolean)
}
interface BottomSheetCallbackInterface {
    fun onDataReceived(data: String)
}
interface SelfieCallbackInterface {
    fun onSelfieDataReceived(data: Bitmap)
}

interface CartUpdateListener {
    fun onCartUpdated()
}