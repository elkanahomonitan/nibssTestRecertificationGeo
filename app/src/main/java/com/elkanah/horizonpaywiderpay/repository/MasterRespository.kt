package com.elkanah.horizonpaywiderpay.repository

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteConstraintException
import android.graphics.*
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.elkanah.horizonpaywiderpay.BuildConfig
import com.elkanah.horizonpaywiderpay.R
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
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream
import java.text.DecimalFormat
import java.util.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine


class MasterRespository(private val context: Context) {
    private val api_key = BuildConfig.API_KEY
    private val mproxyRemote = WiderpayService.getInstance(context,false,0)
    private val mproxyDAOR = WiderpayLocalDB.getInstance(context).widerpayDAO


    suspend fun submitRegistration(request: Registration?): JsonResponse?{
        var mresponse:JsonResponse? = null
        val jsonbodyString:String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")

        val mresul = mproxyRemote.submitRegistration(encbody!!)
        if (mresul != null){
            mresponse = if (mresul.isSuccessful){
                val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            }else {
                JsonResponse("-01", mresul.raw().message)
            }
        }
        return  mresponse
    }


    suspend fun submitResetPassword(request: PhoneOnly?):JsonResponse? {
        var mresponse:JsonResponse? = null
        val jsonbodyString:String = Gson().toJson(request)
        val encbody: String? = ETLPerform.encrypt(jsonbodyString, "", api_key!!, "", "")

        val mresul = mproxyRemote.resetPassword(encbody!!)
        if (mresul != null){
            mresponse = if (mresul.isSuccessful){
                val mes = ETLPerform.decrypt(mresul.body().toString(), api_key!!)
                Gson()?.fromJson(mes, JsonResponse::class.java)
            }else {
                JsonResponse("-01", mresul.raw().message)
            }
        }
        return  mresponse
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
    public suspend fun refreshBanks(){
        fetchFromAPI()?.forEach {
            try {
                val mm = mproxyDAOR.addAllBanks(it)
            } catch (e: SQLiteConstraintException) {
                val mm = e.message
            }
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
    suspend fun getRegistrationOnly(): Registration? {
        var mresponse:Registration? = null
        try {
            mresponse = mproxyDAOR.getOnlyRegister(1)
        }catch (e:Exception){
            val mm = e.message
        }
       return  mresponse
    }



    fun shareViewAsImage(view: View?) {
        if (isStoragePermissionAccepted()) {
            val i = Intent(Intent.ACTION_SEND)
            i.type = "image/*"
            val stream = ByteArrayOutputStream()
            /*compress(Bitmap.CompressFormat.PNG, 100, stream);
        byte[] bytes = stream.toByteArray();*/i.putExtra(
                Intent.EXTRA_STREAM,
                getImageUri(context, getBitmapFromView(view!!)!!)
            )
            try {
                context.startActivity(Intent.createChooser(i, "WiderPay Receipt..."))
            } catch (ex: ActivityNotFoundException) {
                ex.printStackTrace()
            }
        }
    }
    private fun isStoragePermissionAccepted(): Boolean {
        return if (ContextCompat.checkSelfPermission(
                context.getApplicationContext(),
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            true
        } else {
            ActivityCompat.requestPermissions(
                context as Activity, arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ),
                0
            )
            Toast.makeText(context, "Try again after accepting permission", Toast.LENGTH_SHORT)
                .show()
            false
        }
    }
    fun getImageUri(inContext: Context, inImage: Bitmap): Uri? {
        val bytes = ByteArrayOutputStream()
        inImage.compress(Bitmap.CompressFormat.JPEG, 100, bytes)
        val path =
            MediaStore.Images.Media.insertImage(inContext.contentResolver, inImage, "Title", null)
        return Uri.parse(path)
    }
    fun getBitmapFromView(view: View): Bitmap? {
        // Define a bitmap with the same size as the view
        val returnedBitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        // Bind a canvas to it
        val canvas = Canvas(returnedBitmap)
        // Get the view's background
        val bgDrawable = view.background
        if (bgDrawable != null) // has background drawable, then draw it on the canvas
            bgDrawable.draw(canvas) else  // does not have background drawable, then draw white background on the canvas
            canvas.drawColor(Color.WHITE)
        // draw the view on the canvas
        view.draw(canvas)
        // return the bitmap
        return returnedBitmap
    }
    fun toastMessage(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
    fun currencyFormatter(num: Double): String? {
        //double m = Double.parseDouble(num);
        val formatter = DecimalFormat("###,###.##")
        return formatter.format(num)
    }

    fun generateQRCode(text: String, size: Int): Bitmap? {
        val hints = Hashtable<EncodeHintType, Any>()
        hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
        hints[EncodeHintType.ERROR_CORRECTION] = ErrorCorrectionLevel.H
        hints[EncodeHintType.MARGIN] = 1
        val myLogo = BitmapFactory.decodeResource(context.resources, R.drawable.widerpay_logo_white_bg)

        try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)

            // Calculate the size and position of the logo
            val logoSize = width / 8 // adjust this value to change logo size
            val logoX = (width - logoSize) / 2
            val logoY = (height - logoSize) / 2

            // Create a new Bitmap and draw the QR code and logo onto it
            val combinedBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(combinedBitmap)
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            canvas.drawBitmap(Bitmap.createScaledBitmap(myLogo, logoSize, logoSize, false), logoX.toFloat(), logoY.toFloat(), null)
            return combinedBitmap
        } catch (e: WriterException) {
            e.printStackTrace()
            return null
        }
    }

    private fun mergeBitmaps(qrCode: Bitmap, myLogo: Bitmap): Bitmap? {
        val bmOverlay = Bitmap.createBitmap(qrCode.width, qrCode.height, qrCode.config)
        val canvas = Canvas(bmOverlay)
        canvas.drawBitmap(
            myLogo,
            ((qrCode.width - myLogo.width) / 2).toFloat(),
            ((qrCode.height - myLogo.height) / 2).toFloat(),
            null
        )
        canvas.drawBitmap(qrCode, Matrix(), null)
        return bmOverlay
    }

}