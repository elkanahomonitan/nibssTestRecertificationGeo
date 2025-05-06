package com.elkanah.horizonpaywiderpay.viewmodels

import android.util.Log
import androidx.annotation.NonNull
import androidx.lifecycle.LiveData
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.PrimaryKey
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.etlutil.NoConnectivityException
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.CategoryResult
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.Sales
import com.elkanah.horizonpaywiderpay.models.SalesItem
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.SingleLiveEvent
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class SalesReceiptViewModel(private val mproxy: InventoryRepository): ViewModel() {
    private val _viewModelEvent = SingleLiveEvent<VMEvent>()
    val viewModelEvent: SingleLiveEvent<VMEvent>
        get() = _viewModelEvent
    private var job: Job? = null
    val cartItem: MutableLiveData<List<CartItem>> = MutableLiveData()
    var salesData = MutableLiveData<Sales?>()
    var salesItem = MutableLiveData<List<SalesItem>?>()
    val payment_method = MutableLiveData<String?>()
    val payment_status = MutableLiveData<String?>()
    val payment_response = MutableLiveData<String?>()
    val _storeID = MutableLiveData<String>()
    val _storeName = MutableLiveData<String>()
    val _storeLocation = MutableLiveData<String>()
    val cus_ID = MutableLiveData<String>()
    private val _salesItemList = MutableLiveData<List<CartItem>?>()
    val salesItemList: LiveData<List<CartItem>?>
        get() = _salesItemList



    init {
        salesData.value = Sales(""); salesItem.value = listOf()
        val (defaultStoreID,defaultStoreName, defaultStoreLocation, defaultStoreOwner) = mproxy.getStoredStoreInfo()
        _storeID.value = defaultStoreID; _storeName.value = defaultStoreName; _storeLocation.value = defaultStoreLocation

        val jsonString = FlatFile.prefs.pull<String>(WPConvars.widerpay_user_profile, "").orEmpty()
        val vreg: Registration? = Gson().fromJson(jsonString, Registration::class.java)
        cus_ID.value = vreg?.cus_ID?.takeIf { it.isNotEmpty() } ?: ""
    }

    fun addNewSales() {
        val currentProduct = cartItem.value ?: run {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Cart is empty")
            return
        }

        try {
            // Set saleData fields
            salesData.value?.apply {
                saleID = mproxy.generateUniqueId().toString()
                storeID = _storeID.value!!
                customerID = cartItem.value?.firstOrNull()?.customerID.orEmpty()
                totalAmount = cartItem.value?.sumOf { it.totalAmount } ?: 0.0
                vat = 0.0
                changeGiven = 0.0
                saleNote = ""
            }

            // Prepare SalesItem List
            val cartList = cartItem.value ?: emptyList()
            val items = cartList.map { item ->
                SalesItem(
                    id = System.nanoTime() + Random.nextInt(1, 100), //System.currentTimeMillis(),
                    saleID = salesData.value?.saleID ?: "",
                    productID = item.productID,
                    productName = item.productName,
                    productPrice = item.productPrice,
                    quantity = item.quantity,
                    totalAmount = item.totalAmount,
                    productImage = item.productImage
                )
            }

            // Update LiveData for sales items
            salesItem.value = items

            // Show progress dialog
            _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)

            // Launch ViewModel coroutine
            job = viewModelScope.launch {
                try {
                    // Check if salesData and salesItem are not null
                    if (salesData.value != null && salesItem.value != null) {

                        // Add sales data and items to DAO
                        val result = mproxy.addInvSalesToDAOR(salesData.value, items)
                        if (result > 0) {
                            Log.e("SalesRepo", "Sales saved__$result")
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("Sales saved successfully!")
                            //salesData.value = Sales("") // Reset salesData
                            //salesItem.value = emptyList() // Clear sales items
                            //CartManager.clearCart()

                        } else {
                            _viewModelEvent.value = VMEvent.TOASTDIALOG("Sale not saved. Please try again.")
                        }

                    } else {
                        _viewModelEvent.value = VMEvent.TOASTDIALOG("Failed to add sales. No ID Found.")
                    }
                } catch (e: Exception) {
                    _viewModelEvent.value = VMEvent.TOASTDIALOG("Error: ${e.message}")
                } finally {
                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)
                }
            }

        } catch (ex: Exception) {
            _viewModelEvent.value = VMEvent.TOASTDIALOG("Validation error: ${ex.message}")
        }
    }

    fun getSalesItem(saleID:String) {
        viewModelScope.launch {
            try {
                _viewModelEvent.value = VMEvent.PROGRESSDIALOG("Please wait...", 1)
                if (cus_ID.value!!.isNotEmpty()) {
                    val mresponse = mproxy.getInvSalesItem(saleID)
                    if (mresponse != null) {

                        val cartItems = mresponse.map { salesItem ->
                            CartItem(
                                id = salesItem.saleID,
                                storeID = "",
                                customerID = cus_ID.value!!,
                                productID = salesItem.productID,
                                productCategoryID = "",
                                productName = salesItem.productName,
                                productPrice = salesItem.productPrice,
                                quantity = salesItem.quantity,
                                stockQuantity = 0,
                                productImage = salesItem.productImage,
                                totalAmount = salesItem.totalAmount
                            )
                        }
                        _salesItemList.value = cartItems

                    }
                    _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0)
                }
            } catch (e: NoConnectivityException) {
                e.let {  _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0) }
            } catch (e: Exception) {
                e.let { _viewModelEvent.value = VMEvent.PROGRESSDIALOG("", 0) }
            }
        }
    }



    private fun showerror(message: String?) {
        if(!message.isNullOrBlank()){
            viewModelEvent.value = VMEvent.TOASTDIALOG(message!!)
        }
        viewModelEvent.value = VMEvent.PROGRESSDIALOG("disabled", 0)
    }


}