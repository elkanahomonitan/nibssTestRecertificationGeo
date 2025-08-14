package com.elkanah.horizonpaywiderpay.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize



@Parcelize
data class StoreEntity(
    val store_id: Int,
    val store_name: String,
    val merchant_id: String,
    //val create_at: String,
    //val category_entities: List<CategoryEntity>,
    //val merchant: MerchantEntity?,
    //val merchant_name: String?
) : Parcelable

@Parcelize
data class CategoryEntity(
    val category_id: Int,
    val category_name: String,
    val store_id: Int,
    val created_at: String,
    val product_entities: List<ProductEntity>,
    val store: StoreSummary?
) : Parcelable

@Parcelize
data class ProductEntity(
    val product_id: Int,
    val product_name: String,
    val category_id: Int,
    val product_price: Int,
    val cost_price: Int,
    val created_at: String,
    val category: String,
    val voucher_entities: List<VoucherEntity>
) : Parcelable

@Parcelize
data class VoucherEntity(
    val voucher_id: Int,
    val product_id: Int,
    val cr_account: Int,
    val dr_account: Int,
    val quantity: Int,
    val price: Int,
    val entry_type: Int,
    val user_id: String,
    val transaction_date: String,
    val transaction_time: String,
    val order_id: String,
    val entry_typeNavigation: EntryTypeNavigation?,
    val order: OrderEntity?,
    val product: String
) : Parcelable

@Parcelize
data class EntryTypeNavigation(
    val entry_type: Int,
    val entry_type_description: String,
    val voucher_entities: List<String>
) : Parcelable

@Parcelize
data class OrderEntity(
    val order_id: String,
    val order_discount: Int,
    val user_id: String,
    val regDate: String,
    val regTime: String,
    val voucher_entities: List<String>
) : Parcelable

@Parcelize
data class StoreSummary(
    val store_id: Int,
    val store_name: String,
    val merchant_id: String,
    val create_at: String,
    val category_entities: List<String>,
    val merchant: String
) : Parcelable

@Parcelize
data class MerchantEntity(
    val merchant_id: String,
    val merchant_name: String,
    val store_entities: List<StoreSummary>
) : Parcelable

