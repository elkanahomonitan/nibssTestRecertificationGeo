package com.elkanah.horizonpaywiderpay.models

import android.os.Bundle
import android.os.Parcelable
import androidx.annotation.NonNull
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

data class JsonResponse(var code:String? = "", var msg:String? = "", val jsonMessage:String? = "", val jsonMessage2:String? = "", val aPi_token:String? = "")
data class UserAccount(var username:String? = "", var userpassword:String? = "", var mobile_mac:String? = "", var cpin:String? = "")
data class Balance(var Cus_ID:String? = null, var Balance:Double? = 0.00, var Bonus:Double? = 0.00, var Charges:Double? = 0.00, var percentage:Double? = 0.00)

data class CardBalance(var availableBalance:String? = "", var currentBalance:String? = "", var pan:String? = "", var responseCode:String? = "", var responseDescription:String? = "")


data class ViewTransactionHistory(var local_reference:String? = null,var transDate:String? = null, var transTime:String? = null, var narration: String? = null, var gatewayID: Int? = null, var amount: Double? = null, var remote_reference: String? = null, var responseCode:String? = null, var responseMessage:String? = null, var additionalinfo:String? = null, var customerName: String? = null, var customerPhoneNo:String? = null, var cardType:String? = null, var cardHolderName: String? = null, var terminalId:String? = null, var pan:String? = null, var authCode:String? = null, var stan:String? = null, var aid: String? = null)

data class FlutterResponse(val status:String? = null, val message:String? = null, val data:FlutterData? = null, val meta:List<FlutterMeta>? = null, val flwMeta:FlutterMeta? = null)

data class FlutterData(val  id:String? = null, val txRef:String? = null, val orderRef:String? = null, val flwRef:String? = null, val redirectUrl:String? = null, val device_fingerprint:String? = null, val settlement_token:String? = null, val cycle:String? = null, val amount:Double? = null, val charged_amount:Double? = null, val appfee:String? = null, val merchantfee:String? = null, val merchantbearsfee:String? = null, val chargeResponseCode:String? = null, val raveRef:String? = null, val chargeResponseMessage:String? = null, val authModelUsed:String? = null, val currency:String? = null, val IP:String? = null, val narration:String? = null, val status:String? = null, val modalauditid:String? = null, val vbvrespmessage:String? = null, val authurl:String? = null, val vbvrespcode:String? = null, val acctvalrespmsg:String? = null, val acctvalrespcode:String? = null, val paymentType:String? = null, val paymentPlan:String? = null, val paymentPage:String? = null, val paymentId:String? = null, val fraud_status:String? = null, val charge_type:String? = null, val is_live:String? = null, val retry_attempt:String? = null, val getpaidBatchId:String? = null, val createdAt:String? = null, val updatedAt:String? = null, val deletedAt:String? = null, val customerId:String? = null, val AccountId:String? = null)
data class FlutterMeta(val name:String? = null, val value:String? = null)

data class Web_Transaction_entity(val TRRN:String? = null, val OrderID:String? = null, val MerchanID:String? = null, val amount:Double? = null, val urlresponse:String? = null, val client_id:String? = null, val CustomerName:String? = null, val CustomerLastName:String? = null, val CustomerPhoneNo:String? = null, val CustomerEmail:String? = null, val subscription_list:String? = null, val mflag: String? = null, var tranDate:String? = null, var TranTime:String? = null)

data class ParameterID(val id:String?, val trx_ref:String?)
data class POSParameterRequery(val transacDate: String, val client_trans_id: String)

data class BVN_entity(var cus_ID:String? = null, var bvn:String? = null, var merchant_img_base64:String? = null, var utility_bill_base64: String? = null, var id_card_base64: String? = null, var idCardTypeTile: String? = null)

data class NameEnquiry(val cbnCode:String, val accountId: String)
data class PeriodicParameter(val DateFrom:String, val DateTo: String)
data class  TransferModel(val useraccount:String, val amount: Double, val customerId:String, val customerName: String, val usercbnCode:String, val rechargePIN: String, val requestReference:String, val userNarration:String, var ipAddress: String? = "", var payment_method:String? = "")
data class  FCMAccountToAccount(val useraccount:String, val amount: Double, val customerId:String, val customerName: String, val usercbnCode:String, val rechargePIN: String, val requestReference:String, val userNarration:String, var ipAddress: String? = "", var transacDate:String? = "", var transTime:String? = "")

data class TransactionDateAndTimeModel(val transacDate:String, val  transTime:String)

data class BluetoothPairedDevice(val name:String, val address:String)

data class app_version(val mversion:Double, val mType:Int)

data class PosDeviceInitializationResult(val isSupport: Boolean, val devInfo: Bundle)

data class SetupProfiled(var nus:String? = null, var povas:String? = null, var interswitch:String? = null, var journal:String? = null, var merchantLocation: String? = null, var terminalId: String? = null, var requery:String? = null, var merchantLogoCode: String? = null, var defaultprocessor: Int? = 0)
data class RadioCheckProcessor(var nus:Boolean? = false, var povas:Boolean? = false, var interswitch:Boolean? = false)
data class DownloadParameterModel(val terminalid:String? = null, val serialno:String? = null)
data class NusDownloadParameter(val callhome:String? = null, val masterkey:String?, val merchant_category_code:String? = null, val epin_key: String? = null, val description:String? = null, val terminalid:String? = null, val currency_code:String? = null, val timeout:String? = null, val country_code:String? = null, val datetime:String? = null, val pin_key:String? = null, val merchantid: String? = null, val response: String? = null, val merchant_address: String? = null)
data class PosDownloadParameter(val callhome:String? = null, val masterkey:String?, val merchant_category_code:String? = null, val epin_key: String? = null, val description:String? = null, val terminalid:String? = null, val currency_code:String? = null, val timeout:String? = null, val country_code:String? = null, val datetime:String? = null, val pin_key:String? = null, val merchantid: String? = null, val response: String? = null, val merchant_address: String? = null)
data class IntellifinPurchaseRequest(var terminalid: String? = null, var merchantid: String? = null, var amount: String? = null, var cashback: String? = "0", var transtype: String? = "1", var merchant_category_code: String? = null, var iccdata: String? = "", var panseqno:String? = "", var track2: String? = null, var merchant_address: String? = null, var currency_code: String? = null, var pinblock: String? = null, var rrn: String? = "")
data class IntellifinNibssResponse(var response: String? = null, var stan: String? = null, var rrn: String? = null, var authid: String? = null, var iccresponse: String? = null, var description:String? = null, var amount:String? = null, var terminalid:String? = null)
data class IntellifinWebHookNotification(var merchantaddress: String? = "", var terminalid: String? = "", var datetime: String? = "", var transactiontype: String? = "PURCHASE", var transactionstatus: String? = "", var card: String? = "", var aid: String? = "", var pan: String? = "", var expirydate: String? = "", var client: String? = "", var rrn:String? = "", var authcode:String? = "", var accounttype: String? = "", var amount: String? = "", var fee: String? = "0,00", var total:String? = "", var message: String? = "", var phonenumber: String? = "")
data class IntellifinWebHookResponse(var responsecode:String? = null, var responsemessage: String? = null)
data class CallHomeRequest(var terminalid: String? = null, var serialno: String? = null)
data class CallHomeResponse(var response: String? = null, var description: String? = null)
data class InterswitchResponse(var Response: String? = "", var Status: String? = "", var ToAccount: String? = "", var amount: String? = "", var Message: String? = "", var FromAccount: String? = "", var iccResponse: String? = "", var REFNO: String? = "", var STAN: String? = "", var Data: String? = "", var Result: String? = "")

data class NibssRequeryResponse(var response: String? = null, var actual_response_code: String? = null, var description: String? = null)

data class NibssRequeryRequest(val rrn:String? = null)

data class UrlInfo(val baseUrl: String, val actionName: String)

data class IntellifinInterSwitchRequest(var AquireAcct: String? = null, var pinblock: String? = null, var AquireBank: String? = "370011", var amount: String? = null, var DateTime: String? = null, var LocInfo: String? = null, var LocCity: String? = null, var LocState: String? = null, var LocCountry: String? = null, var track1: String? = "", var track2: String? = null, var CardSeqNo: String? = null, var cashback: String? = "0", var stan: String? = null, var RefNo: String? = null, var ICCData: String? = null, var TranType: String? = "1", var Currencycode: String? = "566", var Countrycode: String? = "566", var MCCCode: String? = null, var fromacct: String? = "0", var termid: String? = null, var toacct: String? = "0")

/*
@Parcelize
data class FCM_NotificationResponse(val body:String? = null, val title:String? = null, val jsonMessage:String? = null, val actionName:String? = null):
    Parcelable
*/

@Entity(tableName = "Registration")
data class Registration(@PrimaryKey @NonNull var id:Int = 1, var cus_ID:String? = null, var cothername:String? = null, var csurname:String? = null, var msex:String? = null, var cdateofbirth:String? = null, var cemail:String? = null, var cphoneno:String? = null, var caddress:String? = null, var clocation:String? = null, var username:String? = null, var user_password:String? = null, var cpin:String? = null, var mobile_mac:String? = null, var cpasswordConfirmd:String? = null, var cpinConfirmed:String? = "", var api_token: String? = null, var bvn: String? = null, var accountLevel: Int? = 0, var posCharges:Double? = null, var webChanges: Double? = null, var posCapAmount:Double? = null, var transferCharges:Double? = null)
@Entity(tableName = "Banks_entity")
data class Banks_entity(@PrimaryKey @NonNull var sortcode:String, var bankname:String, var ussdcode:String? = null, var bankurl:String? = null)
@Entity(tableName = "Transaction_History", indices = [Index(value = ["local_reference", "remote_reference"], unique = true)])
data class Transaction_History(@PrimaryKey(autoGenerate = true) var id: Int = 0, var local_reference:String? = null, var api_id:String? = null, var gatewayID:Int? = null, var remote_reference:String? = null, var amount:Double? = null, var narration: String? = null, var additionalinfo:String? = null, var responseCode:String? = "", var responseMessage:String? = null, var aid:String? = null, var cardHolderName: String? = null, var cardType:String? = null, var terminalId:String? = null, var transDate:String? = null, var transTime:String? = null, var pan:String? = null, var customerName: String? = null, var authCode:String? = null, var stan:String? = null, var customerPhoneNo:String? = null, var transactionType:String? = null, var expireDate:String? = null, var accountType:String? = null, var rrn:String? = null,var batchno:String? = null, var sequenceno:String? = null, var merchantid:String? = null, var ac:String? = null, var tvr:String? = null, var tsi:String? = null)
@Entity(tableName = "CustomerAccountDetail")
data class CustomerAccountDetail(@PrimaryKey @NonNull var accountNoAndSortcodeID: String, var accountNo:String?, var sortCode:String?, var accountName: String?)


@Entity(tableName = "VasBillerGroup")
data class VasBillerGroup(@PrimaryKey @NonNull val groupID:Int, val groupName:String)

@Entity(tableName = "VasBillerFromGroup", foreignKeys = [ForeignKey(entity = VasBillerGroup::class, parentColumns = ["groupID"], childColumns = ["groupID"], onDelete = ForeignKey.CASCADE, onUpdate = ForeignKey.CASCADE )])
data class VasBillerFromGroup(@PrimaryKey @NonNull val billerID:Int, val billername:String, val billerSlug:String, val groupID:Int)

@Entity(tableName = "VasProductFromBiller", foreignKeys = [ForeignKey(entity = VasBillerFromGroup::class, parentColumns = ["billerID"], childColumns = ["billerID"], onDelete = ForeignKey.CASCADE, onUpdate = ForeignKey.CASCADE )] )
data class VasProductFromBiller(@PrimaryKey @NonNull val productID:Int, val productName:String, val productSlug:String, val billerID:Int, val amount:Double?)

@Entity(tableName = "VasCustomerBase")
data class VasCustomerBase(@PrimaryKey @NonNull val billerIDAndCusID:String, val billerID:Int, val customerID:String, val customerName: String, val address:String? = null, val phoneNumber: String? = null, val emailAddress:String? = null)

@Entity(
    tableName = "Stores",
    /*
    foreignKeys = [ForeignKey(
        entity = Registration::class,
        parentColumns = ["cus_ID"],
        childColumns = ["ownerID"],
        onDelete = ForeignKey.NO_ACTION
    )]
     */
)
data class Stores(
    @PrimaryKey var storeID: String,
    var storeName: String,
    var storeLocation: String,
    var ownerID: String
)


@Entity(tableName = "InventoryProductCategory")
data class InventoryProductCategory(@PrimaryKey @NonNull var productCategoryID:Long, var storeID : String, var customerId : String, var categoryName: String)

sealed class CategoryResult {
    object Added : CategoryResult()
    object Updated : CategoryResult()
    object AlreadyExists : CategoryResult()
    object Failed : CategoryResult()
}

@Parcelize
@Entity(
    tableName = "InventoryProducts",
    foreignKeys = [ForeignKey(
        entity = InventoryProductCategory::class,
        parentColumns = ["productCategoryID"],
        childColumns = ["productCategoryID"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class InventoryProducts(
    @PrimaryKey @NonNull var productID: Long = 0,
    var productRef: String = "",
    var productCategoryID: Long = 0,
    var storeID : String = "",
    var customerID: String = "",
    var productName: String = "",
    var productCostPrice: Double = 0.0,
    var productSellingPrice: Double = 0.0,
    var productQuantity: Int = 0,
    var productLowQuantity: Int = 0,
    var productImage: String? = null,
    @ColumnInfo(name = "productStatus") var productStatus: Boolean = true,
    var productDateAdded: Long = System.currentTimeMillis(),
    var productDateModified: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class CartItem(
    var id: String,
    var storeID : String = "",
    var customerID: String = "",
    var productID: String = "",
    var productCategoryID: String,
    var productName: String,
    var productPrice: Double,
    var quantity: Int,
    var stockQuantity: Int,
    val productImage: String?,
    var totalAmount: Double
) : Parcelable


@Entity
data class Sales(
    @PrimaryKey @NonNull var saleID: String,
    var storeID : String = "",
    var customerID: String = "",
    var saleDate: Long = System.currentTimeMillis(),
    var paymentMethod: String = "",
    var paymentStatus: String = "",
    var paymentResponse: String? = null,
    var totalAmount: Double = 0.0,
    var discount: Double = 0.0,
    var vat: Double = 0.0,
    var amountPaid: Double = 0.0,
    var changeGiven: Double = 0.0,
    var saleNote: String? = null
)

@Entity(
    foreignKeys = [ForeignKey(
        entity = Sales::class,
        parentColumns = ["saleID"],
        childColumns = ["saleID"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class SalesItem(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var saleID: String,
    var productID: String,
    var productName: String,
    var productPrice: Double,
    var quantity: Int,
    var totalAmount: Double,
    var productImage: String?
)



//Vas model
data class BillerGroupsModel(val id:Int, val name:String, val slug:String, val logoUrl:String)
data class BillersModel(val id: Int, val name : String, val slug:String, val groupId: Int, val skipValidation: Boolean, val handleWithProductCode: Boolean, val isRestricted: Boolean, val hideInstitution: Boolean )
data class ParameterIDOnly(val ID:String)

//POS section model
data class Subscriptions(var id:String? = null, val name:String? = null, var amount:Double? = null)

data class StudentData(var surname:String? = null, var otherName:String? = null, var email:String? = null, var phoneNo:String? = null, var status:String? = null, var macAddress: String? = null, var mobileMAC:String? = null, var client_id: String? = null, var client_trans_id:String? = null)
data class queryParameter(val id: String? = "")
data class EmvCardData(var aid: String? = null, var iad: String? = null, var appLabel: String? = null, var pan: String? = null, var cardHolderName: String? = null, var cardSequenceNo:String? = null, var track2: String? = null, var cardExpiryDate: String? = null, var pindata: String? = null, var terminalCapabilities: String? = null, var unpredictablenumber: String? = null, var issuerapplicationdiscretionarydata: String? = null, var cryptograminformationdata: String? = null, var apptransactioncounter: String? = null, var transactiontype: String? = null, var terminalcountrycode: String? = null, var transactiondate: String? = null, var transactionamount:String? = null, var otheramount:String? = null, var cardholdervmresult: String? = null, var termialtype:String? = null, var currencycode: String? = null, var accType: String? = null, var iccData:String? = null, var Cryptogram: String? = null, var atc: String? = null, var aip: String? = null, var studentdata: StudentData? = null, var RRN: String? = null, var stan: String? = null, var realamount: String? = null, var iin:String? = null, var track1: String? = null, var terminalID: String? = null, var sub: Subscriptions? = null, var processorID: String? = null, var cardAcceptorNameLoc: String? = null, var bluetoothmacAddress:String? = null, var C1:String? = null, var C7:String? = null, var cardName:String? = null, var ac:String? = null, var tvr: String? = null, var tsi:String? = null, var ISWSwitchID:String? = null)

@Parcelize
data class POSTransactionResponse(var responseCode: String? = null, var responseDescription: String? = null, var transactionType: String? = null, var aid: String? = null, var expireDate: String? = null, var cardHolderName: String? = null, var cardType: String? = null, var accountType: String? = null, var terminalId: String? = null, var transDate: String? = null, var transTime: String? = null, var transRef: String? = null, var pan: String? = null, var amount: String? = null, var realAmount: Double? = 0.00 ,var customerName: String? = null, var authcode: String? = null, var stan: String? = null, var customerPhoneNo: String? = null, var merchantName: String? = null, var narration: String? = null, var rrn: String? = null,var gatewayID: Int? = null,var batchno:  String? = null, var sequenceno:  String? = null, var merchantid:  String? = null, var ac:  String? = null, var tvr:  String? = null, var tsi:  String? = null , val totalApprovedCount: Int? = 0, var totalDeclinedCount: Int? = 0, var totalApprovedAmount: Double? = 0.0, var totalDeclinedAmount: Double? = 0.0): Parcelable

@Parcelize
data class TransactionOnline(
    val transactionType: String? = null,
    var transacTime: String? = null,
    val vchno: String? = null,
    val transactionAmount: Double? = 0.0,
    val narration: String? = null
): Parcelable

@Parcelize
data class TransactionTotal(var totamount: Double? = null, var totCount: String? = null, var totCountApproved: String? = null, var totCountFailed: String? = null): Parcelable

data class virtual_account(val order_ref:String, val account_number:String, val bank_name:String, var mphone:String)


//VAS
enum class Vas_Home_ButtonClick(val id:Int) {
    TOP(6), PAY_TV(3), ELECTRIC_DISCO(2), COLLECTION(5), AIRTIME_AND_DATA(6), BETTING_AND_LOTTERY(7), CHURCH_COLLECTION(8), TRANSPORT_TOLL_PAYMENT(4)
}
enum class Top_Data_BillerID(val id:Int){
    MTN(2331), AIRTEL(2332), GLO(2333), NINEMOBILE(2334), SMILE(2337), IPNX(2345)
}
enum class Vas_VTU{
    MTN, GLO, AIRTEL, NINE_MOBILE
}

enum class Payment_Method(){
    WALLET, WEB_PAYMENT, POS_PAYMENT, USSD_PAYMENT, BONUS
}

enum class AppUpdateType(val ID: Int){
    NORMAL(1), FORCE(2)
}

enum class ProcessorType(val value: Int) {
    NIBSS_NUNS(0),
    NIBSS_POSVAS(1)
}
enum class TransactionType{
    OTHERS, INVENTORY, POS
}

enum class TransferType(val ID: Int){
    NIP_TRANSFER(1), WIPERPAY_ACCOUNT(6), QRCODETRANSFER(7)
}
enum class FCM_Notification {
    ACCOUNT_TO_ACCOUNT, NIP_CREDIT, GENERAL_MESSAGE_ALL_CLIENT
}

data class CustomerEnquiryRequestModel(val customerId : String, val orderId: String, val billerId: String, val billerSlug: String, val productName: String)

data class CustomerEnquiryResponseModel(val error: Boolean, val status: String, val message: String, val responseCode: String, val responseData: CustomerEnquiryModel?)

data class CustomerEnquiryModel(val billerName: String, val customer: CustomerModel, val statusCode: String, val minPayableAmount: Double?)

data class CustomerModel(val firstName: String, val lastName: String, val customerName: String, val meterNumber: String, val customerType: String, val canVend: Boolean, val address: String, val phoneNumber: String, val emailAddress: String)


data class VasTransactionProcess(val paymentReference: String, val customerId: String, val packageId:String, val phoneNumber:String, val amount:Double, var orderId: String? = null, var packageSlug: String? = null, var channel:String? = null, var customerName: String? = null, var email:String? = null, var accountNumber:String? = null, var accountType:String? = "" )

data class VasTransactionProcessResponseModel(val error: String, val status:String, val message: String, val responseCode: String, val transDate: String, val transTime: String, val responseData: RequeryTransactionRequest?)

data class RequeryTransactionRequest(val packageName: String, val tokenData:TokenData?, val paymentReference: String, val transactionId: String, val vendStatus: String, val narration: String, val statusCode: String, val amount: Double?, val convenienceFee: Double?, val customerMessage: String)

data class TokenData(val stdToken: StdToken?)

data class StdToken(val amount: String, val receiptNumber: String, val tariff: String, val units: String, val unitsType: String, val value: String)

data class  RequeryProcessResponseModel(val error: String, val status: String, val message: String, val responseCode: String, val responseData: RequeryReponseModel?)

data class RequeryReponseModel(val billerName: String, val customer: RequeryCustomer?, val paymentReference: String, val vendStatus: String, val narration: String, val statusCode: String, val amount: Double, val customerMessage: String, val orderId: String, val date: String, val confirmationTime: String)

data class RequeryCustomer(val customerName: String, val meterNumber: String, val accountNumber: String, val canVend: String)

data class PackagesModel(val id: Int, val name: String, val slug: String, val amount: Double?, val billerId: Int)
data class MessageData(val amount: String, val paymentRef: String, val terminalSerial: String, val accountType: String)
data class WebSocketMessage( val type: String, val terminalSerial: String,val message: String)

data class AdminChargeBackLogPOS( val TRRN: String, val AccountNo: String, val AccountName: String, val cbnSortCode: String, val CustomerPhoneno: String, val MPOSorPOS: MPOSorPOS, val emvCardaData: EmvCardData)
enum class MPOSorPOS{
    POS, MPOS
}

data class BoardMessage(
    val message: String,
    val details: String,
    val status: Int // 1 for active, 0 for inactive
)
data class MessageBoard(
    val status: Int, // Overall status
    val messages: List<BoardMessage>
)

enum class MenuOptions(val displayName: String) {
    ONLINE_TRANSACTION_HISTORY("Online Transaction History"),
    OFFLINE_TRANSACTION_HISTORY("Offline Transaction History"),
    END_OF_DAY("End Of Day"),
    SETTINGS("Settings");
}

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = ""
)



object  WPConvars {


    const val download_nus_key: String = "download_nus_key_value"
    const val download_pos_key: String = "download_pos_key_value"
    const val policyCancel: String = "widerpay_policycancel"
    const val key_api_id:String = "widerpay_api_id"
    const val key_api_key:String = "widerpay_api_key"
    const val signup_reset_devicechange:String = "signup_reset_devicechange_key"
    const val mobile_mac:String = "widerpay_mobile_mac"
    const val otp_key:String = "widerpay_otp_key"
    const val phone_number_key:String = "phoneNumber"
    const val hidebalance_key_id = "widerpay_hide_balance"
    const val pos_Interface_title = "pos_widerpat_interface_title"
    const val pos_interface_activity_received = "pos_interface_activity_received"
    const val pos_interface_activity_amount = "pos_interface_activity_amount"
    const val receipt = "widerpay_receipt_all"
    const val onboard_flag:String = "onboard_flag_status"
    const val widerpay_user_profile = "widerpay_user_profile"
    const val biometric_flag:String = "biometric_flag_status"
    const val secondLevelstatus:String = "second_level_status_user"
    const val balance_flag:String = "widerpay_merchant_balance"
    const val bluetooth_address_value:String = "bluetooth_address_value_location"
    const val bluetooth_response_code:Int = 1000
    const val widerpay_sortcode:String = "ETL"
    const val tooltip_flag:String = "tooltip_flag_status"
    const val timeout_flag:String = "timeout_flag_status"
    const val user_timeout_flag:String = "user_timeout_flag_status"
    const val intellifin_profile_setup_key:String = "profile_setup_intellifin_key"

    const val widerpay_fcm_toke:String = "widerpay_fcm_token"
    const val widerpay_fcm_responseData:String = "widerpay_fcm_responseData"
    const val widerpay_fcm_responseJsonData:String = "widerpay_fcm_responseJsondata"

    const val vas_determine_bottonClick = "vas_determine_bottonClick_Key"
    const val get_current_time:String = "get_current_time"
    const val get_widerpay_packageName = "com.elkanah.horizonpaywiderpay"
    const val update_force_flag:String = "update_force_flag_status"
    const val update_version_flag:String = "update_version_flag_status"

    const val loaded_emv_config_xml:String = "loaded_emv_config_xml"

    const val bonus_flag:String = "widerpay_merchant_bonus_balance"
    const val bluetooth_printer_address_value:String = "bluetooth_printer_address_value_location"
    const val merchant_name:String = "widerpay_merchant_name"
    const val previous_amount:String = "0"
    const val payment_ref:String = ""
    const val socket_information:String = "socket_information"
    const val socket_status_status:String = "socket_status_status"
    const val device_serial:String = "device_serial"
    const val network_status:String = "network_status"
    const val network_type:String = "network_type"
    const val admin_default_password:String = "4756"
    const val supervisor_default_password:String = "4756"
    const val host_default_password:String = "4756"
    const val admin_password:String = "admin_password"
    const val supervisor_password:String = "supervisor_password"
    const val host_password:String = "host_password"
    const val receipt_view_type:String = "0"
    const val biometric_flag_pay_pin:String = "biometric_flag_pay_pin"
    const val biometric_flag_pay_pin_user:String = "biometric_flag_pay_pin_user"
    const val biometric_flag_pay:String = "biometric_flag_pay_status"
    const val virtual_account_responseJsonData:String = "virtual_account_number"
    const val log_for_reversal:String = "log_for_reversal"
    const val notice_board:String = "notice_board"
    const val enable_pin_status:String = "enable_pin_status"
    const val pin_menu_access_values:String = "pin_menu_access_values"
    const val accessCode:String = "accessCode"
    const val existingParameterDownload:String = "existingParameterDownload"
    const val currentCartItems:String = "currentCartItems"
    const val transactionType:String = "transactionType"
    const val transactionData:String = "transactionData"
    const val transactionDiscount:String = "transactionDiscount"
    const val defaultStoreData:String = "defaultStoreData"
    const val saleID:String = "saleID"
    const val isEditMode:String = "isEditMode"

}


