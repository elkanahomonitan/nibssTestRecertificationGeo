package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.callbackinterface.BankItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemBanksBinding
import com.elkanah.horizonpaywiderpay.databinding.ListItemHeaderBinding
import com.elkanah.horizonpaywiderpay.models.Banks_entity

class BankAdapter(private var banks: List<Banks_entity>, private val callback: BankItemCallBackInterface) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var groupedList: List<Pair<String?, Banks_entity?>> = emptyList()

    init {
        updateGroupedList()
    }

    companion object {
        private const val HEADER_TYPE = 0
        private const val ITEM_TYPE = 1
    }

    override fun getItemViewType(position: Int): Int {
        return if (groupedList[position].second == null) HEADER_TYPE else ITEM_TYPE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == HEADER_TYPE) {
            val binding = ListItemHeaderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            BankHeaderViewHolder(binding)
        } else {
            val binding = ListItemBanksBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            BankViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val pair: Pair<String?, Banks_entity?> = groupedList[position] // Explicitly define type
        val header: String? = pair.first
        val bank: Banks_entity? = pair.second

        when (holder) {
            is BankHeaderViewHolder -> holder.bind(header ?: "")
            is BankViewHolder -> {
                if (bank != null) {
                    holder.itemView.setOnClickListener { callback.ItemClick(bank) }
                    holder.bind(bank)
                }
            }
        }
    }


    override fun getItemCount(): Int = groupedList.size

    fun filterList(filteredBanks: List<Banks_entity>) {
        banks = filteredBanks
        updateGroupedList()
        notifyDataSetChanged()
    }

    private fun updateGroupedList() {
        groupedList = banks
            .sortedBy { it.bankname }
            .groupBy { it.bankname.firstOrNull()?.uppercase() ?: "#" }
            .flatMap { (header, items) ->
                listOf(header to null) + items.map { null to it }
            }
    }
}

class BankViewHolder(private val binding: ListItemBanksBinding) : RecyclerView.ViewHolder(binding.root) {
    fun bind(bank: Banks_entity) {
        binding.bankModel = bank
    }
}

class BankHeaderViewHolder(private val binding: ListItemHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
    fun bind(header: String) {
        binding.headerText.text = header
    }
}
