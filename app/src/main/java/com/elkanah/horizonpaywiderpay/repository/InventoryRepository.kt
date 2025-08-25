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
import androidx.room.Transaction
import com.elkanah.horizonpaywiderpay.BuildConfig
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.models.CategoryResult
import com.elkanah.horizonpaywiderpay.models.InventoryProductCategory
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.PhoneOnly
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.Sales
import com.elkanah.horizonpaywiderpay.models.SalesItem
import com.elkanah.horizonpaywiderpay.models.StoreEntity
import com.elkanah.horizonpaywiderpay.models.Stores
import com.elkanah.horizonpaywiderpay.models.UserAccount
import com.elkanah.horizonpaywiderpay.models.VasCustomerBase
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.services.RequeryService
import com.elkanah.horizonpaywiderpay.services.WiderpayLocalDB
import com.elkanah.horizonpaywiderpay.services.WiderpayService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.text.DecimalFormat
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class InventoryRepository(private val context: Context) {

    private val api_key = BuildConfig.API_KEY
    private val mproxyRemote = WiderpayService.getInstance(context, false, 0)
    private val mproxyDAOR = WiderpayLocalDB.getInstance(context).widerpayDAO
    private val projectId = "widerpayhorizonpay"
    private val collectionName = "widerpayinv"

    private val api_token = "GpUD0/faGgI5sqKj0EACR7yyDKoyBybE"
    //private  val pri_mobile_mac = FlatFile.prefs.pull<String>(WPConvars.mobile_mac)

    private val defaultKey = api_token

    private val pri_api_id: String by lazy {
        try {
            FlatFile.prefs.pull<String>(WPConvars.key_api_id) ?: defaultKey
        } catch (e: Exception) {
            e.printStackTrace() // Log the exception
            defaultKey // Provide a default value
        }
    }



    suspend fun createStoreOnline(request: StoreEntity, appID: String): JsonResponse? {
        var mresponse: JsonResponse? = null
        val jsonbodyString: String = Gson().toJson(request)
        val encbody: String? =
            ETLPerform.encrypt(jsonbodyString, appID, api_token!!, "", "")
        try {
            val requeryService = WiderpayService.getInstance(context, true, 3)
            val mresul = requeryService.addNewStore(encbody!!)
            if (mresul != null) {
                Log.d("respDee_", mresul.body().toString())
                mresponse = if (mresul.isSuccessful) {
                    val mes = ETLPerform.decrypt(mresul.body().toString(), api_token!!)
                    Gson().fromJson(mes, JsonResponse::class.java)
                } else {
                    null
                }
            }
        } catch (e: SocketTimeoutException) {
            mresponse = null
        } catch (e: Exception) {
            mresponse = null
        }
        return mresponse
    }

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

    suspend fun addInvStoreToDAOR(storeData: Stores?): CategoryResult {
        return storeData?.let {
            val trimmedCategoryName = it.storeName.trim()
            val exists = mproxyDAOR.isStoreExists(it.ownerID, trimmedCategoryName) > 0

            if (exists) {
                CategoryResult.AlreadyExists // Category exists
            } else {
                val rowId = mproxyDAOR.addInventoryStore(it.copy(storeName = trimmedCategoryName))
                if (rowId > 0) CategoryResult.Added else CategoryResult.Failed
            }
        } ?: CategoryResult.Failed
    }
    suspend fun getRegistrationOnly(): Registration? {
        return mproxyDAOR.getOnlyRegister(1)
    }

    suspend fun getInvStore(cus_ID: String): List<Stores>? {
        return mproxyDAOR.getStoreList(cus_ID)
    }

    suspend fun getInvProductCategory(cus_ID: String): List<InventoryProductCategory>? {
        return mproxyDAOR.getProdCategoriesList(cus_ID)
    }

    suspend fun getInvProducts(cus_ID: String): List<InventoryProducts>? {
        return mproxyDAOR.getProductsList(cus_ID)
    }

    suspend fun getInvProductByID(cus_ID: String, productID: String):InventoryProducts? {
        return mproxyDAOR.getProduct(cus_ID, productID)
    }

    suspend fun getInvSales(cus_ID: String): List<Sales>? {
        return mproxyDAOR.getSalesList(cus_ID)
    }

    suspend fun getInvSalesItem(saleID: String): List<SalesItem>? {
        return mproxyDAOR.getSalesItemList(saleID)
    }

    suspend fun deleteInvProductByID(cus_ID: String, productID: String):Int? {
        return mproxyDAOR.deleteProductByProductID(cus_ID, productID)
    }

    suspend fun getTotalSalesItemQuantity(cusID: String):Int? {
        return mproxyDAOR.getTotalQuantityForCustomer(cusID)
    }
    suspend fun deleteAllSale():Int? {
        return mproxyDAOR.deleteAllSales()
    }


    suspend fun stockInvProduct(cus_ID: String, productID: String, productQty: Int, flag: Boolean){
        val product = mproxyDAOR.getProduct(cus_ID, productID)
        if(flag){
            product?.let {
                it.productQuantity = (it.productQuantity + productQty).coerceAtLeast(0)
                mproxyDAOR.addInventoryProduct(it)
            }
        }else{
            product?.let {
                it.productQuantity = (it.productQuantity - productQty).coerceAtLeast(0)
                mproxyDAOR.addInventoryProduct(it)
            }
        }

    }

    suspend fun addInvProductToDAOR(product: InventoryProducts?, flag: Boolean): CategoryResult {
        return product?.let {
            val trimmedProductName = it.productName.trim()
            val exists = mproxyDAOR.isProductExists(it.customerID, trimmedProductName) > 0

            return when {
                exists && !flag -> CategoryResult.AlreadyExists
                else -> {
                    val rowId = mproxyDAOR.addInventoryProduct(
                        it.copy(productName = trimmedProductName)
                    )
                    when {
                        rowId > 0 && flag -> CategoryResult.Updated
                        rowId > 0 -> CategoryResult.Added
                        else -> CategoryResult.Failed
                    }
                }
            }
        } ?: CategoryResult.Failed
    }

    suspend fun updateInvProduct(product: InventoryProducts){
            product?.let {
                //it.productQuantity = (it.productQuantity + productQty).coerceAtLeast(0)
                mproxyDAOR.addInventoryProduct(it)
            }
    }

    @Transaction
    suspend fun addInvSalesToDAOR(sales: Sales?, saleItems: List<SalesItem>): Int {
        if (sales == null || saleItems.isEmpty()) return 0

        return try {
            // 1. Save main sales record
            val salesRowId = mproxyDAOR.addInventorySales(sales)
            if (salesRowId <= 0) return 0

            // 2. Save all items (batch insert)
            val itemRowIds = mproxyDAOR.addInventorySalesItem(saleItems)

            // Verify all items were inserted
            if (itemRowIds.size != saleItems.size) {
                saleItems.forEach { item ->
                    try {
                        var dd = mproxyDAOR.insert(item)
                        Log.w("SalesRepo", "Single inserts___${dd.toString()}__${item.productID}")
                    } catch (e: Exception) {
                        Log.e("SalesRepo", "Failed to insert item ${item.productID}", e)
                    }
                }
                Log.w("SalesRepo", "Only ${itemRowIds.size} of ${saleItems.size} items saved")
                return 0
            }

            // 3. Update inventory quantities
            saleItems.forEach { salesItem ->
                mproxyDAOR.getProduct(sales.customerID, salesItem.productID)?.let { product ->
                    //println("Before: productID=${salesItem.productName}, productQuantity=${product.productQuantity}")
                    product.productQuantity = (product.productQuantity - salesItem.quantity).coerceAtLeast(0)
                    //println("After: productID=${salesItem.productName}, productQuantity=${product.productQuantity}")
                    mproxyDAOR.addInventoryProduct(product)
                }
            }

            salesRowId.toInt()
        } catch (e: Exception) {
            Log.e("SalesRepo", "Failed to save sales", e)
            0
        }
    }

    @Transaction
    suspend fun addInvSalesItemsToDAOR(sales: Sales?, saleItems: List<SalesItem>): Int {
        if (sales == null || saleItems.isEmpty()) return 0

        return try {

            /*
            // 2. Try batch insert first
            val batchSuccess = try {
                val itemRowIds = mproxyDAOR.addInventorySalesItem(saleItems)
                Log.w("SalesRepo", "Batch Done__$itemRowIds")
                itemRowIds.size == saleItems.size
            } catch (e: Exception) {
                false
            }

             */

            // 3. Fallback to individual inserts if batch failed
            //if (!batchSuccess) {
                //Log.w("SalesRepo", "Batch insert failed, falling back to individual inserts")
                saleItems.forEach { item ->
                    try {
                        var dd = mproxyDAOR.insert(item)
                        Log.w("SalesRepo", "Single inserts___${dd.toString()}__${item.productID}")
                    } catch (e: Exception) {
                        Log.e("SalesRepo", "Failed to insert item ${item.productID}", e)
                    }
                }
           // }

            // 4. Update inventory
            saleItems.forEach { salesItem ->
                mproxyDAOR.getProduct(sales.customerID, salesItem.productID)?.let { product ->
                    product.productQuantity = (product.productQuantity - salesItem.quantity).coerceAtLeast(0)
                    mproxyDAOR.addInventoryProduct(product)
                }
            }

            1
        } catch (e: Exception) {
            Log.e("SalesRepo", "Failed to save sales", e)
            0
        }
    }

    fun getStoredStoreInfo(): Stores {
        val jsonStore = FlatFile.prefs.pull<String>(WPConvars.defaultStoreData, "").orEmpty()
        val vStore: Stores? = Gson().fromJson(jsonStore, Stores::class.java)

        return if (vStore != null) {
            Stores(vStore.storeID, vStore.storeName, vStore.storeLocation, vStore.ownerID)
        } else {
            Stores("", "", "", "")
        }
    }

    fun storeEditMode(flag: Boolean): Boolean {
        FlatFile.prefs.push(WPConvars.isEditMode, flag)
        return true
    }
    fun getEditMode(): Boolean {
        return  FlatFile.prefs.pull<Boolean>(WPConvars.isEditMode, false)
    }


    suspend fun pushToFirestore(
        requestType: String,
        cusID: String,
        dataID: String,
        data: Map<String, Any>
    ): Triple<String, String, ResponseBody?> {
        var mresponse: ResponseBody? = null
        var code = "505" // Default code for an
        var msg = "Unknown Error"
        var docID = "";
        var terminalID = "storeID"
        try {

            docID =
                requestType + "_" + cusID + "_" + dataID
            Log.d("DEE_FIREBASE", docID)
            //var baseUrl = "https://widerpayhorizonpay-default-rtdb.firebaseio.com/$merch.json/"
            val baseUrl = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/$cusID/$docID/"
            val fields = data.mapValues { mapOf("stringValue" to it.value) }
            val bodyMap = mapOf("fields" to fields)
            val gson = Gson()
            val jsonBody = gson.toJson(bodyMap)
            val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

            //val jsonData = convertListToJson(request)
            //val baseurlAndAct = setupProfile?.requery?.let { parseUrl(it) }
            val requeryService = RequeryService.getInstance(context, baseUrl, true)
            val mresul = requeryService.genericFirestoreAPI("", requestBody)
            if (mresul != null) {
                if (mresul.isSuccessful) {
                    mresponse = mresul.body()
                    code = "00"
                } else if (!mresul.isSuccessful) {
                    code = "00"
                    msg = mresul.errorBody()?.string().toString()
                }
            }


        } catch (e: SocketTimeoutException) {
            msg = e.message.toString()
        } catch (e: Exception) {
            msg = e.message.toString()
        }
        return Triple(code, msg, mresponse)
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

    fun currencyFormatter(input: Double): String? {
        try {
            val formatter = DecimalFormat("#,##0.00")
            return formatter.format(input)
        } catch (e: NumberFormatException) {
            // Handle the case where the input is not a valid number
            e.printStackTrace()
            return null
        }
    }



}