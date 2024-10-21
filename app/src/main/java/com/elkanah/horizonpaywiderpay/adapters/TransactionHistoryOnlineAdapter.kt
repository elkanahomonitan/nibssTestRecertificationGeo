package com.elkanah.horizonpaywiderpay.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.elkanah.horizonpaywiderpay.R
import com.elkanah.horizonpaywiderpay.callbackinterface.HistoryItemCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.HistoryOnlineItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ListItemBinding
import com.elkanah.horizonpaywiderpay.databinding.ListItemOnlineBinding
import com.elkanah.horizonpaywiderpay.models.POSTransactionResponse
import com.elkanah.horizonpaywiderpay.models.TransactionOnline
import java.text.DecimalFormat

class TransactionHistoryOnlineAdapter(private var transHistorys:List<TransactionOnline>, private val callback: HistoryOnlineItemCallBackInterface):
    RecyclerView.Adapter<TransactionHistoryOnlineAdapter.TranHistoryViewHolder>() {
    private lateinit var binding: ListItemOnlineBinding

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TranHistoryViewHolder {
        binding = ListItemOnlineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TranHistoryViewHolder(binding)
    }

    fun onChanged(t: List<TransactionOnline>) {
        // Update the data in the adapter and notify the RecyclerView
        transHistorys = t
        notifyDataSetChanged()
    }

    fun filterList(vTransHis: List<TransactionOnline>){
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

    class TranHistoryViewHolder(private val binding: ListItemOnlineBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(ViewHistory: TransactionOnline) {
            val amount = ViewHistory.transactionAmount?.let {
                val formattedAmount = currencyFormatter(it)
                if (!formattedAmount?.contains(".")!!) "$formattedAmount.00" else formattedAmount
            } ?: "0.00"
            binding.transactionAmount.text = "₦$amount"

            val maxLength = 20
            val text = ViewHistory.narration ?: ""
            binding.transactionName.text = if (text.length > maxLength) {
                "${text.substring(0, maxLength)}..."
            } else {
                text
            }

      /*      if(ViewHistory.responseCode.equals("00")){
                binding.transactionStatus.setTextColor(Color.parseColor("#006400"))
            }else{ binding.transactionStatus.setTextColor(Color.parseColor("#FF0000")) }

            if(ViewHistory.responseCode.equals("P01")){ViewHistory.responseDescription = "Pending"}*/


            if(ViewHistory.transactionAmount!! < 0){
                binding.imageView.setImageResource(android.R.drawable.arrow_down_float)
                binding.imageView.rotation = 180.0f
                binding.imageView.setColorFilter(ContextCompat.getColor(binding.imageView.context, R.color.red))
            }else{
                binding.imageView.setImageResource(android.R.drawable.arrow_down_float)
                binding.imageView.rotation = 360.0f
                binding.imageView.setColorFilter(ContextCompat.getColor(binding.imageView.context, R.color.green))
            }

            binding.historyModelOnline = ViewHistory
            /* binding.setVariable(BR.bankModel, bank)
             binding.executePendingBindings()*/
        }
    }

}

/*fun currencyFormatter(input: Double): String? {
    try {
        val formatter = DecimalFormat("#,##0.00")
        return formatter.format(input)
    } catch (e: NumberFormatException) {
        // Handle the case where the input is not a valid number
        e.printStackTrace()
        return null
    }
}*/
