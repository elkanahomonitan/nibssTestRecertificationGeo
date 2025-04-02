package com.elkanah.horizonpaywiderpay.viewmodels

import android.content.Context
import android.graphics.Bitmap
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.Base64
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import androidx.databinding.BindingAdapter
import androidx.databinding.InverseBindingAdapter
import androidx.databinding.InverseBindingListener
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.CategoryResult
import com.elkanah.horizonpaywiderpay.models.CustomerEnquiryResponseModel
import com.elkanah.horizonpaywiderpay.models.InventoryProductCategory
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.VasCustomerBase
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.DecimalFormat
import java.text.NumberFormat

class AddProductViewModel(private val mproxy: InventoryRepository) : ViewModel() {
    val amountText = MutableLiveData<String?>()
    val enteredCategory = MutableLiveData<String?>()
    val cus_ID = MutableLiveData<String>()

    var job: Job? = null
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent

    val prodCategorySelected = MutableLiveData<InventoryProductCategory?>()
    val prodCategoryName = MutableLiveData<String?>()
    private val _prodCategoryList = MutableLiveData<List<InventoryProductCategory>?>()
    val prodCategoryList: LiveData<List<InventoryProductCategory>?>
        get() = _prodCategoryList
    private val _productsList = MutableLiveData<List<InventoryProducts>?>()
    val productsList: LiveData<List<InventoryProducts>?>
        get() = _productsList
    val catNameShort = MutableLiveData<String?>()
    val product = MutableLiveData<InventoryProducts?>()

    val productCostPrice = MutableLiveData<String>()
    val productSellingPrice = MutableLiveData<String>()


    init {
        val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "").orEmpty()
        val vreg: Registration? = Gson().fromJson(jsonString, Registration::class.java)
        cus_ID.value = vreg?.cus_ID?.takeIf { it.isNotEmpty() } ?: ""
        product.value = InventoryProducts(0)
        getInvProdCategories();
    }

    fun addNewProduct() {
        val currentProduct = product.value ?: run {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Product not initialized")
            return
        }
        try {

            currentProduct.apply {
                productID = mproxy.generateUniqueId()
                productRef = System.currentTimeMillis().toString()
                customerID = cus_ID.value ?: ""
                productCategoryID = prodCategorySelected.value?.productCategoryID ?: 0L
            }

            if (currentProduct.validateProductFields()) {
                //_viewModelEvent.value = VMEvent.TOASTDIALOG("Product will be saved")
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
                job = viewModelScope.launch {
                    try {
                        if (cus_ID.value!!.isNotEmpty()) {

                            val result = mproxy.addInvProductToDAOR(currentProduct)
                            _viewModelEvent.value = when (result) {
                                CategoryResult.Added -> VMEvent.TOASTDIALOG("Product added successfully!")
                                CategoryResult.AlreadyExists -> VMEvent.TOASTDIALOG("Product already exists!")
                                CategoryResult.Failed -> VMEvent.TOASTDIALOG("Failed to add product.")
                            }

                            product.value = InventoryProducts(0)
                        } else {
                            VMEvent.TOASTDIALOG("Failed to add product. No ID Found.")
                        }
                    } catch (e: Exception) {
                        showerror("Error: ${e.message}")
                    } finally {
                        showerror("Done")
                    }
                }
            }

        } catch (ex: Exception) {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Validation error: ${ex.message}")
        }
    }


    fun popAddCategory() {
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("popAddCategory", 1)
    }

    fun populateCategry() {
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("populateCategry", 2)
    }

    fun addProduct() {
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("addProduct", 3)
    }

    fun addImage() {
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("addImage", 4)
    }

    fun makeSales() {
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("makeSales", 5)
    }

    fun viewCart() {
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("viewCart", 6)
    }


    fun addProductCategory(enteredCategory: String) {
        if (enteredCategory.isBlank()) return // Avoid unnecessary execution

        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)

        job = viewModelScope.launch {
            try {
                if (cus_ID.value!!.isNotEmpty()) {
                    val productCategory = InventoryProductCategory(
                        productCategoryID = mproxy.generateUniqueId(),
                        customerId = cus_ID.value!!, // Replace with actual customer ID
                        categoryName = enteredCategory.trim()
                    )

                    val result = mproxy.addInvProductCategoryToDAOR(productCategory)

                    _viewModelEvent.value = when (result) {
                        CategoryResult.Added -> VMEvent.TOASTDIALOG("Category added successfully!")
                        CategoryResult.AlreadyExists -> VMEvent.TOASTDIALOG("Category already exists!")
                        CategoryResult.Failed -> VMEvent.TOASTDIALOG("Failed to add category.")
                    }

                    getInvProdCategories()
                } else {
                    VMEvent.TOASTDIALOG("Failed to add category. No ID Found.")
                }
            } catch (e: Exception) {
                showerror("Error: ${e.message}")
            } finally {
                showerror("Done")
            }
        }
    }

    private fun getInvProdCategories() {
        viewModelScope.launch {
            try {
                if (cus_ID.value!!.isNotEmpty()) {
                    val mresponse = mproxy.getInvProductCategory(cus_ID.value!!)
                    if (mresponse != null) {
                        _prodCategoryList.value = mresponse
                    }
                }
            } catch (e: NoConnectivityException) {
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            } catch (e: Exception) {
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            }
        }
    }

    fun getSelectedProdCategory(productCategory: InventoryProductCategory?) {
        try {
            prodCategorySelected.value = productCategory; prodCategorySelected.value.let {
                prodCategoryName.value = it?.categoryName
            }
            if (productCategory != null) {
                //p_customername.value = ""
                //p_customer_id.value = beneficiaries.customerID
            }
        } catch (ex: Exception) {
        }
    }

    fun getInvProducts() {
        viewModelScope.launch {
            try {
                _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("Loading products...", 1))
                if (cus_ID.value!!.isNotEmpty()) {
                    val mresponse = mproxy.getInvProducts(cus_ID.value!!)
                    if (mresponse != null) {
                        _productsList.value = mresponse
                        _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                    }
                }
            } catch (e: NoConnectivityException) {
                e.let { //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!)
                    _viewModelEvent.postValue(VMEvent.TOASTDIALOG("Failed to load products: ${it.message}"))
                    _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                }
            } catch (e: Exception) {
                e.let { //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!)
                    _viewModelEvent.postValue(VMEvent.TOASTDIALOG("Failed to load products: ${e.message}"))
                    _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                }
            }
        }
    }

    fun addToCart(product: InventoryProducts, qty: Int, totalAmount: Double) {
        viewModelScope.launch {
            try {

                val newCartItem = CartItem(
                    id = mproxy.generateUniqueId().toString(),
                    customerID = cus_ID.value!!,
                    productID = product.productID.toString(),
                    productCategoryID = product.productCategoryID.toString(),
                    productName = product.productName,
                    productPrice = product.productSellingPrice,
                    quantity = qty,
                    productImage = product.productImage,
                    totalAmount = totalAmount
                )

                CartManager.addToCart(newCartItem)
                _viewModelEvent.value =
                    VMEvent.TOASTDIALOG("Added $qty ${product?.productName} to cart")

            } catch (e: NoConnectivityException) {
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            } catch (e: Exception) {
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            }
        }
    }

    fun InventoryProducts.validateProductFields(): Boolean {
        val validations = listOf(
            Pair(productID != 0L, "Product ID cannot be 0"),
            Pair(productRef.isNotBlank(), "Product reference is required"),
            Pair(productCategoryID != 0L, "Product category is required"),
            Pair(customerID.isNotBlank(), "Customer ID is required"),
            Pair(productName.isNotBlank(), "Product name is required"),
            Pair(productCostPrice != 0.0, "Cost price cannot be 0"),
            Pair(productSellingPrice != 0.0, "Selling price cannot be 0"),
            //Pair(productLowQuantity != 0, "Low quantity threshold is required")
        )

        for ((isValid, message) in validations) {
            if (!isValid) {
                _viewModelEvent.value = VMEvent.TOASTDIALOG(message)
                return false
            }
        }

        return true
    }


    fun imgProductSetAndconvertBase64(bm: String?) {
        if (!bm.isNullOrBlank()) {
            product?.value?.productImage = bm
        }
    }

    fun encodeImage(bm: Bitmap?): String? {
        var mresponse: String? = null
        var resizedBitmap: Bitmap? = null
        var baos: ByteArrayOutputStream? = null

        try {
            if (bm == null) {
                Log.e("encodeImage", "Bitmap is null")
                return null
            }

            // Check if the bitmap is too large and resize if necessary
            resizedBitmap = resizeBitmapIfNeeded(
                bm,
                800,
                800
            ) // Resize to 800x800 or any appropriate dimensions

            baos = ByteArrayOutputStream()
            var quality = 100
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            var b = baos.toByteArray()

            // Reduce the quality until the image size is less than 500 KB
            while (b.size > 500 * 1024) {
                baos.reset()
                quality -= 10 // Decrease the quality by 10 percent
                if (quality <= 0) {
                    Log.w(
                        "encodeImage",
                        "Image quality has been reduced to 0, cannot compress further."
                    )
                    break
                }
                resizedBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                b = baos.toByteArray()
            }

            // Log final dimensions and size
            val finalWidth = resizedBitmap.width
            val finalHeight = resizedBitmap.height
            val finalSizeKB = b.size / 1024
            Log.d(
                "encodeImage",
                "Final Dimensions: ${finalWidth}x${finalHeight}, Size: ${finalSizeKB}KB"
            )

            // Encode to Base64
            mresponse = Base64.encodeToString(b, Base64.DEFAULT)

        } catch (e: Exception) {
            Log.e("encodeImage", "Error encoding image: ${e.message}")
            e.printStackTrace()
        } finally {
            // Clean up and release resources
            try {
                baos?.close()
            } catch (ioe: IOException) {
                Log.e("encodeImage", "Error closing ByteArrayOutputStream: ${ioe.message}")
            }
            // Recycle bitmaps to free up memory
            resizedBitmap?.recycle()
        }

        return mresponse
    }

    fun resizeBitmapIfNeeded(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        // Calculate the scale factor
        val scaleFactor = minOf(maxWidth.toFloat() / width, maxHeight.toFloat() / height)

        return if (scaleFactor < 1) {
            // If scaling is needed, resize the bitmap
            Bitmap.createScaledBitmap(
                bitmap,
                (width * scaleFactor).toInt(),
                (height * scaleFactor).toInt(),
                true
            )
        } else {
            // If the bitmap is already small enough, return it as is
            bitmap
        }
    }

    private fun showerror(message: String?) {
        if (message!!.isNotEmpty()) {
            viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
            viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
        }

    }


}

// For Double values
@BindingAdapter("android:textDouble")
fun setDoubleText(view: EditText, value: Double?) {
    if (value != null) {
        val text = if (value % 1 == 0.0) value.toLong().toString() else value.toString()
        if (view.text.toString() != text) {
            view.setText(text)
        }
    }
}

@InverseBindingAdapter(attribute = "android:textDouble", event = "android:textDoubleAttrChanged")
fun getDoubleText(view: EditText): Double {
    return view.text.toString().toDoubleOrNull() ?: 0.0
}

// For Int values
@BindingAdapter("android:textInt")
fun setIntText(view: EditText, value: Int?) {
    if (value != null) {
        val text = value.toString()
        if (view.text.toString() != text) {
            view.setText(text)
        }
    }
}

@InverseBindingAdapter(attribute = "android:textInt", event = "android:textIntAttrChanged")
fun getIntText(view: EditText): Int {
    return view.text.toString().toIntOrNull() ?: 0
}

// Text change listeners for both types
@BindingAdapter("android:textDoubleAttrChanged")
fun setDoubleTextWatcher(view: EditText, listener: InverseBindingListener?) {
    view.addTextChangedListener(object : TextWatcher {
        override fun afterTextChanged(s: Editable?) = listener?.onChange() ?: Unit
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
    })
}

@BindingAdapter("android:textIntAttrChanged")
fun setIntTextWatcher(view: EditText, listener: InverseBindingListener?) {
    view.addTextChangedListener(object : TextWatcher {
        override fun afterTextChanged(s: Editable?) = listener?.onChange() ?: Unit
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
    })
}