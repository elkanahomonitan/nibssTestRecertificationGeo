package com.elkanah.horizonpaywiderpay

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.elkanah.horizonpaywiderpay.adapters.ProductsAdapter
import com.elkanah.horizonpaywiderpay.adapters.SalesAdapter
import com.elkanah.horizonpaywiderpay.databinding.ActivityProductsBinding
import com.elkanah.horizonpaywiderpay.databinding.ActivitySalesBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.AddProductFactory
import com.elkanah.horizonpaywiderpay.modalsheet.AddProductCategoryDialog
import com.elkanah.horizonpaywiderpay.models.InventoryProductCategory
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.models.Sales
import com.elkanah.horizonpaywiderpay.models.TransactionType
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.AddProductViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import java.text.NumberFormat
import java.util.Currency

class SalesActivity : AppCompatActivity() {
    private lateinit var salesViewModel: AddProductViewModel
    private lateinit var binding: ActivitySalesBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var isDialogShowing: Boolean = false
    private var addProductCategoryDialog: AddProductCategoryDialog? = null
    private lateinit var repo: InventoryRepository

    private lateinit var productCategories: List<InventoryProductCategory>

    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var salesAdapter: SalesAdapter
    private var isGridView = true
    private lateinit var toggleListButton: ImageView
    private lateinit var filterEditText: EditText
    private var fullProductList: List<Sales> = emptyList()
    private var filteredList: List<Sales> = emptyList()
    private var isLoading = false


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySalesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repo = InventoryRepository(this)
        salesViewModel =
            ViewModelProvider(this, AddProductFactory(repo)).get(AddProductViewModel::class.java)
        binding.vmSales = salesViewModel
        binding.lifecycleOwner = this



        recyclerView = findViewById(R.id.rv_sales_items)


        salesAdapter = SalesAdapter()

        // Optimize RecyclerView
        recyclerView.setHasFixedSize(true) // Improves performance if the size doesn't change
        recyclerView.setItemViewCacheSize(20) // Cache more views to reduce inflation
        recyclerView.adapter = salesAdapter

        initialisedActions()
        // Initial load with shimmer effect
        fetchSales()
        setupRecyclerView()
    }

    private fun initialisedActions() {
        // Observe products list
        salesViewModel.salesList.observe(this) { sales ->
            sales?.let {
                fullProductList = it
                salesAdapter.updateSales(it)
                updateTotalSales(salesAdapter.getTotalSalesAmount())

            }
        }

        salesViewModel.viewModelEvent.observe(this) {
            when (it) {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                else -> {}
            }
        }

        salesViewModel.cartUpdated.observe(this) { updated ->
            if (updated) {

                //productsViewModel.cartUpdated.value = false // Reset
            }
        }


    }

    private fun setupRecyclerView() {
        salesAdapter = SalesAdapter().apply {
            onItemClick = { sale ->
                //showSaleDetails(sale)
                //toastMessage(sale.amountPaid.toString())

                salesViewModel.getSalesItem(sale.saleID) { success ->
                    if (success) {
                        salesViewModel.salesItemList.observeOnce(this@SalesActivity) { items ->
                            items?.let { cartItems ->
                                progressDialog.stop()
                                val intent = Intent(this@SalesActivity, OrderReceiptActivity::class.java).apply {
                                    putExtra("data_from", true)
                                    putExtra("cartItems", Gson().toJson(cartItems))
                                    putExtra("saleData", Gson().toJson(sale))
                                    putExtra("saleID", sale.saleID)
                                    putExtra("amount", sale.amountPaid)
                                    putExtra("saleDate", sale.saleDate)
                                    putExtra(WPConvars.transactionData, sale.paymentResponse)
                                    putExtra(WPConvars.transactionDiscount, sale.discount)
                                    putExtra(WPConvars.transactionType, TransactionType.POS.name)
                                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                }
                                startActivity(intent)
                            }
                        }
                    } else {
                        toastMessage("Something went wrong, please retry.")
                    }
                }

            }
        }

        binding.rvSalesItems.apply {
            adapter = salesAdapter
            layoutManager = LinearLayoutManager(this@SalesActivity)
            addItemDecoration(DividerItemDecoration(this@SalesActivity, DividerItemDecoration.VERTICAL))

            // Optional: Add animation
            itemAnimator = DefaultItemAnimator()
        }
    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when (flag) {
            5 -> {
                val intent = Intent(this, AddProductActivity::class.java)
                startActivity(intent)
            }
            6 -> {
                val intent = Intent(this, ViewCartActivity::class.java)
                startActivity(intent)
            }
            else -> {}
        }
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when (flag) {
            1 -> {
                progressDialog.start(message)
            }
            else -> {}
        }
    }

    fun <T> LiveData<T>.observeOnce(lifecycleOwner: LifecycleOwner, observer: Observer<T>) {
        observe(lifecycleOwner, object : Observer<T> {
            override fun onChanged(t: T) {
                observer.onChanged(t)
                removeObserver(this)
            }
        })
    }

    private fun fetchSales() {
        if (!isLoading) {
            isLoading = true
            salesViewModel.getSales()
        }
    }

    private fun updateTotalSales(totalAmount: Double) {
        binding.tvTotalSales.text = salesAdapter.formatCurrency(totalAmount)
        binding.tvItemsSold.text = salesViewModel.totItemSold.value?.toString() ?: "0"
    }
}