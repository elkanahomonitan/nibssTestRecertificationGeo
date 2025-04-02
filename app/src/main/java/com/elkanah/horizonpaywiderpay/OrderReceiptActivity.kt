package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.icu.text.SimpleDateFormat
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.adapters.ReceiptItemAdapter
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.WPConvars
import java.util.Date
import java.util.Locale

class OrderReceiptActivity : AppCompatActivity() {

    private lateinit var receiptItemsRecyclerView: RecyclerView
    private lateinit var orderNumberText: TextView
    private lateinit var orderDateText: TextView
    private lateinit var subtotalText: TextView
    private lateinit var discountText: TextView
    private lateinit var discountLayout: LinearLayout
    private lateinit var totalText: TextView
    private lateinit var paymentMethodText: TextView
    private lateinit var shareButton: Button
    private lateinit var backToHomeButton: Button
    private lateinit var receiptResponse: TextView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_receipt)

        // Initialize views
        receiptItemsRecyclerView = findViewById(R.id.receiptItemsRecyclerView)
        orderNumberText = findViewById(R.id.orderNumber)
        orderDateText = findViewById(R.id.orderDate)
        subtotalText = findViewById(R.id.subtotalText)
        discountText = findViewById(R.id.discountText)
        discountLayout = findViewById(R.id.discountLayout)
        totalText = findViewById(R.id.totalText)
        paymentMethodText = findViewById(R.id.paymentMethodText)
        shareButton = findViewById(R.id.shareButton)
        backToHomeButton = findViewById(R.id.backToHomeButton)
        receiptResponse = findViewById(R.id.receiptResponse)

        // Get data from Intent
        val amount = intent.getDoubleExtra("amount", 0.0)
        val discount = intent.getDoubleExtra(WPConvars.transactionDiscount, 0.0)
        val transactionType = intent.getStringExtra(WPConvars.transactionType) ?: "Unknown"
        val transactionData = intent.getStringExtra(WPConvars.transactionData) ?: ""
        val cartItems = CartManager.getCart()

        receiptResponse.text = transactionData
        // Generate order number (for demo purposes)
        val orderNumber = "Order #${(10000..99999).random()}"
        orderNumberText.text = orderNumber

        // Set order date
        val currentDate = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())
        orderDateText.text = currentDate

        // Setup RecyclerView
        receiptItemsRecyclerView.layoutManager = LinearLayoutManager(this)
        receiptItemsRecyclerView.adapter = ReceiptItemAdapter(cartItems)

        // Set summary details
        val subtotal = cartItems.sumOf { it.totalAmount }
        subtotalText.text = String.format("₦%,.2f", subtotal)

        if (discount > 0) {
            discountLayout.visibility = View.VISIBLE
            discountText.text = String.format("₦%,.2f", discount)
        } else {
            discountLayout.visibility = View.GONE
        }

        totalText.text = String.format("₦%,.2f", amount)
        paymentMethodText.text = transactionType

        // Add fade-in animation
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        findViewById<View>(R.id.headerLayout)?.startAnimation(fadeIn)

        // Button click listeners
        shareButton.setOnClickListener {
            Toast.makeText(this, "Print Receipt", Toast.LENGTH_SHORT).show()
            /*
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Order Receipt - $orderNumber")
                putExtra(Intent.EXTRA_TEXT, buildReceiptText(orderNumber, currentDate, cartItems, subtotal, discount, amount, transactionType))
            }
            startActivity(Intent.createChooser(shareIntent, "Share Receipt"))

             */
        }

        backToHomeButton.setOnClickListener {

            if(transactionData.isNotEmpty() && !transactionData.contains("Failed")){
                // Clear the cart after successful payment
                CartManager.clearCart()
            }
            // Navigate back to the home screen (replace MainActivity with your home activity)
            val intent = Intent(this, ProductsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }
    }

    private fun buildReceiptText(
        orderNumber: String,
        date: String,
        items: List<CartItem>,
        subtotal: Double,
        discount: Double,
        total: Double,
        paymentMethod: String
    ): String {
        val sb = StringBuilder()
        sb.append("Order Receipt\n")
        sb.append("$orderNumber\n")
        sb.append("Date: $date\n\n")
        sb.append("Items Purchased:\n")
        items.forEach {
            sb.append("${it.productName} (x${it.quantity}) - ₦${String.format("%,.2f", it.totalAmount)}\n")
        }
        sb.append("\nSubtotal: ₦${String.format("%,.2f", subtotal)}\n")
        if (discount > 0) {
            sb.append("Discount: ₦${String.format("%,.2f", discount)}\n")
        }
        sb.append("Total: ₦${String.format("%,.2f", total)}\n")
        sb.append("Payment Method: $paymentMethod\n")
        return sb.toString()
    }
}