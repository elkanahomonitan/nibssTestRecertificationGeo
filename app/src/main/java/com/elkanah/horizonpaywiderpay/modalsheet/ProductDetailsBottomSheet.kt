package com.elkanah.horizonpaywiderpay.modalsheet

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.adapters.currencyFormatter
import com.elkanah.horizonpaywiderpay.callbackinterface.CartUpdateListener
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.factory.AddProductFactory
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.AddProductViewModel
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.util.Locale

class ProductDetailsBottomSheet : BottomSheetDialogFragment() {

    companion object {
        private const val ARG_PRODUCT_ID = "product_id"
        var totalPrice: Double = 0.0

        fun newInstance(productId: Long): ProductDetailsBottomSheet {
            val fragment = ProductDetailsBottomSheet()
            val args = Bundle()
            args.putLong(ARG_PRODUCT_ID, productId)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var viewModel: AddProductViewModel
    private var product: InventoryProducts? = null
    private var quantity: Int = 1


    private var cartUpdateListener: CartUpdateListener? = null
    fun setCartUpdateListener(listener: CartUpdateListener) {
        this.cartUpdateListener = listener
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize ViewModel
        val repository = InventoryRepository(requireActivity()) // Replace with your actual repository implementation
        viewModel = ViewModelProvider(requireActivity(), AddProductFactory(repository))
            .get(AddProductViewModel::class.java)

        // Get product ID from arguments
        val productId = arguments?.getLong(ARG_PRODUCT_ID) ?: throw IllegalArgumentException("Product ID must be provided")

        // Find the product from the ViewModel's productsList
        viewModel.productsList.value?.let { products ->
            product = products.find { it.productID == productId }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_product_details, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val productImage = view.findViewById<ImageView>(R.id.bottomSheetProductImage)
        val closeButton = view.findViewById<ImageButton>(R.id.closeButton)
        val productName = view.findViewById<TextView>(R.id.bottomSheetProductName)
        val productDescription = view.findViewById<TextView>(R.id.bottomSheetProductDescription)
        val productPrice = view.findViewById<TextView>(R.id.bottomSheetProductPrice)
        val decreaseButton = view.findViewById<ImageView>(R.id.decreaseQuantityButton)
        val increaseButton = view.findViewById<ImageView>(R.id.increaseQuantityButton)
        val quantityText = view.findViewById<TextView>(R.id.quantityText)
        val addToCartButton = view.findViewById<Button>(R.id.addToCartButton)

        // Check if product was found
        if (product == null) {
            Toast.makeText(context, "Product not found", Toast.LENGTH_SHORT).show()
            dismiss()
            return
        }

        // Set product details
        productName.text = product?.productName
        productDescription.text = product?.productName // Adjust if you have a description field
        productPrice.text = "₦${currencyFormatter(product?.productSellingPrice!!)}" //product?.productSellingPrice?.let { String.format("₦%,.0f", it) }

        if(product?.productQuantity!! <= 0){
            addToCartButton.isEnabled = false
            addToCartButton.alpha = 0.5f
        }

        // Load image
        product?.productImage?.let { base64String ->
            try {
                val decodedBytes = android.util.Base64.decode(base64String, android.util.Base64.DEFAULT)
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                Glide.with(this)
                    .load(bitmap)
                    .apply(RequestOptions()
                        .placeholder(R.drawable.placeholder_image)
                        .error(R.drawable.error_image)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                    )
                    .into(productImage)
            } catch (e: Exception) {
                Glide.with(this)
                    .load(R.drawable.error_image)
                    .into(productImage)
            }
        } ?: run {
            Glide.with(this)
                .load(R.drawable.placeholder_image)
                .into(productImage)
        }

        quantityText.text = quantity.toString()
        updateAddButtonText(addToCartButton)

        closeButton.setOnClickListener {
            dismiss()
        }

        decreaseButton.setOnClickListener {
            if (quantity > 1) {
                quantity--
                quantityText.text = quantity.toString()
                updateAddButtonText(addToCartButton)
            }
        }

        increaseButton.setOnClickListener {
            val context = requireContext()

            if (isStockAvailable(context, product, quantity + 1)) {
                quantity++
                quantityText.text = quantity.toString()
                updateAddButtonText(addToCartButton)
            } else {
                Toast.makeText(context, "Low item stock.", Toast.LENGTH_SHORT).show()
            }
        }



        addToCartButton.setOnClickListener {
            val context = requireContext()
            if (isStockAvailable(context, product, quantity)) {
                //Toast.makeText(context, "Added $quantity ${product?.productName} to cart", Toast.LENGTH_SHORT).show()
                viewModel.addToCart(product!!, quantity, totalPrice)
                cartUpdateListener?.onCartUpdated()
                dismiss()
            } else {
                Toast.makeText(context, "Low item stock.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateAddButtonText(button: Button) {
        totalPrice = (product?.productSellingPrice ?: 0.0) * quantity
        val formattedPrice = String.format("₦%,.0f", totalPrice)
        button.text = String.format(Locale.getDefault(), getString(R.string.add_to_cart_with_price), formattedPrice)
    }

    fun isStockAvailable(
        context: Context,
        product: InventoryProducts?,
        desiredQuantity: Int
    ): Boolean {
        val productID = product?.productID?.toString()
        val availableStock = product?.productQuantity ?: 0

        if (!productID.isNullOrEmpty() && availableStock > 0) {
            val qtyInCart = CartManager.getCart()
                .firstOrNull { it.productID == productID }?.quantity ?: 0

            //val qtyLeft = availableStock - qtyInCart

            return desiredQuantity + qtyInCart  <= availableStock
        } else {
            Toast.makeText(context, "Invalid or unavailable product data.", Toast.LENGTH_SHORT).show()
            return false
        }
    }

    override fun onDetach() {
        super.onDetach()
        cartUpdateListener = null
    }



}