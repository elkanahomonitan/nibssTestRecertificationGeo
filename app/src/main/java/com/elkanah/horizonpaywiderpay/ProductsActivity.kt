package com.elkanah.horizonpaywiderpay

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.elkanah.horizonpaywiderpay.adapters.ProductsAdapter
import com.elkanah.horizonpaywiderpay.databinding.ActivityAddProductBinding
import com.elkanah.horizonpaywiderpay.databinding.ActivityProductsBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.AddProductFactory
import com.elkanah.horizonpaywiderpay.modalsheet.AddProductCategoryDialog
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.InventoryProductCategory
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.AddProductViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.appbar.MaterialToolbar

class ProductsActivity : BaseActivity() {

    private lateinit var productsViewModel: AddProductViewModel
    private lateinit var binding: ActivityProductsBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var isDialogShowing: Boolean = false
    private var addProductCategoryDialog: AddProductCategoryDialog? = null
    private lateinit var repo: InventoryRepository

    private lateinit var productCategories: List<InventoryProductCategory>

    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var productsAdapter: ProductsAdapter
    private var isGridView = true
    private lateinit var toggleListButton: ImageView
    private lateinit var filterEditText: EditText
    private var fullProductList: List<InventoryProducts> = emptyList()
    private var filteredList: List<InventoryProducts> = emptyList()
    private var isLoading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProductsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repo = InventoryRepository(this)
        productsViewModel =
            ViewModelProvider(this, AddProductFactory(repo)).get(AddProductViewModel::class.java)
        binding.vmProducts = productsViewModel
        binding.lifecycleOwner = this

        recyclerView = findViewById(R.id.productsRecyclerView)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        toggleListButton = findViewById<ImageView>(R.id.toggle_list)
        filterEditText = findViewById(R.id.search_field)
        productsAdapter = ProductsAdapter(isGridView) { product ->
            addToCart(product)
        }

        // Optimize RecyclerView
        recyclerView.setHasFixedSize(true) // Improves performance if the size doesn't change
        recyclerView.setItemViewCacheSize(20) // Cache more views to reduce inflation
        recyclerView.adapter = productsAdapter
        updateLayoutManager()

        // Setup SwipeRefreshLayout
        swipeRefreshLayout.setOnRefreshListener {
            fetchProducts()
        }

        binding.toggleList.setOnClickListener {
            isGridView = !isGridView
            updateLayoutManager()
            productsAdapter.toggleViewType(isGridView)
            toggleListButton.setImageResource(
                if (isGridView) R.drawable.ic_grid else R.drawable.ic_list
            )
        }

        binding.searchField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                filterProducts(s.toString())
            }
        })

        initialisedActions()
        // Initial load with shimmer effect
        showShimmerEffect()
        fetchProducts()

    }

    private fun initialisedActions() {
        // Observe products list
        productsViewModel.productsList.observe(this) { products ->
            products?.let {
                fullProductList = it
                productsAdapter.updateProducts(it)
                swipeRefreshLayout.isRefreshing = false
                hideShimmerEffect()
            }
        }

        productsViewModel.viewModelEvent.observe(this) {
            when (it) {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                else -> {}
            }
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
            0 -> {
                if(fullProductList.isNotEmpty()){ filteredList = fullProductList}
                updateEmptyState()
                progressDialog.stop()
            }
            else -> {}
        }
    }

    private fun updateLayoutManager() {
        val spanCount = if (resources.configuration.screenWidthDp > 600) 4 else 3
        recyclerView.layoutManager = if (isGridView) {
            GridLayoutManager(this, spanCount).apply {
                // Enable prefetching to load items before they are visible
                isItemPrefetchEnabled = true
                initialPrefetchItemCount = spanCount
            }
        } else {
            LinearLayoutManager(this).apply {
                isItemPrefetchEnabled = true
                initialPrefetchItemCount = 3
            }
        }
    }

    private fun fetchProducts() {
        if (!isLoading) {
            isLoading = true
            productsViewModel.getInvProducts()
            swipeRefreshLayout.isRefreshing = true
        }
    }

    private fun addToCart(product: InventoryProducts) {
        Toast.makeText(this, "Added ${product.productName} to cart", Toast.LENGTH_SHORT).show()
    }

    private fun filterProducts(query: String) {
         filteredList = if (query.isEmpty()) {
            fullProductList
        } else {
            fullProductList.filter {
                it.productName.contains(query, ignoreCase = true)
            }
        }
        productsAdapter.updateProducts(filteredList)
        updateEmptyState()
    }

    private fun showShimmerEffect() {
        val shimmerItems = List(6) { InventoryProducts(0, "", 0, "") }
        productsAdapter.updateProducts(shimmerItems)
        recyclerView.isEnabled = false
    }

    private fun hideShimmerEffect() {
        recyclerView.isEnabled = true
        isLoading = false
    }

    private fun updateEmptyState() {
        if (fullProductList.isEmpty() || filteredList.isEmpty() ) {
            binding.emptyProductMessage.visibility = View.VISIBLE
            //recyclerView.visibility = View.GONE
        } else {
            binding.emptyProductMessage.visibility = View.GONE
            //recyclerView.visibility = View.VISIBLE
        }
    }
}