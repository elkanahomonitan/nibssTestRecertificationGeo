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
import com.elkanah.horizonpaywiderpay.models.Sales
import java.text.DecimalFormat

import java.text.NumberFormat
import java.util.*

class SalesAdapter : RecyclerView.Adapter<SalesAdapter.SalesViewHolder>() {

    private var salesList: List<Sales> = emptyList()
    private var totalSalesAmount: Double = 0.0

    var onItemClick: ((Sales) -> Unit)? = null

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        return salesList[position].saleID.hashCode().toLong()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SalesViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sale, parent, false)
        return SalesViewHolder(view)
    }

    override fun onBindViewHolder(holder: SalesViewHolder, position: Int) {
        val sale = salesList[position]
        holder.bind(sale)

        // Alternate row colors for better readability
        holder.itemView.setBackgroundResource(
            if (position % 2 == 0) R.color.white else R.color.gray_light
        )

        holder.itemView.setOnClickListener {
            onItemClick?.invoke(sale)
        }
    }

    override fun getItemCount(): Int = salesList.size

    fun updateSales(newSales: List<Sales>) {
        totalSalesAmount = newSales.sumOf { it.amountPaid }

        val diffCallback = SalesDiffCallback(salesList, newSales)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        salesList = newSales
        diffResult.dispatchUpdatesTo(this)
    }

    inner class SalesViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val saleIdView: TextView = itemView.findViewById(R.id.tv_item_name)
        private val paymentStatusView: TextView = itemView.findViewById(R.id.tv_quantity)
        private val totalAmountView: TextView = itemView.findViewById(R.id.tv_total_amount)

        fun bind(sale: Sales) {
            saleIdView.text = "#${sale.saleID.takeLast(4)}" // Show last 4 digits for brevity
            paymentStatusView.text = sale.paymentResponse
            totalAmountView.text = formatCurrency(sale.amountPaid)

            // Color code payment status
            when (sale.paymentStatus?.lowercase()) {
                "paid" -> paymentStatusView.setTextColor(itemView.context.getColor(R.color.green))
                "pending" -> paymentStatusView.setTextColor(itemView.context.getColor(R.color.orange))
                "failed" -> paymentStatusView.setTextColor(itemView.context.getColor(R.color.red))
            }
        }
    }



    fun getTotalSalesAmount(): Double {
        return totalSalesAmount
    }

    fun formatCurrency(amount: Double): String {
        try {
            val formatter = DecimalFormat("#,##0.00")
            return "₦${formatter.format(amount)}"
        } catch (e: NumberFormatException) {
            // Handle the case where the input is not a valid number
            e.printStackTrace()
            return  "₦${"%.2f".format(amount)}"
        }
    }

    class SalesDiffCallback(
        private val oldList: List<Sales>,
        private val newList: List<Sales>
    ) : DiffUtil.Callback() {

        override fun getOldListSize(): Int = oldList.size
        override fun getNewListSize(): Int = newList.size

        override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean {
            return oldList[oldPos].saleID == newList[newPos].saleID
        }

        override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean {
            return oldList[oldPos] == newList[newPos]
        }
    }
}
