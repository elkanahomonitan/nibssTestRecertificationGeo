package com.elkanah.horizonpaywiderpay.viewmodels

import android.content.Context
import android.graphics.Bitmap
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.Base64
import android.util.Log
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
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
import com.elkanah.horizonpaywiderpay.models.JsonResponse
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.Sales
import com.elkanah.horizonpaywiderpay.models.StoreEntity
import com.elkanah.horizonpaywiderpay.models.Stores
import com.elkanah.horizonpaywiderpay.models.VasCustomerBase
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject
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

    var prodCategorySelected = MutableLiveData<InventoryProductCategory?>()
    val prodCategoryName = MutableLiveData<String?>()
    private val _prodCategoryList = MutableLiveData<List<InventoryProductCategory>?>()
    val prodCategoryList: LiveData<List<InventoryProductCategory>?>
        get() = _prodCategoryList
    private val _productsList = MutableLiveData<List<InventoryProducts>?>()
    val productsList: LiveData<List<InventoryProducts>?>
        get() = _productsList
    private val _salesList = MutableLiveData<List<Sales>?>()
    val salesList: LiveData<List<Sales>?>
        get() = _salesList
    val catNameShort = MutableLiveData<String?>()
    var product = MutableLiveData<InventoryProducts?>()

    val productCostPrice = MutableLiveData<String>()
    val productSellingPrice = MutableLiveData<String>()
    var productImage = MutableLiveData<Bitmap?>()
    val stockQuantity = MutableLiveData<Int>()
    val stockNotes = MutableLiveData<String>()
    val showStockDialog = MutableLiveData<Boolean>().apply { value = false }
    val showStockDialogType = MutableLiveData<Boolean>().apply { value = false }
    val productQty = MutableLiveData<Int>()
    var showCartBadge = MutableLiveData<Boolean>()
    val cartItemCount = MutableLiveData<Int>()
    private val _cartUpdated = MutableLiveData<Boolean>()
    val cartUpdated: LiveData<Boolean> get() = _cartUpdated
    private val _showDeleteConfirmation = MutableLiveData<Unit>()
    val showDeleteConfirmation: LiveData<Unit> = _showDeleteConfirmation
    private val _storeList = MutableLiveData<List<Stores>?>()
    val storeList: LiveData<List<Stores>?>
        get() = _storeList
    val showStoreDialog = MutableLiveData<Boolean>().apply { value = false }
    val storeID = MutableLiveData<String>()
    val storeName = MutableLiveData<String>()
    val storeLocation = MutableLiveData<String>()
    private val _salesItemList = MutableLiveData<List<CartItem>?>()
    val salesItemList: LiveData<List<CartItem>?>
        get() = _salesItemList
    val totItemSold = MutableLiveData<Int>()
    var isEditMode = MutableLiveData<Boolean>()


    init {

        val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "").orEmpty()
        val vreg: Registration? = Gson().fromJson(jsonString, Registration::class.java)
        cus_ID.value = vreg?.cus_ID?.takeIf { it.isNotEmpty() } ?: ""
        product.value = InventoryProducts(0)
        getInvStores(); getInvProdCategories(); getSales();
        showCartBadge.value = false
        //stockQuantity.value = 0; stockNotes.value = ""

        val (defaultStoreID,defaultStoreName, defaultStoreLocation, defaultStoreOwner) = mproxy.getStoredStoreInfo()
        storeID.value = defaultStoreID; storeName.value = defaultStoreName; storeLocation.value = defaultStoreLocation
        //showCreateStoreDialog(true)

        //stockUp()
        //stockOut()

    }


    fun stockUp(productID: String, productQty: Int) {
        job = viewModelScope.launch {
            try {
                var goGo = mproxy.stockInvProduct(cus_ID?.value!!, productID, productQty, true)
            } catch (ex: Exception) {
            }
        }
    }

    fun stockOut(productID: String, productQty: Int) {
        job = viewModelScope.launch {
            try {
                var goGo = mproxy.stockInvProduct(cus_ID?.value!!, productID, productQty, false)
            } catch (ex: Exception) {
            }
        }
    }

    fun addNewProduct() {
        product.value?.storeID = storeID.value!!
        var flag = false
        val currentProduct = product.value ?: run {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Product not initialized")
            return
        }
        try {

            if(product.value?.productID.toString().isNotEmpty() && !product.value?.productID.toString().equals("0")){
                flag = true
            }

            currentProduct.apply {
                productID = product.value?.productID?.takeIf { it != 0L } ?: mproxy.generateUniqueId()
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


                            val result = mproxy.addInvProductToDAOR(currentProduct, flag)
                            _viewModelEvent.value = when (result) {
                                CategoryResult.Added -> VMEvent.PROCESSDONEDIALOG("Product added successfully!", "",0)
//VMEvent.TOASTDIALOG("Product added successfully!")
                                CategoryResult.Updated -> VMEvent.PROCESSDONEDIALOG("Product updated successfully!", "",0)
                                CategoryResult.AlreadyExists -> VMEvent.PROCESSDONEDIALOG("Product already exists.!", "",0)
                                CategoryResult.Failed -> VMEvent.PROCESSDONEDIALOG("Failed to add product.", "",0)
                            }

                            //store in firestore
                            val gson = Gson()
                            val products = currentProduct

                            val data: MutableMap<String, Any> = gson.fromJson(
                                gson.toJson(products),
                                object : TypeToken<MutableMap<String, Any>>() {}.type
                            )
                            data["productID"] = products.productID.toString()
                            data["productCategoryID"] = products.productCategoryID.toString()
                            data["productCostPrice"] = products.productCostPrice.toString()
                            data["productSellingPrice"] = products.productSellingPrice.toString()
                            data["productQuantity"] = products.productQuantity.toString()
                            data["productLowQuantity"] = products.productLowQuantity.toString()
                            data["productDateAdded"] = products.productDateAdded.toString()
                            data["productDateModified"] = products.productDateModified.toString()
                            data["productStatus"] = products.productStatus.toString()
                            data["productImage"] = ""

                            val rst = mproxy.pushToFirestore("products",cus_ID.value!!, currentProduct?.productID.toString(), data)

                            product.value = InventoryProducts(0)
                            CartManager.clearCart()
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

    fun salesReport() {
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("salesReport", 7)
    }


    fun onDeleteClicked() {
        _showDeleteConfirmation.value = Unit
    }

    fun showCreateStoreDialog(flag: Boolean) {
        showStoreDialog.value = true
    }

    fun showStockInDialog(flag: Boolean) {
        showStockDialogType.value = flag
        showStockDialog.value = true
    }

    fun onStockDialogCancel() {
        showStockDialog.value = false
    }

    fun onStockDialogSubmit() {
        val quantity = stockQuantity.value ?: 0
        val notes = stockNotes.value ?: ""

        if (quantity <= 0) {
            viewModelEvent.value = VMEvent.TOASTDIALOG("Enter a valid stock quantity greater than 0")
            return
        }

        val currentProduct = product.value
        if (currentProduct == null || currentProduct.productID.toString().isNullOrEmpty()) {
            viewModelEvent.value = VMEvent.TOASTDIALOG("Product information is missing")
            return
        }

        if (showStockDialogType?.value == true) {
            // Stock In
            stockUp(currentProduct.productID.toString(), quantity)
            viewModelEvent.value = VMEvent.TOASTDIALOG("Stock added successfully")
        } else {
            // Stock Out
            val availableQty = currentProduct.productQuantity ?: 0
            if (quantity > availableQty) {
                viewModelEvent.value = VMEvent.TOASTDIALOG("Cannot remove more than available stock ($availableQty)")
                return
            }
            stockOut(currentProduct.productID.toString(), quantity)
            viewModelEvent.value = VMEvent.TOASTDIALOG("Stock reduced successfully")
        }

        CartManager.clearCart()
        showStockDialog.value = false
    }

    fun onStoreDialogSubmit() {

        if (storeName.value.isNullOrEmpty() && storeName.value?.length!! <= 2) {
            viewModelEvent.value = VMEvent.TOASTDIALOG("Enter a valid store name.")
            return
        }
        //addStore()
        addNewStore()
        showStoreDialog.value = false
    }

    fun onStoreDialogCancel() {
        //showStoreDialog.value = false
        _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("closeStoreDialog", 6)
    }

    private fun addNewStore() {

        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
        viewModelScope.launch {
            try {

                val regP = mproxy.getRegistrationOnly()
                if (regP != null && !storeName.value.isNullOrEmpty()) {
                    //storeName?.value?.trim()!!
                    val payload = StoreEntity(0, storeName?.value?.trim()!!, regP.username!!)
                    val mresponse: JsonResponse? =
                        mproxy.createStoreOnline(payload, regP.username!!)
                    if (mresponse != null && mresponse.code?.contains("00") == true) {
                        val responseString = mresponse.msg
                        if (!responseString.toString().isNullOrBlank()) {
                            _viewModelEvent.value =  VMEvent.TOASTDIALOG(responseString.toString())
                            var resP =
                                "OK"//Gson().fromJson(responseString, virtual_account::class.java)
                            if (resP != null) {
                                /*
                                resP.mphone = reg.cus_ID!!
                                virtualAccountData.value = virtualAcct
                                FlatFile.prefs.push(
                                    WPConvars.virtual_account_responseJsonData,
                                    Gson().toJson(virtualAcct)
                                )

                                 */


                            }
                        }
                        //
                    }else {
                        _viewModelEvent.value =  VMEvent.TOASTDIALOG("Failed to add store." + mresponse?.code)
                    }
                }else {
                    _viewModelEvent.value =  VMEvent.TOASTDIALOG("Failed to add store. No ID Found.")
                }
            } catch (e: Exception) {
                e.message
            }
            finally {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 0)
            }
        }
    }
    fun addStore() {
        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)

        job = viewModelScope.launch {
            try {
                if (cus_ID.value!!.isNotEmpty()) {
                    val store = Stores(
                        storeID = mproxy.generateUniqueId().toString(),
                        storeName = storeName?.value?.trim()!!,
                        storeLocation = storeLocation?.value?.trim()!!,
                        ownerID = cus_ID.value!!
                    )

                    val result = mproxy.addInvStoreToDAOR(store)

                    _viewModelEvent.value = when (result) {
                        CategoryResult.Added -> VMEvent.TOASTDIALOG("Store added successfully!")
                        CategoryResult.Updated -> VMEvent.TOASTDIALOG("Store updated successfully!")
                        CategoryResult.AlreadyExists -> VMEvent.TOASTDIALOG("Store already exists!")
                        CategoryResult.Failed -> VMEvent.TOASTDIALOG("Failed to add store.")
                    }
                    _viewModelEvent.value = VMEvent.NAVIGATETOACTIVITY("closeStoreDialog", 6)
                    getInvStores()
                } else {
                    VMEvent.TOASTDIALOG("Failed to add store. No ID Found.")
                }
            } catch (e: Exception) {
                showerror("Error: ${e.message}")
            } finally {
                showerror("Done")
            }
        }
    }
    fun addProductCategory(enteredCategory: String) {
        if (enteredCategory.isBlank()) return // Avoid unnecessary execution

        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)

        job = viewModelScope.launch {
            try {
                if (cus_ID.value!!.isNotEmpty() && storeID.value!!.isNotEmpty()) {
                    val productCategory = InventoryProductCategory(
                        storeID = storeID.value!!,
                        productCategoryID = mproxy.generateUniqueId(),
                        customerId = cus_ID.value!!, // Replace with actual customer ID
                        categoryName = enteredCategory.trim()
                    )

                    val result = mproxy.addInvProductCategoryToDAOR(productCategory)

                    _viewModelEvent.value = when (result) {
                        CategoryResult.Added -> VMEvent.TOASTDIALOG("Category added successfully!")
                        CategoryResult.Updated -> VMEvent.TOASTDIALOG("Category updated successfully!")
                        CategoryResult.AlreadyExists -> VMEvent.TOASTDIALOG("Category already exists!")
                        CategoryResult.Failed -> VMEvent.TOASTDIALOG("Failed to add category.")
                    }

                    //store in firestore
                    val gson = Gson()
                    val productCategories = productCategory

                    val data: MutableMap<String, Any> = gson.fromJson(
                        gson.toJson(productCategories),
                        object : TypeToken<MutableMap<String, Any>>() {}.type
                    )
                    data["productCategoryID"] = productCategories.productCategoryID.toString()

                    val rst = mproxy.pushToFirestore("productCategory",cus_ID.value!!, productCategory?.productCategoryID.toString(), data)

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

    private fun getInvStores() {
        viewModelScope.launch {
            try {

                if (cus_ID.value!!.isNotEmpty()) {
                    val mresponse = mproxy.getInvStore(cus_ID.value!!)
                    if (mresponse != null && mresponse.isNotEmpty()) {
                        _storeList.value = mresponse
                        val firstStore = mresponse.first()
                        val storeJson = JSONObject().apply {
                            put("storeID", firstStore.storeID)
                            put("storeName", firstStore.storeName)
                            put("storeLocation", firstStore.storeLocation)
                            put("ownerID", firstStore.ownerID)
                        }
                        FlatFile.prefs.push(WPConvars.defaultStoreData, storeJson)
                    }else{
                        showCreateStoreDialog(true)
                    }
                }
            } catch (e: NoConnectivityException) {
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
            } catch (e: Exception) {
                e.let { _viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!) }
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

    fun deleteInvProductByID() {
        viewModelScope.launch {
            try {
                _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("Processing...", 1))
                if (cus_ID.value!!.isNotEmpty() && product.value?.productID.toString().isNotEmpty()) {
                    val mresponse = mproxy.deleteInvProductByID(cus_ID.value!!, product.value?.productID.toString())
                    if (mresponse != null) {
                        //_viewModelEvent.postValue(VMEvent.TOASTDIALOG("Product Deleted Successfully."))
                        _viewModelEvent.postValue(VMEvent.PROCESSDONEDIALOG("Product Deleted Successfully.", "",0))
                    }
                }
            } catch (e: NoConnectivityException) {
                e.let { //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!)
                    _viewModelEvent.postValue(VMEvent.TOASTDIALOG("Failed to delete product: ${it.message}"))
                    _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                }
            } catch (e: Exception) {
                e.let { //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!)
                    _viewModelEvent.postValue(VMEvent.TOASTDIALOG("Failed to load product: ${e.message}"))
                    _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                }
            }
        }
    }

    fun getInvProductByID(productID: String) {
        viewModelScope.launch {
            try {
                _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("Loading product details...", 1))
                if (cus_ID.value!!.isNotEmpty()) {
                    val mresponse = mproxy.getInvProductByID(cus_ID.value!!, productID)
                    if (mresponse != null) {
                        product.value = mresponse
                        val productCategory = _prodCategoryList.value?.find { it.productCategoryID == mresponse.productCategoryID }
                        prodCategoryName.value = productCategory?.categoryName
                        prodCategorySelected.value = productCategory
                        mresponse.productImage?.let {
                            val decodedBitmap = mproxy.decodeBase64ToBitmap(it)
                            productImage.value = decodedBitmap
                        }
                        productQty.value = mresponse.productQuantity

                        _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                    }
                }
            } catch (e: NoConnectivityException) {
                e.let { //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!)
                    _viewModelEvent.postValue(VMEvent.TOASTDIALOG("Failed to load product: ${it.message}"))
                    _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                }
            } catch (e: Exception) {
                e.let { //_viewModelEvent.value = VMEvent.TOASTDIALOG(it.message!!)
                    _viewModelEvent.postValue(VMEvent.TOASTDIALOG("Failed to load product: ${e.message}"))
                    _viewModelEvent.postValue(VMEvent.PROGRESSDIALOG("", 0))
                }
            }
        }
    }

    fun getSales() {
        viewModelScope.launch {
            try {
                if (cus_ID.value!!.isNotEmpty()) {
                    val mresponse = mproxy.getInvSales(cus_ID.value!!)
                    val mresponseTot = mproxy.getTotalSalesItemQuantity(cus_ID.value!!)

                    if (mresponse != null) {
                        _salesList.value = mresponse
                    }
                    if(mresponseTot != null){
                        totItemSold.value = mresponseTot!!
                    }
                }
            } catch (e: NoConnectivityException) {
                e.let { }
            } catch (e: Exception) {
                e.let {}
            }
        }
    }

    fun getSalesItem(saleID: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)

                if (cus_ID.value?.isNotEmpty() == true) {
                    val mresponse = mproxy.getInvSalesItem(saleID)

                    if (mresponse != null) {
                        val cartItems = mresponse.map { salesItem ->
                            CartItem(
                                id = salesItem.saleID,
                                storeID = "", // You should provide actual store ID
                                customerID = cus_ID.value!!,
                                productID = salesItem.productID,
                                productCategoryID = "", // You should provide actual category
                                productName = salesItem.productName,
                                productPrice = salesItem.productPrice,
                                quantity = salesItem.quantity,
                                stockQuantity = 0, // Consider getting actual stock quantity
                                productImage = salesItem.productImage,
                                totalAmount = salesItem.totalAmount
                            )
                        }
                        _salesItemList.value = cartItems
                        _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)
                        onComplete(true)
                    } else {
                        onComplete(false)
                    }
                } else {
                    onComplete(false)
                }
            } catch (e: NoConnectivityException) {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)
                _viewModelEvent.value = VMEvent.TOASTDIALOG("No internet connection")
                onComplete(false)
            } catch (e: Exception) {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)
                _viewModelEvent.value = VMEvent.TOASTDIALOG("Failed to load items: ${e.message}")
                onComplete(false)
            } finally {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)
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
                    stockQuantity = product.productQuantity,
                    productImage = product.productImage,
                    totalAmount = totalAmount
                )

                CartManager.addToCart(newCartItem)
                _cartUpdated.value = true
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
            Pair(storeID.isNotBlank(), "Store ID is required"),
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

@BindingAdapter("android:textInt")
fun setIntText(view: TextView, value: Int?) {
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

@BindingAdapter("app:srcCompat")
fun setImage(imageView: ImageView, image: Bitmap?) {
    if (image != null) {
        imageView.setImageBitmap(image)
    } else {
        // Set a default image if the Bitmap is null
        imageView.setImageResource(android.R.drawable.ic_menu_camera)
    }
}
