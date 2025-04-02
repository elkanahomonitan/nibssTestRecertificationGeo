package com.elkanah.horizonpaywiderpay.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import com.elkanah.horizonpaywiderpay.BuildConfig
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.models.CategoryResult
import com.elkanah.horizonpaywiderpay.models.InventoryProductCategory
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.PhoneOnly
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.UserAccount
import com.elkanah.horizonpaywiderpay.models.VasCustomerBase
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.services.WiderpayLocalDB
import com.elkanah.horizonpaywiderpay.services.WiderpayService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class InventoryRepository(private val context: Context) {

    private val api_key = BuildConfig.API_KEY
    private val mproxyRemote = WiderpayService.getInstance(context, false, 0)
    private val mproxyDAOR = WiderpayLocalDB.getInstance(context).widerpayDAO


    suspend fun addInvProductCategoryToDAOR(productCategory: InventoryProductCategory?): CategoryResult {
        return productCategory?.let {
            val trimmedCategoryName = it.categoryName.trim()
            val exists = mproxyDAOR.isCategoryExists(it.customerId, trimmedCategoryName) > 0

            if (exists) {
                CategoryResult.AlreadyExists // Category exists
            } else {
                val rowId = mproxyDAOR.addInventoryProductCategory(it.copy(categoryName = trimmedCategoryName))
                if (rowId > 0) CategoryResult.Added else CategoryResult.Failed
            }
        } ?: CategoryResult.Failed
    }


    suspend fun getInvProductCategory(cus_ID: String): List<InventoryProductCategory>? {
        return mproxyDAOR.getProdCategoriesList(cus_ID)
    }

    suspend fun getInvProducts(cus_ID: String): List<InventoryProducts>? {
        return mproxyDAOR.getProductsList(cus_ID)
    }


    suspend fun addInvProductToDAOR(product: InventoryProducts?): CategoryResult {
        return product?.let {
            val trimmedProductName = it.productName.trim()
            val exists = mproxyDAOR.isProductExists(it.customerID, trimmedProductName) > 0

            if (exists) {
                CategoryResult.AlreadyExists // Category exists
            } else {
                val rowId = mproxyDAOR.addInventoryProduct(it.copy(productName = trimmedProductName))
                if (rowId > 0) CategoryResult.Added else CategoryResult.Failed
            }
        } ?: CategoryResult.Failed
    }


    fun generateUniqueId(): Long {
        return System.currentTimeMillis()
    }

    fun getFirstTwoLettersCapitalized(input: String?): String {
        if (input.isNullOrEmpty() && input?.length!! < 2) {
            return ""
        }
        // Take first two letters and capitalize
        return input.take(2).uppercase()
    }

    fun decodeBase64ToBitmap(base64Str: String): Bitmap? {
        return try {
            val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: IllegalArgumentException) {
            e.printStackTrace()
            null
        }
    }

    fun getCircularBitmap(bitmap: Bitmap): Bitmap {
        val size = Math.min(bitmap.width, bitmap.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)

        val canvas = Canvas(output)
        val paint = Paint()
        val rect = Rect(0, 0, size, size)

        paint.isAntiAlias = true
        paint.shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)

        val radius = size / 2f
        canvas.drawCircle(radius, radius, radius, paint)

        return output
    }



}