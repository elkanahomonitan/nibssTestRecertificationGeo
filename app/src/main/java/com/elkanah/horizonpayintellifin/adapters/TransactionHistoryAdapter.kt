package com.elkanah.horizonpayintellifin.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpayintellifin.R
import com.elkanah.horizonpayintellifin.callbackinterface.HistoryItemCallBackInterface
import com.elkanah.horizonpayintellifin.databinding.ListItemBinding
import com.elkanah.horizonpayintellifin.models.POSTransactionResponse
import java.text.DecimalFormat

class TransactionHistoryAdapter(private var transHistorys:List<POSTransactionResponse>, private val callback: HistoryItemCallBackInterface):
    RecyclerView.Adapter<TransactionHistoryAdapter.TranHistoryViewHolder>() {
    private lateinit var binding: ListItemBinding

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TranHistoryViewHolder {
        binding = ListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TranHistoryViewHolder(binding)
    }

    fun onChanged(t: List<POSTransactionResponse>) {
        // Update the data in the adapter and notify the RecyclerView
        transHistorys = t
        notifyDataSetChanged()
    }

    fun filterList(vTransHis: List<POSTransactionResponse>){
        transHistorys = vTransHis
        notifyDataSetChanged()
    }

    override fun onBindViewHolder(holder: TranHistoryViewHolder, position: Int) {
        val transHistory = transHistorys[position]
        holder.itemView.setOnClickListener{
            callback.ItemClick(transHistory)
        }
        holder.bind(transHistory)

    }

    override fun getItemCount(): Int = transHistorys.size

    class TranHistoryViewHolder(private val binding: ListItemBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(ViewHistory: POSTransactionResponse) {
            if (ViewHistory.amount?.isNullOrBlank() == true && ViewHistory.amount.toString() != "null"){binding.transactionAmount.text = "₦0.00"}
            else{
                var tAmount = ViewHistory.amount?.let { currencyFormatter(it) }
                if(!tAmount!!.contains(".")){tAmount = "$tAmount.00"}
                binding.transactionAmount.text = "₦$tAmount"
            }
            if(ViewHistory.responseCode.equals("00")){
                binding.transactionStatus.setTextColor(Color.parseColor("#006400"))
            }else{ binding.transactionStatus.setTextColor(Color.parseColor("#FF0000")) }

            if(ViewHistory.responseCode.equals("P01")){ViewHistory.responseDescription = "Pending"}

            when(ViewHistory.narration){
                "POS Transaction" -> binding.imageView.setImageResource(R.drawable.pos_transaction)
                else -> binding.imageView.setImageResource(R.drawable.other_transaction)
            }
            binding.historyModel = ViewHistory
            /* binding.setVariable(BR.bankModel, bank)
             binding.executePendingBindings()*/
        }
    }

}

fun currencyFormatter(input: String): String? {
    try {
        val num = input.toDouble()
        val formatter = DecimalFormat("#,##0.00")
        return formatter.format(num)
    } catch (e: NumberFormatException) {
        // Handle the case where the input is not a valid number
        e.printStackTrace()
        return null
    }
}
