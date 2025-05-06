package com.elkanah.horizonpaywiderpay

import android.app.Dialog
import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.adapters.CartAdapter
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.models.TransactionType
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ViewCartActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyCartMessage: TextView
    private lateinit var totalAmountText: TextView
    private lateinit var discountAmountText: TextView
    private lateinit var finalTotalText: TextView
    private lateinit var discountAmountLayout: LinearLayout
    private lateinit var finalTotalLayout: LinearLayout
    private lateinit var checkoutButton: Button
    private lateinit var discountSwitch: SwitchCompat
    private lateinit var discountInputLayout: LinearLayout
    private lateinit var discountLayout: LinearLayout
    private lateinit var totalPriceLayout: LinearLayout
    private lateinit var discountAmountEditText: EditText
    private lateinit var discountPercentageEditText: EditText
    private lateinit var cartAdapter: CartAdapter
    private var cartItems: MutableList<CartItem> = mutableListOf()
    private var originalTotal: Double = 0.0
    private var discountAmount: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_cart)

        recyclerView = findViewById(R.id.cartRecyclerView)
        emptyCartMessage = findViewById(R.id.emptyCartMessage)
        totalAmountText = findViewById(R.id.totalAmountText)
        discountAmountText = findViewById(R.id.discountAmountText)
        discountAmountLayout = findViewById(R.id.discountedAmountLayout)
        finalTotalLayout = findViewById(R.id.finalTotalLayout)
        finalTotalText = findViewById(R.id.finalTotalText)
        checkoutButton = findViewById(R.id.checkoutButton)
        discountSwitch = findViewById(R.id.discountSwitch)
        discountInputLayout = findViewById(R.id.discountInputLayout)
        discountLayout = findViewById(R.id.discountLayout)
        totalPriceLayout = findViewById(R.id.totalAmountLayout)
        discountAmountEditText = findViewById(R.id.discountAmountEditText)
        discountPercentageEditText = findViewById(R.id.discountPercentageEditText)

        // Setup Toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        // Load cart items using CartManager
        cartItems = CartManager.getCart().toMutableList()
        Log.d("ViewCartActivity", "Loaded cart items: $cartItems")

        cartAdapter = CartAdapter(
            cartItems,
            onQuantityChanged = { cartItem, position ->
                Log.d("ViewCartActivity", "Quantity changed for ${cartItem.productName}: ${cartItem.quantity}")
                // Update the quantity in CartManager
                CartManager.updateQuantity(cartItem.productID, cartItem.quantity)
                // Update the local list at the specific position
                cartItems[position] = cartItem
                // Notify the RecyclerView of the specific item change
                cartAdapter.notifyItemChanged(position)
                updateTotalAmount()
            },
            onRemoveItem = { cartItem, position ->
                Log.d("ViewCartActivity", "Removing item at position $position: ${cartItem.productName}")
                cartItems.removeAt(position)
                // Rebuild cartItemsMap by clearing and re-adding remaining items
                CartManager.clearCart()
                cartItems.forEach { CartManager.addToCart(it) }
                cartAdapter.notifyItemRemoved(position)
                cartAdapter.notifyItemRangeChanged(position, cartItems.size)
                updateTotalAmount()
                updateEmptyState()
                Log.d("ViewCartActivity", "Cart items after removal: $cartItems")
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = cartAdapter

        // Setup Discount Switch
        discountSwitch.setOnCheckedChangeListener { _, isChecked ->
            discountInputLayout.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (!isChecked) {
                discountAmountEditText.setText("")
                discountPercentageEditText.setText("")
                updateTotalAmount()
            }
        }

        // Setup Discount EditText Listeners
        discountAmountEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (s.toString().isNotEmpty()) {
                    discountPercentageEditText.setText("")
                }
                updateTotalAmount()
            }
        })

        discountPercentageEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (s.toString().isNotEmpty()) {
                    discountAmountEditText.setText("")
                }
                updateTotalAmount()
            }
        })

        // Update UI
        updateTotalAmount()
        updateEmptyState()

        // Proceed to Checkout
        checkoutButton.setOnClickListener {
            if (cartItems.isNotEmpty()) {
                val finalTotalString = finalTotalText.text.toString()
                val numericString = finalTotalString
                    .replace("Final Total: ₦", "")
                    .replace("₦", "")
                    .replace(",", "")
                    .trim()
                val finalTotalValue = numericString.toDoubleOrNull() ?: 0.0

                if (finalTotalValue > 0) {
                    showPaymentMethodDialog(finalTotalValue)
                } else {
                    Toast.makeText(this, "Total amount must be greater than zero to proceed.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Cart is empty", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showPaymentMethodDialog(amt: Double) {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_payment_methods)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val window = dialog.window
        val layoutParams = window?.attributes
        val displayMetrics = resources.displayMetrics
        val dialogWidth = (displayMetrics.widthPixels * 0.9).toInt()
        layoutParams?.width = dialogWidth
        window?.attributes = layoutParams

        val slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up)
        dialog.findViewById<View>(R.id.paymentTitle)?.startAnimation(slideUp)

        dialog.findViewById<LinearLayout>(R.id.payWithPosLayout)?.setOnClickListener {
            dialog.dismiss()
            val intent = Intent(this, PurchaseActivity::class.java)
            intent.putExtra("amount", amt.toString())
            intent.putExtra(WPConvars.transactionDiscount, discountAmount)
            intent.putExtra(WPConvars.transactionType, TransactionType.INVENTORY.name)
            startActivity(intent)
        }

        dialog.findViewById<LinearLayout>(R.id.payWithTransferLayout)?.setOnClickListener {
            Toast.makeText(this, "Pay with Transfer coming soon", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.findViewById<LinearLayout>(R.id.payWithUssdLayout)?.setOnClickListener {
            Toast.makeText(this, "Pay with USSD coming soon", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.findViewById<Button>(R.id.cancelButton)?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onPause() {
        super.onPause()
        CartManager.saveCart()
    }

    private fun updateTotalAmount() {
        originalTotal = cartItems.sumOf { it.totalAmount }
        totalAmountText.text = String.format("₦%,.2f", originalTotal)

        discountAmount = 0.0
        if (discountSwitch.isChecked) {
            val amountText = discountAmountEditText.text.toString()
            val percentageText = discountPercentageEditText.text.toString()

            if (amountText.isNotEmpty()) {
                discountAmount = amountText.toDoubleOrNull() ?: 0.0
            } else if (percentageText.isNotEmpty()) {
                val percentage = percentageText.toDoubleOrNull() ?: 0.0
                discountAmount = (percentage / 100) * originalTotal
            }
        }

        if (discountAmount > 0 && discountAmount <= originalTotal) {
            discountAmountLayout.visibility = View.VISIBLE
            finalTotalLayout.visibility = View.VISIBLE
            discountAmountText.text = String.format("₦%,.2f", discountAmount)
            val finalTotal = maxOf(0.0, originalTotal - discountAmount)
            finalTotalText.text = String.format("₦%,.2f", finalTotal)
        } else {
            discountAmountLayout.visibility = View.GONE
            finalTotalLayout.visibility = View.GONE
            finalTotalText.text = String.format("₦%,.2f", originalTotal)
        }

        Log.d("ViewCartActivity", "Updated total: $originalTotal, discount: $discountAmount")
    }

    private fun updateEmptyState() {
        if (cartItems.isEmpty()) {
            emptyCartMessage.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
            discountLayout.visibility = View.GONE
            totalPriceLayout.visibility = View.GONE
            checkoutButton.isEnabled = false
        } else {
            emptyCartMessage.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            discountLayout.visibility = View.VISIBLE
            totalPriceLayout.visibility = View.VISIBLE
            checkoutButton.isEnabled = true
        }
        Log.d("ViewCartActivity", "Updated empty state, cart size: ${cartItems.size}")
    }


}