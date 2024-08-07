package com.elkanah.horizonpaywiderpay.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import com.elkanah.horizonpaywiderpay.BuildConfig
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.PhoneOnly
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.UserAccount
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.services.WiderpayLocalDB
import com.elkanah.horizonpaywiderpay.services.WiderpayService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class VerifyPhoneRepository(private val context: Context) {

    private val api_key = BuildConfig.API_KEY

        private val mproxyRemote = WiderpayService.getInstance(context, false, 0)
        private val mproxyDAOR = WiderpayLocalDB.getInstance(context).widerpayDAO

        suspend fun checkPhoneNo(phoneNoModel: PhoneOnly): JsonResponse?
        {
                var mresponse:JsonResponse? = null
                val jsonbodyString:String = Gson().toJson(phoneNoModel)
                val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")

                val mresul = mproxyRemote.checkPhoneNumber(encbody!!)
                if (mresul != null){
                        if (mresul.isSuccessful){
                                val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                                mresponse = Gson()?.fromJson(mes, JsonResponse::class.java)
                        }else {
                                mresponse = JsonResponse("-01", mresul.errorBody().toString())
                        }
                }
                return mresponse
        }

       suspend fun SendOTP(phoneNoModel: PhoneOnly):JsonResponse?
       {
           var mresponse:JsonResponse? = null
           val jsonbodyString:String = Gson().toJson(phoneNoModel)
           val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")

           val mresul = mproxyRemote.sendOTP(encbody!!)
           if (mresul != null){
               if (mresul.isSuccessful){
                   val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                   mresponse = Gson()?.fromJson(mes, JsonResponse::class.java)
               }else {
                   mresponse = JsonResponse("-01", mresul.errorBody().toString())
               }
           }
           return mresponse;
       }
    suspend fun validateOTP(phoneNoModel: PhoneOnly):JsonResponse?
    {
        var mresponse:JsonResponse? = null
        val jsonbodyString:String = Gson().toJson(phoneNoModel)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")

        val requeryService = WiderpayService.getInstance(context, true, 0 )
        val mresul = requeryService.validateOTP(encbody!!)
        if (mresul != null){
            mresponse = if (mresul.isSuccessful){
                val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            }else {
                JsonResponse("-01", mresul.errorBody().toString())
            }
        }
        return mresponse;
    }
    suspend fun addRegistrationToDAOR(registration: Registration?, api_ID:String?, api_Key:String?):Boolean
    {
        var mflag:Boolean = false
        if (registration != null && api_ID != null && api_key != null) {
            registration.id = 1
            registration.cpin = null; registration.username = null; registration.user_password = null
            registration.api_token = api_Key
            val mresponse =  mproxyDAOR.addRegistration(registration)
            FlatFile.prefs.push(WPConvars.key_api_id, api_ID)
            FlatFile.prefs.push(WPConvars.widerpay_user_profile, Gson().toJson(registration))
            addBanksIFNotExist()
            mflag = true
        }
        return mflag
    }
    private suspend fun addBanksIFNotExist() {
        try {
            val bankonly = mproxyDAOR.getOneBankOnly()
            if (bankonly == null) {
                fetchFromAPI()?.forEach {
                    try {
                        val mm = mproxyDAOR.addAllBanks(it)
                    } catch (e: SQLiteConstraintException) {
                        val mm = e.message
                    }
                }
            }else {
                /*val mm2 =   getListBankUssd()
                val mmm  = 7*/
            }
        }catch (e:Exception){
            val mm = e.message
        }
    }
    private suspend fun fetchFromAPI(): List<Banks_entity>? {
        var mresponse: List<Banks_entity>? = null
        val request = UserAccount("", "", "user")
        val jsonbodyString:String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")
        val mresult = mproxyRemote.getAllBanks(encbody!!)
        if (mresult != null){
            mresponse = if (mresult.isSuccessful) {
                val mes = ETLPerform.decrypt(mresult.body().toString(), api_key!!)
                val typeToken = object : TypeToken<List<Banks_entity>>() {}.type
                Gson()?.fromJson<List<Banks_entity>>(mes, typeToken)
            }else{
                null
            }
        }
        return  mresponse
    }
   suspend fun checkEmailIfExist(value: String?): JsonResponse? {
        var mresponse:JsonResponse? = null
        val model = PhoneOnly("", "", value, "")

        val jsonbodyString:String = Gson().toJson(model)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")

        val mresul = mproxyRemote.checkEmailIfExist(encbody!!)
        if (mresul != null){
            mresponse = if (mresul.isSuccessful){
                val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            }else {
                JsonResponse("-E01", mresul.raw().message)
            }
        }
        return  mresponse
    }

    fun landScape(v_main: LinearLayout, v_one: View, v_two: View, v_three: View, mFlag: Int) {
        when(mFlag){
            0 -> {
                //Toast.makeText(this, "landscape", Toast.LENGTH_SHORT).show();
                val mainMe: LinearLayout = v_main
                mainMe.orientation = LinearLayout.HORIZONTAL
                val viewOne: View = v_one
                val layoutParamsOne = viewOne.layoutParams as LinearLayout.LayoutParams
                layoutParamsOne.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsOne.height = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsOne.weight = 3.0f
                viewOne.layoutParams = layoutParamsOne
                val viewTwo: View = v_two
                val layoutParamsTwo = viewTwo.layoutParams as LinearLayout.LayoutParams
                layoutParamsTwo.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsTwo.height = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsTwo.weight = 3.0f
                layoutParamsTwo.gravity = ConstraintLayout.LayoutParams.END
                viewTwo.layoutParams = layoutParamsTwo
            }
            1 -> {
                val mainMe: LinearLayout = v_main
                mainMe.orientation = LinearLayout.HORIZONTAL

                val viewOne: View = v_one
                val layoutParamsOne = viewOne.layoutParams
                layoutParamsOne.width = 500
                layoutParamsOne.height = ConstraintLayout.LayoutParams.MATCH_PARENT
                viewOne.layoutParams = layoutParamsOne

                val viewTwo: View = v_two
                val layoutParamsTwo = viewTwo.layoutParams
                layoutParamsTwo.width = 0
                layoutParamsTwo.height = ConstraintLayout.LayoutParams.MATCH_PARENT
                viewTwo.layoutParams = layoutParamsTwo

                val viewThree: View = v_three
                val layoutParamsThree = viewThree.layoutParams
                layoutParamsThree.width = 0
                layoutParamsThree.height = ConstraintLayout.LayoutParams.MATCH_PARENT
                viewThree.layoutParams = layoutParamsThree
            }
        }
    }


    fun portScape(v_main: LinearLayout, v_one: View, v_two: View, v_three: View, mFlag: Int) {
        when(mFlag){

            0 -> {
                //Toast.makeText(this, "portrait", Toast.LENGTH_SHORT).show();
                val mainMe: LinearLayout = v_main
                mainMe.orientation = LinearLayout.VERTICAL
                val viewOne: View = v_one
                val layoutParamsOne = viewOne.layoutParams as LinearLayout.LayoutParams
                layoutParamsOne.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsOne.height = ConstraintLayout.LayoutParams.WRAP_CONTENT
                layoutParamsOne.weight = 0.0f
                viewOne.layoutParams = layoutParamsOne
                val viewTwo: View = v_two
                val layoutParamsTwo = viewTwo.layoutParams as LinearLayout.LayoutParams
                layoutParamsTwo.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsTwo.height = ConstraintLayout.LayoutParams.WRAP_CONTENT
                layoutParamsTwo.weight = 3.0f
                viewTwo.layoutParams = layoutParamsTwo
            }
            1 -> {
                val mainMe: LinearLayout = v_main
                mainMe.orientation = LinearLayout.VERTICAL

                val viewOne: View = v_one
                val layoutParamsOne = viewOne.layoutParams
                layoutParamsOne.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsOne.height = 0
                viewOne.layoutParams = layoutParamsOne

                val viewTwo: View = v_two
                val layoutParamsTwo = viewTwo.layoutParams
                layoutParamsTwo.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsTwo.height = 0
                viewTwo.layoutParams = layoutParamsTwo

                val viewThree: View = v_three
                val layoutParamsThree = viewThree.layoutParams
                layoutParamsThree.width = ConstraintLayout.LayoutParams.MATCH_PARENT
                layoutParamsThree.height = 0
                viewThree.layoutParams = layoutParamsThree
            }
        }
    }

}