package com.elkanah.horizonpaywiderpay.adapters

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.InventoryProducts

class CartAdapter(
    private val cartItems: MutableList<CartItem>,
    private val onQuantityChanged: (CartItem, Int) -> Unit,
    private val onRemoveItem: (CartItem, Int) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val cartItem = cartItems[position]
        holder.bind(cartItem, position)
    }

    override fun getItemCount(): Int = cartItems.size

    fun updateItems(newItems: List<CartItem>) {
        cartItems.clear()
        cartItems.addAll(newItems)
        notifyDataSetChanged()
        Log.d("CartAdapter", "Updated items, new size: ${cartItems.size}")
    }

    inner class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val productImage: ImageView = itemView.findViewById(R.id.cartProductImage)
        private val productName: TextView = itemView.findViewById(R.id.cartProductName)
        private val productPrice: TextView = itemView.findViewById(R.id.cartProductPrice)
        private val quantityText: TextView = itemView.findViewById(R.id.quantityText)
        private val decreaseButton: ImageView = itemView.findViewById(R.id.decreaseQuantityButton)
        private val increaseButton: ImageView = itemView.findViewById(R.id.increaseQuantityButton)
        private val removeButton: ImageButton = itemView.findViewById(R.id.removeButton)

        fun bind(cartItem: CartItem, position: Int) {
            productName.text = cartItem.productName
            productPrice.text = String.format("₦%,.2f", cartItem.productPrice)
            quantityText.text = cartItem.quantity.toString()

            cartItem.productImage?.let { base64String ->
                try {
                    val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    Glide.with(itemView.context)
                        .load(bitmap)
                        .apply(
                            RequestOptions()
                                .placeholder(R.drawable.placeholder_image)
                                .error(R.drawable.error_image)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .centerCrop()
                        )
                        .into(productImage)
                } catch (e: Exception) {
                    Glide.with(itemView.context)
                        .load(R.drawable.error_image)
                        .into(productImage)
                }
            } ?: run {
                Glide.with(itemView.context)
                    .load(R.drawable.placeholder_image)
                    .into(productImage)
            }

            decreaseButton.setOnClickListener {
                if (cartItem.quantity > 1) {
                    cartItem.quantity--
                    cartItem.totalAmount = cartItem.productPrice * cartItem.quantity
                    quantityText.text = cartItem.quantity.toString()
                    onQuantityChanged(cartItem, position)
                    Log.d("CartAdapter", "Decreased quantity for ${cartItem.productName}: ${cartItem.quantity}")
                }
            }

            increaseButton.setOnClickListener {
                val context = itemView.context
                val newQuantity = cartItem.quantity + 1
                if (newQuantity <= cartItem.stockQuantity) {
                    //cartItem.quantity++
                    cartItem.quantity = newQuantity
                    cartItem.totalAmount = cartItem.productPrice * cartItem.quantity
                    quantityText.text = cartItem.quantity.toString()
                    onQuantityChanged(cartItem, position)
                    Log.d("CartAdapter", "Increased quantity for ${cartItem.productName}: ${cartItem.quantity}")
                }else{
                    Toast.makeText(context, "Low Stock", Toast.LENGTH_SHORT).show()
                }
            }

            removeButton.setOnClickListener {
                Log.d("CartAdapter", "Remove button clicked for position $adapterPosition: ${cartItem.productName}")
                onRemoveItem(cartItem, adapterPosition)
            }
        }
    }

    fun isStockAvailable(
        context: Context,
        product: CartItem?,
        desiredQuantity: Int
    ): Boolean {
        val productID = product?.productID?.toString()
        val availableStock = product?.stockQuantity ?: 0

        if (!productID.isNullOrEmpty() && availableStock > 0) {
            val qtyInCart = CartManager.getCart()
                .firstOrNull { it.productID == productID }?.quantity ?: 0

            //val qtyLeft = availableStock - qtyInCart

            return desiredQuantity  <= availableStock
        } else {
            Toast.makeText(context, "Invalid or unavailable product data.", Toast.LENGTH_SHORT).show()
            return false
        }
    }

}