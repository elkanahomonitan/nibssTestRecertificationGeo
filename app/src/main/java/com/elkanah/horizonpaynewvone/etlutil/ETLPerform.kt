package com.elkanah.horizonpaynewvone.etlutil

import android.content.Context
import android.text.TextUtils
import com.elkanah.horizonpaynewvone.models.*
import com.elkanah.horizonpaynewvone.models.WPConvars
import com.google.gson.Gson
import com.nimbusds.jose.*
import com.nimbusds.jose.crypto.PasswordBasedDecrypter
import com.nimbusds.jose.crypto.PasswordBasedEncrypter
import com.nimbusds.jwt.EncryptedJWT
import org.json.JSONObject
import java.lang.Exception
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

object ETLPerform {
    fun encrypt(
        payloadBody: String?,
        appID: String?,
        apiKey: String,
        macAddress: String?,
        OTP: String?
    ): String? {
        return try {
            val sharedKey = apiKey.toByteArray()
            var appIDJson: String? = ""
            if (!TextUtils.isEmpty(appID) && appID?.length!! > 5) {
                val appIDModel = AppIDJsonClass(appID, macAddress, OTP)
                appIDJson = Gson().toJson(appIDModel)
            }
            val jweHeader =
                JWEHeader.Builder(JWEAlgorithm.PBES2_HS256_A128KW, EncryptionMethod.A256CBC_HS512)
                    .contentType("text/plain").customParam("AppID", appIDJson).build()
            val jweObject = JWEObject(jweHeader, Payload(payloadBody))
            jweObject.encrypt(PasswordBasedEncrypter(sharedKey, sharedKey.size, 1000))
            jweObject.serialize()
        } catch (e: Exception) {
            null
        }
    }

    fun decrypt(encryptedStr: String?, apiKey: String?): String? {
        return try {
            val encryptedJWT = EncryptedJWT.parse(encryptedStr)
            encryptedJWT.decrypt(PasswordBasedDecrypter(apiKey))
            val payload = encryptedJWT.payload
            payload.toString()
        } catch (e: Exception) {
            null
        }
    }
    fun getTrx(): String {
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS")
        return dateFormat.format(calendar.time).toString().replace("-","").replace(":","").replace(".","").replace(" ", "")
    }
    fun approximateTwoDecimal(value: Double): String {
        val decimalFormat = DecimalFormat("#.##")
        return decimalFormat.format(value)
    }
    fun getCurrentDate(): String {
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd")
        return dateFormat.format(calendar.time).toString()
    }
    fun getCurrentTime(): String {
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS")
        return dateFormat.format(calendar.time).toString()
    }
    fun getRegistrationFile(): Registration? {
        val jsonRegistration:String = FlatFile.prefs.pull(WPConvars.widerpay_user_profile, "")
        if (!jsonRegistration.isNullOrBlank()){
            return  Gson().fromJson(jsonRegistration, Registration::class.java)
        }
        return null
    }
    fun getPreviousAmount(): String {
        val pAmount = FlatFile.prefs.pull(WPConvars.previous_amount, "0")
        if (!pAmount.isNullOrBlank()){
            return  pAmount
        }
        return "0"
    }
    fun getWebSocketStatus(): String {
        val cStatus = FlatFile.prefs.pull(WPConvars.socket_connection_status, "0")
        if (!cStatus.isNullOrBlank()){
            return  cStatus
        }
        return "0"
    }
    fun getTrxWithMerchantID(merchantID:String) : String {
        return if (!merchantID.isNullOrBlank() && merchantID.length >= 4){
            merchantID.substring(3) + getTrx()
        }else {
            getTrx()
        }
    }
    fun isValidJson(jsonString: String): Boolean {
        try {
            JSONObject(jsonString)
            return true
        } catch (ex: Exception) {
            return false
        }
    }

    fun ConvertToAppUpdate(vid: Int): AppUpdateType? {
        return AppUpdateType.values().find { it.ID == vid }
    }
}