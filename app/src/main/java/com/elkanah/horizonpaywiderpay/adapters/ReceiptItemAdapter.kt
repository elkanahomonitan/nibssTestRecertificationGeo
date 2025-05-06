package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.models.CartItem

class ReceiptItemAdapter(
    private val items: List<CartItem>
) : RecyclerView.Adapter<ReceiptItemAdapter.ReceiptItemViewHolder>() {

    class ReceiptItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val productName: TextView = itemView.findViewById(R.id.productName)
        val quantity: TextView = itemView.findViewById(R.id.quantity)
        val price: TextView = itemView.findViewById(R.id.price)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiptItemViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_receipt, parent, false)
        return ReceiptItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReceiptItemViewHolder, position: Int) {
        val item = items[position]
        holder.productName.text = item.productName
        holder.quantity.text = "x${item.quantity}"
        holder.price.text = String.format("₦%,.2f", item.totalAmount)
    }

    override fun getItemCount(): Int = items.size
}