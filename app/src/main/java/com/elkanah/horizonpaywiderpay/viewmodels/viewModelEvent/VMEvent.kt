package com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent

import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.Transaction_History

sealed class VMEvent{
    data class PROGRESSDIALOG(val message:String, val flag:Int? = 0):VMEvent()
    /*object PROGRESSDIALOG_Disabled:VMEvent()*/
    data class ALERTDIALOG(val message:String, val flag:Int? = 0):VMEvent()
    data class TOASTDIALOG(var message: String): VMEvent()
    data class NAVIGATETOACTIVITY(val activityName:String? = "", val flag: Int? = 0): VMEvent()
    data class ERRORTEXTVIEW(val textViewName:String? = null, val textMessage:String? = null):VMEvent()
    data class STOP_PROGRESSDIALOG_DISPLAYERROMSG(val flagCode: Int? = 0, val textMessage:String? = null):VMEvent()
    data class SHOW_RECEIPT(val history: Transaction_History) :VMEvent()
    data class SHOW_RECEIPT_POS(val history: POSTransactionResponse) :VMEvent()
    data class CONNECTIONSTATUS(var message: String): VMEvent()
    data class STOP_PROGRESSDIALOG_DISPLAYRESPONSE(val flagCode: Int? = 0, var response: POSTransactionResponse): VMEvent()
    data class PROCESSDONEDIALOG(val messageone:String, val messagetwo:String,  val flag:Int? = 0):VMEvent()
    data class NAVIGATETOACTIVITYREVERSAL(var response: POSTransactionResponse, val flagCode: Int? = 0): VMEvent()

    data class ALERTDIALOGDONE(val message:String, val flag:Int? = 0):VMEvent()
}
