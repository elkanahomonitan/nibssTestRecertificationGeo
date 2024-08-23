package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.callbackinterface.VasBeneficiariesItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemBeneficiariesVasBinding
import com.elkanah.horizonpaywiderpay.models.VasCustomerBase


class VasBeneficiariesAdapter(private var beneficiaries:List<VasCustomerBase>, private val callback: VasBeneficiariesItemCallBackInterface):
    RecyclerView.Adapter<VasBeneficiariesViewHolder>() {

    private lateinit var binding: ListItemBeneficiariesVasBinding
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VasBeneficiariesViewHolder {
        binding = ListItemBeneficiariesVasBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VasBeneficiariesViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VasBeneficiariesViewHolder, position: Int) {
        val beneficiary = beneficiaries[position]
        holder.itemView.setOnClickListener{
            callback.ItemClick(beneficiary)
        }
        holder.bind(beneficiary)
    }
    fun filterList(vmbeneficiaryList: List<VasCustomerBase>){
        beneficiaries = vmbeneficiaryList
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = beneficiaries.size

}
class VasBeneficiariesViewHolder(private val binding: ListItemBeneficiariesVasBinding) : RecyclerView.ViewHolder(binding.root) {

    fun bind(beneficiary: VasCustomerBase) {
        binding.beneficiariesModel = beneficiary
    }
}