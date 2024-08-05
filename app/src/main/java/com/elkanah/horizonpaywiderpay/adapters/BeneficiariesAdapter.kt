package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.callbackinterface.BeneficiariesItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemBeneficiariesBinding
import com.elkanah.horizonpaywiderpay.models.CustomerAccountDetail

class BeneficiariesAdapter(private var beneficiaries:List<CustomerAccountDetail>, private val callback: BeneficiariesItemCallBackInterface):
    RecyclerView.Adapter<BeneficiariesViewHolder>() {

    private lateinit var binding: ListItemBeneficiariesBinding
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BeneficiariesViewHolder {
        binding = ListItemBeneficiariesBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BeneficiariesViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BeneficiariesViewHolder, position: Int) {
        val beneficiary = beneficiaries[position]
        holder.itemView.setOnClickListener{
            callback.ItemClick(beneficiary)
        }
        holder.bind(beneficiary)
    }
    fun filterList(vmbeneficiaryList: List<CustomerAccountDetail>){
        beneficiaries = vmbeneficiaryList
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = beneficiaries.size

}
class BeneficiariesViewHolder(private val binding: ListItemBeneficiariesBinding) : RecyclerView.ViewHolder(binding.root) {

    fun bind(beneficiary: CustomerAccountDetail) {
        binding.beneficiariesModel = beneficiary
    }
}