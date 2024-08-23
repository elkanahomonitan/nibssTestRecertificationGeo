package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.callbackinterface.VasProductCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemVasProductBinding
import com.elkanah.horizonpaywiderpay.models.VasProductFromBiller

class VasProductAdapter(private var products:List<VasProductFromBiller>, private val callback: VasProductCallBackInterface):RecyclerView.Adapter<VasProductViewHolder>() {

    private lateinit var binding: ListItemVasProductBinding
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VasProductViewHolder {
        binding = ListItemVasProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VasProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VasProductViewHolder, position: Int) {
        val product = products[position]
        holder.itemView.setOnClickListener{
            callback.onItemClick(product)
        }
        holder.bind(product)
    }
    fun filterList(vmProductList: List<VasProductFromBiller>){
        products = vmProductList
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = products.size

}
class VasProductViewHolder(private val binding: ListItemVasProductBinding) : RecyclerView.ViewHolder(binding.root) {

    fun bind(product: VasProductFromBiller) {
        binding.vasProductModel = product
    }
}