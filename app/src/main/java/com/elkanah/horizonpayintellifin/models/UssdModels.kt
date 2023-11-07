package com.elkanah.horizonpayintellifin.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

class UssdModels {
}

data class ItemList(val amount:Double? = 0.00, val id:String? = "", val  name:String? = "")
data class PosRequest(val transactionType:Int? = 0, val  terminalId:String? = null, val amount:Double? = 0.00, val merchantId:String? = null)
data class UssdRequest(val posRequest:PosRequest?, val client_id: String? = "", val client_trans_id:String? = "", val username:String? = "", val subscription_list: List<ItemList>? = null, val userInfo:String? = null )

data class PosRequestStatus(val  reference: String? = null, val tnx: String? = null)
data class UssdRequestStatus(val userInfo: String? = null, val posRequest: PosRequestStatus? = null)

@Parcelize
data class UssdResponseGetRef(var responseCode:String? = null, val reference:String? = null, val amount:Double? = null, var responsemessage:String? = null, val tnx: String? = null, var shortName:String? = null, val shortcode:String? = null, val customer_mobile:String? = null, var transacDate:String? = null, var transTime:String? = null, var remark:String? = null, var customer_name:String? = null, var cardType:String? = null, var aid: String? = null, var terminalId: String? = null, var MerchantName: String? = null, var authCode: String? = null, var stan: String? = null, var pan: String? = null, var rrn: String? = null, var expireDate: String? = null):
    Parcelable

