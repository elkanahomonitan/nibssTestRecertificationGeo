package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.callbackinterface.VasBillerCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemBillerBinding
import com.elkanah.horizonpaywiderpay.models.VasBillerFromGroup

class VasBillerFromGroupIDAdapter(private var billers:List<VasBillerFromGroup>, private val callback: VasBillerCallBackInterface):RecyclerView.Adapter<VasBillerViewHolder>() {

    private lateinit var binding: ListItemBillerBinding
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VasBillerViewHolder {
        binding = ListItemBillerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VasBillerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VasBillerViewHolder, position: Int) {
        val biller = billers[position]
        holder.itemView.setOnClickListener{
            callback.onItemClick(biller)
        }
        holder.bind(biller)
    }
    fun filterList(vmBillerList: List<VasBillerFromGroup>){
        billers = vmBillerList
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = billers.size

}
class VasBillerViewHolder(private val binding: ListItemBillerBinding) : RecyclerView.ViewHolder(binding.root) {

    fun bind(biller: VasBillerFromGroup) {
        binding.billerModel = biller
    }
}