package com.elkanah.horizonpaywiderpay.etlutil

import android.content.Context
import android.util.Log
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object CartManager {
    private val gson = Gson()
    private val cartItemsMap: MutableMap<String, CartItem> by lazy {
        val items = getCartFromStorage()
        items.associateBy { it.productID }.toMutableMap()
    }

    // Used when adding items (e.g., from ProductDetailsBottomSheet)
    fun addToCart(item: CartItem) {
        try {
            val existingItem = cartItemsMap[item.productID]
            if (existingItem != null) {
                // Increment the quantity
                existingItem.quantity = (existingItem.quantity ?: 0) + (item.quantity ?: 1)
                existingItem.totalAmount = (existingItem.productPrice ?: 0.0) * existingItem.quantity
            } else {
                // Add a new item to the map
                cartItemsMap[item.productID] = item
            }
        } catch (e: Exception) {
            Log.e("CartManager", "Error adding to cart: ${e.message}", e)
        }
    }

    // New method for directly updating the quantity (used by ViewCartActivity)
    fun updateQuantity(productID: String, newQuantity: Int) {
        try {
            val existingItem = cartItemsMap[productID]
            if (existingItem != null) {
                existingItem.quantity = newQuantity
                existingItem.totalAmount = (existingItem.productPrice ?: 0.0) * existingItem.quantity
            }
        } catch (e: Exception) {
            Log.e("CartManager", "Error updating quantity: ${e.message}", e)
        }
    }

    fun getCart(): List<CartItem> {
        return cartItemsMap.values.toList()
    }

    fun clearCart() {
        try {
            cartItemsMap.clear()
            saveCart()
            Log.d("CartManager", "Cart cleared")
        } catch (e: Exception) {
            Log.e("CartManager", "Error clearing cart: ${e.message}", e)
        }
    }

    fun saveCart() {
        try {
            val cartItems = getCart()
            FlatFile.prefs.push(WPConvars.currentCartItems, gson.toJson(cartItems))
            Log.d("CartManager", "Cart saved: ${cartItems.size} items")
        } catch (e: Exception) {
            Log.e("CartManager", "Error saving cart: ${e.message}", e)
        }
    }

    private fun getCartFromStorage(): List<CartItem> {
        return try {
            val json = FlatFile.prefs.pull(WPConvars.currentCartItems, "[]")
            val type = object : TypeToken<List<CartItem>>() {}.type
            gson.fromJson<List<CartItem>>(json, type) ?: emptyList()
        } catch (e: Exception) {
            Log.e("CartManager", "Error retrieving cart: ${e.message}", e)
            emptyList()
        }
    }
}