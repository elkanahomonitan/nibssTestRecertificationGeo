package com.elkanah.horizonpaywiderpay.adapters

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.elkanah.horizonpaywiderpay.AddProductActivity
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.modalsheet.ProductDetailsBottomSheet
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductsAdapter(
    private var isGridView: Boolean = true,
    private val onAddToCartClick: (InventoryProducts) -> Unit
) : RecyclerView.Adapter<ProductsAdapter.ProductViewHolder>() {

    companion object {
        private const val VIEW_TYPE_GRID = 0
        private const val VIEW_TYPE_LIST = 1
    }

    private var products: List<InventoryProducts> = emptyList()
    // Cache for decoded bitmaps to avoid repeated decoding
    private val bitmapCache = mutableMapOf<String, Bitmap?>()

    init {
        // Enable stable IDs for better RecyclerView performance
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        return products[position].productID
    }

    override fun getItemViewType(position: Int): Int {
        return if (isGridView) VIEW_TYPE_GRID else VIEW_TYPE_LIST
    }


    private var isEditMode: Boolean = false  // 👈 define this at the top

    // 👇 THIS is where you add the method:
    fun setEditMode(enabled: Boolean) {
        isEditMode = enabled
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val layout = if (viewType == VIEW_TYPE_GRID) {
            R.layout.item_product_grid
        } else {
            R.layout.item_product_list
        }
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        holder.bind(product)
    }

    override fun getItemCount(): Int = products.size

    fun updateProducts(newProducts: List<InventoryProducts>) {
        val diffCallback = ProductDiffCallback(products, newProducts)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        products = newProducts
        // Pre-decode bitmaps for new products
        preDecodeBitmaps(newProducts)
        diffResult.dispatchUpdatesTo(this)
    }

    fun toggleViewType(isGrid: Boolean) {
        if (isGridView != isGrid) {
            isGridView = isGrid
            notifyItemRangeChanged(0, itemCount)
        }
    }

    // Pre-decode bitmaps in a background thread
    private fun preDecodeBitmaps(products: List<InventoryProducts>) {
        CoroutineScope(Dispatchers.IO).launch {
            products.forEach { product ->
                product.productImage?.let { base64String ->
                    if (!bitmapCache.containsKey(base64String)) {
                        try {
                            val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
                            val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                            //val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 120, 90, true)
                            bitmapCache[base64String] = bitmap
                            //bitmap.recycle()
                        } catch (e: Exception) {
                            bitmapCache[base64String] = null
                        }
                    }
                }
            }
        }
    }

    inner class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val productImage: ImageView = itemView.findViewById(R.id.productImage)
        private val productName: TextView = itemView.findViewById(R.id.productName)
        private val productPrice: TextView = itemView.findViewById(R.id.productPrice)
        private val addToCartButton: Button = itemView.findViewById(R.id.addToCartButton)
        private val editIcon: ImageView = itemView.findViewById(R.id.editItem)

        fun bind(product: InventoryProducts) {


            if(product.productQuantity <= 0){
                addToCartButton.apply {
                    text = "0 Qty"
                    isEnabled = false
                    alpha = 0.5f
                }

                productImage.apply {
                    isClickable = false
                    isFocusable = false
                    alpha = 0.5f
                }
            }else{
                addToCartButton.apply {
                    text = "ADD +" //"Add to Cart"
                    isEnabled = true
                    alpha = 1.0f
                }

                productImage.apply {
                    isClickable = true
                    isFocusable = true
                    alpha = 1.0f
                }
            }



            productName.text = if (product.productName.length > 17) {
                product.productName.take(17) + "..."
            } else {
                product.productName
            }
            productPrice.text = "₦${currencyFormatter(product.productSellingPrice)}"

            // Load image from cache or placeholder
            product.productImage?.let { base64String ->
                val cachedBitmap = bitmapCache[base64String]
                if (cachedBitmap != null) {
                    Glide.with(itemView.context)
                        .load(cachedBitmap)
                        .thumbnail(0.25f)
                        .apply(
                            RequestOptions()
                                .placeholder(R.drawable.placeholder_image)
                                .error(R.drawable.error_image)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .centerCrop()
                        )
                        .into(productImage)
                } else {
                    // If bitmap is not yet decoded, show placeholder and load asynchronously
                    Glide.with(itemView.context)
                        .load(R.drawable.placeholder_image)
                        .thumbnail(0.25f)
                        .apply(
                            RequestOptions()
                                .placeholder(R.drawable.placeholder_image)
                                .error(R.drawable.error_image)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .centerCrop()
                        )
                        .into(productImage)

                    // Load the bitmap asynchronously if not in cache
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
                            val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                            bitmapCache[base64String] = bitmap
                            // Update the image on the main thread
                            withContext(Dispatchers.Main) {
                                Glide.with(itemView.context)
                                    .load(bitmap)
                                    .thumbnail(0.25f)
                                    .apply(
                                        RequestOptions()
                                            .placeholder(R.drawable.placeholder_image)
                                            .error(R.drawable.error_image)
                                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                                            .centerCrop()
                                    )
                                    .into(productImage)
                            }
                        } catch (e: Exception) {
                            bitmapCache[base64String] = null
                            withContext(Dispatchers.Main) {
                                Glide.with(itemView.context)
                                    .load(R.drawable.error_image)
                                    .into(productImage)
                            }
                        }
                    }
                }
            } ?: run {
                Glide.with(itemView.context)
                    .load(R.drawable.placeholder_image)
                    .into(productImage)
            }

            // Show BottomSheet with productID
            addToCartButton.setOnClickListener {
                showProductDetails(product)
            }

            productImage.setOnClickListener {
                if (isEditMode) goEditProduct(product) else showProductDetails(product)
            }

            editIcon.visibility = if (isEditMode) View.VISIBLE else View.GONE
            editIcon.setOnClickListener {
                goEditProduct(product)
            }



        }

        private fun showProductDetails(product: InventoryProducts) {
            val activity = itemView.context as? FragmentActivity
            activity?.let {
                val bottomSheet = ProductDetailsBottomSheet.newInstance(product.productID)
                bottomSheet.show(
                    it.supportFragmentManager,
                    ProductDetailsBottomSheet::class.java.simpleName
                )
            } ?: run {
                onAddToCartClick(product)
            }
        }

        private fun goEditProduct(product: InventoryProducts){
            val activity = itemView.context as? FragmentActivity
            //Toast.makeText(activity, "Edit ${product.productName}", Toast.LENGTH_SHORT).show()
            val context = itemView.context
            val intent = Intent(context, AddProductActivity::class.java).apply {
                putExtra("productID", product.productID)
                // These flags prevent stacking
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            if (context is Activity) {
                context.startActivityForResult(intent, 1001)
                //context.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                context.finish()
            }
        }
    }
}

class ProductDiffCallback(
    private val oldList: List<InventoryProducts>,
    private val newList: List<InventoryProducts>
) : DiffUtil.Callback() {

    override fun getOldListSize(): Int = oldList.size

    override fun getNewListSize(): Int = newList.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition].productID == newList[newItemPosition].productID
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition] == newList[newItemPosition]
    }

}
