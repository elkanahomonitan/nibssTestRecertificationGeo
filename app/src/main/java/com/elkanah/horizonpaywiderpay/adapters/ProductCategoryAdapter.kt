package com.elkanah.horizonpaywiderpay.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.callbackinterface.ProductCategoryItemCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.VasBeneficiariesItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemBeneficiariesVasBinding
import com.elkanah.horizonpaywiderpay.databinding.ListItemHeaderBinding
import com.elkanah.horizonpaywiderpay.databinding.ListItemProductCategoriesBinding
import com.elkanah.horizonpaywiderpay.models.InventoryProductCategory
import com.elkanah.horizonpaywiderpay.models.VasCustomerBase


class ProductCategoryAdapter(
    private var productcategories: List<InventoryProductCategory>,
    private val callback: ProductCategoryItemCallBackInterface
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }

    private val displayList = mutableListOf<Any>()

    init {
        updateDisplayList()
    }

    private fun updateDisplayList() {
        displayList.clear()
        val groupedCategories = productcategories
            .groupBy { it.categoryName.firstOrNull()?.uppercaseChar() ?: '#' }
            .toSortedMap()
        for ((letter, items) in groupedCategories) {
            displayList.add(letter) // Add section header
            displayList.addAll(items) // Add items under this letter
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (displayList[position] is Char) TYPE_HEADER else TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            val headerBinding = ListItemHeaderBinding.inflate(inflater, parent, false)
            HeaderViewHolder(headerBinding)
        } else {
            val itemBinding = ListItemProductCategoriesBinding.inflate(inflater, parent, false)
            ProductCategoriesViewHolder(itemBinding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = displayList[position]
        if (holder is HeaderViewHolder && item is Char) {
            holder.bind(item)
        } else if (holder is ProductCategoriesViewHolder && item is InventoryProductCategory) {
            holder.itemView.setOnClickListener { callback.ItemClick(item) }
            holder.bind(item)
        }
    }

    override fun getItemCount(): Int = displayList.size

    fun updateList(newList: List<InventoryProductCategory>) {
        val diffCallback = ProductCategoryDiffUtil(productcategories, newList)
        val diffResult = DiffUtil.calculateDiff(diffCallback)

        productcategories = newList
        updateDisplayList()
        diffResult.dispatchUpdatesTo(this)
    }
}

// ViewHolder for section headers
class HeaderViewHolder(private val binding: ListItemHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
    fun bind(letter: Char) {
        binding.headerText.text = letter.toString()
    }
}

// ViewHolder for normal category items
class ProductCategoriesViewHolder(private val binding: ListItemProductCategoriesBinding) : RecyclerView.ViewHolder(binding.root) {
    fun bind(category: InventoryProductCategory) {
        binding.prodCategoriesModel = category
    }
}

// DiffUtil for efficient updates
class ProductCategoryDiffUtil(
    private val oldList: List<InventoryProductCategory>,
    private val newList: List<InventoryProductCategory>
) : DiffUtil.Callback() {

    override fun getOldListSize() = oldList.size
    override fun getNewListSize() = newList.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition].productCategoryID == newList[newItemPosition].productCategoryID
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition] == newList[newItemPosition]
    }
}