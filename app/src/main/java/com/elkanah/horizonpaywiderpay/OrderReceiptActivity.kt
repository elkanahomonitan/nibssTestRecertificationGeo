package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.icu.text.SimpleDateFormat
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.RemoteException
import android.util.Log
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.adapters.ReceiptItemAdapter
import com.elkanah.horizonpaywiderpay.databinding.ActivityAddProductBinding
import com.elkanah.horizonpaywiderpay.databinding.ActivityOrderReceiptBinding
import com.elkanah.horizonpaywiderpay.etlutil.CartManager
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.AddProductFactory
import com.elkanah.horizonpaywiderpay.factory.ReceiptFactory
import com.elkanah.horizonpaywiderpay.factory.SalesReceiptFactory
import com.elkanah.horizonpaywiderpay.modalsheet.AddProductCategoryDialog
import com.elkanah.horizonpaywiderpay.models.CartItem
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.Sales
import com.elkanah.horizonpaywiderpay.models.SalesItem
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.AddProductViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.ReceiptViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.SalesReceiptViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.gson.Gson
import com.horizonpay.smartpossdk.aidl.printer.AidlPrinterListener
import com.horizonpay.smartpossdk.aidl.printer.IAidlPrinter
import com.horizonpay.smartpossdk.data.PrinterConst
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale

class OrderReceiptActivity : AppCompatActivity() {

    private lateinit var receiptViewModel: SalesReceiptViewModel
    private lateinit var biding: ActivityOrderReceiptBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var isDialogShowing: Boolean = false
    private lateinit var repo: InventoryRepository
    private lateinit var repoDash: DashboardRepository
    var printer: IAidlPrinter? = null
    private var printCount: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityOrderReceiptBinding.inflate(layoutInflater)
        setContentView(biding.root)
        repo = InventoryRepository(this)
        repoDash = DashboardRepository(this)
        receiptViewModel =
            ViewModelProvider(this, SalesReceiptFactory(repo)).get(SalesReceiptViewModel::class.java)
        biding.vmOrderReceipt = receiptViewModel
        biding.lifecycleOwner = this


        try {
            printer = DeviceHelper.getPrinter()
        } catch (e: RemoteException) {
            e.printStackTrace()
        }


        // Get data from Intent
        val dataFrom = intent.getBooleanExtra("data_from", false)
        val saleID = intent.getStringExtra(WPConvars.saleID) ?: ""
        val amount = intent.getDoubleExtra("amount", 0.0)
        //val tot_amount = intent.getDoubleExtra("tot_amount", 0.0)
        val discount = intent.getDoubleExtra(WPConvars.transactionDiscount, 0.0)
        val transactionType = intent.getStringExtra(WPConvars.transactionType) ?: "Unknown"
        val transactionData = intent.getStringExtra(WPConvars.transactionData) ?: ""
        val saleDate = intent.getStringExtra("saleDate") ?: ""
        val json = intent.getStringExtra("cartItems")
        val saleJson = intent.getStringExtra("saleData")
        var saleData = Sales("")

        saleData = saleJson.toSaleOrFallback(saleData)
        var cartItems = CartManager.getCart()
        if(dataFrom){
            cartItems = json.toCartItemsOrFallback(cartItems)
        }

        biding.receiptResponse.text = transactionData

        biding.orderNumber.text = if (saleID.isNotEmpty()) "Order #$saleID" else "Order #${(10000..99999).random()}"

        // Set order date
        biding.orderDate.text = repoDash.formatOrderDate(saleDate)

        // Setup RecyclerView
        biding.receiptItemsRecyclerView.layoutManager = LinearLayoutManager(this)
        biding.receiptItemsRecyclerView.adapter = ReceiptItemAdapter(cartItems)

        // Set summary details
        val subtotal = cartItems.sumOf { it.totalAmount }
        biding.subtotalText.text = String.format("₦%,.2f", subtotal)

        if (discount > 0) {
            biding.discountLayout.visibility = View.VISIBLE
            biding.discountText.text = String.format("₦%,.2f", discount)
        } else {
            biding.discountLayout.visibility = View.GONE
        }

        biding.totalText.text = String.format("₦%,.2f", amount)
        biding.paymentMethodText.text = transactionType

        // Add fade-in animation
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        findViewById<View>(R.id.headerLayout)?.startAnimation(fadeIn)

        // Button click listeners
        biding.printButton.setOnClickListener {
            print(saleData, cartItems, 0)
            /*
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Order Receipt - $orderNumber")
                putExtra(Intent.EXTRA_TEXT, buildReceiptText(orderNumber, currentDate, cartItems, subtotal, discount, amount, transactionType))
            }
            startActivity(Intent.createChooser(shareIntent, "Share Receipt"))
             */
        }

        biding.backToHomeButton.setOnClickListener {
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

        /*
        //store cartitems to sales
        //val cartItems = CartManager.getCart()
        receiptViewModel.salesData.value?.paymentResponse = transactionData
        //receiptViewModel.salesData.value?.totalAmount = tot_amount
        receiptViewModel.salesData.value?.amountPaid = amount
        receiptViewModel.salesData.value?.discount = discount
        receiptViewModel.salesData.value?.paymentResponse = transactionData
        receiptViewModel.salesData.value?.paymentMethod = "POS"
        receiptViewModel.salesData.value?.paymentStatus = ""
        receiptViewModel.cartItem.value = cartItems
        receiptViewModel.addNewSales()
         */

        initialisedActions()

        CartManager.clearCart()

    }

    private fun initialisedActions() {

        receiptViewModel.viewModelEvent.observe(this) {
            when (it) {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                else -> {}
            }
        }

    }

    private fun print(it: Sales?, item:List<CartItem>, btnFlag:Int) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                //ShowMessage(it?.responseDescription!!)

                printer!!.printBmp(
                    true,
                    false,
                    repoDash.generateOrderBitmap(it!!, item!!),
                    0,
                    object : AidlPrinterListener.Stub() {

                        @Throws(RemoteException::class)
                        override fun onError(i: Int) {
                            runOnUiThread {
                                progressDialog.stop()
                                printCount++
                                when (i) {
                                    PrinterConst.RetCode.ERROR_PRINT_NOPAPER -> toastMessage(
                                        getString(R.string.msg_print_paper)
                                    )
                                    PrinterConst.RetCode.ERROR_DEV -> toastMessage(
                                        getString(R.string.msg_print_device)
                                    )
                                    PrinterConst.RetCode.ERROR_DEV_IS_BUSY -> toastMessage(
                                        getString(R.string.msg_print_busy)
                                    )
                                    PrinterConst.RetCode.ERROR_BATTERY_LOW -> toastMessage(
                                        getString(R.string.msg_print_battery_low)
                                    )
                                    PrinterConst.RetCode.ERROR_PRINT_ILLIGALARGUMENT -> toastMessage(
                                        getString(R.string.msg_print_illegal_arg)
                                    )
                                    PrinterConst.RetCode.ERROR_HIGHTEMP -> toastMessage(
                                        getString(R.string.msg_print_high_temp)
                                    )
                                    PrinterConst.RetCode.ERROR_PRINT_BITMAP_WIDTH_OVERFLOW -> toastMessage(
                                        getString(R.string.msg_print_width_overflow)
                                    )
                                    PrinterConst.RetCode.ERROR_OTHER -> toastMessage(
                                        getString(R.string.msg_print_other)
                                    )
                                    else -> toastMessage(getString(R.string.msg_print_other_unknown))
                                }
                            }

                        }

                        @Throws(RemoteException::class)
                        override fun onPrintSuccess() {
                            runOnUiThread {
                                progressDialog.stop()
                                printCount = 0
                                when(btnFlag){
                                    0 -> {biding.printButton.visibility = View.GONE}
                                    //1 -> {biding.printBtnMerchant.visibility = View.GONE}

                                }
                                toastMessage(getString(R.string.msg_print_succ))
                            }


                        }
                    })


            } catch (e: RemoteException) {
                e.printStackTrace()
            } finally {
                //button.setEnabled(true)
            }
        }


    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when (flag) {
            1 -> {}
            else -> {}
        }
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when (flag) {
            1 -> {
                progressDialog.start(message)
            }
            0 -> {
                progressDialog.stop()
            }
            else -> {}
        }
    }

    fun String?.toCartItemsOrFallback(fallback: List<CartItem>): List<CartItem> {
        if (this.isNullOrEmpty()) return fallback

        return try {
            Gson().fromJson(this, Array<CartItem>::class.java)?.toList() ?: fallback
        } catch (e: Exception) {
            Log.e("CartItems", "Error parsing JSON", e)
            fallback
        }
    }
    fun String?.toSaleOrFallback(fallback: Sales): Sales {
        if (this.isNullOrEmpty()) return fallback
        return try {
            Gson().fromJson(this, Sales::class.java) ?: fallback
        } catch (e: Exception) {
            Log.e("Sale", "Error parsing JSON", e)
            fallback
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        CartManager.clearCart()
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