package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.callbackinterface.BankItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemBanksBinding
import com.elkanah.horizonpaywiderpay.models.Banks_entity

class BankAdapter(private var banks:List<Banks_entity>, private val callback: BankItemCallBackInterface):RecyclerView.Adapter<BanksViewHolder>() {

    private lateinit var binding: ListItemBanksBinding
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BanksViewHolder {
        binding = ListItemBanksBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BanksViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BanksViewHolder, position: Int) {
        val bank = banks[position]
        holder.itemView.setOnClickListener{
            callback.ItemClick(bank)
        }
        holder.bind(bank)
    }
    fun filterList(vmbankList: List<Banks_entity>){
        banks = vmbankList
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = banks.size

}
class BanksViewHolder(private val binding: ListItemBanksBinding) : RecyclerView.ViewHolder(binding.root) {

    fun bind(bank: Banks_entity) {
        binding.bankModel = bank
    }
}