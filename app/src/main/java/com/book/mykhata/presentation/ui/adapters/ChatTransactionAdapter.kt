
package com.book.mykhata.presentation.ui.adapters

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.View
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.databinding.ItemChatTransactionBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatTransactionAdapter :
    ListAdapter<TransactionEntity, ChatTransactionAdapter.ChatViewHolder>(
        TransactionDiffCallback()
    ) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ChatViewHolder {
        val binding = ItemChatTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ChatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ChatViewHolder(
        private val binding: ItemChatTransactionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: TransactionEntity) {

            val isGiven = transaction.type == "GIVEN"

            // Transaction type
            binding.tvTransactionType.text = binding.root.context.getString(
                if (isGiven) R.string.to_receive else R.string.to_pay
            )

            binding.tvTransactionType.setTextColor(
                binding.root.context.getColor(
                    if (isGiven) R.color.receive else R.color.pay
                )
            )

            // Amount
            binding.tvTransactionAmount.text =
                formatAmount(transaction.amountPaise)

            // Bubble background
            binding.layoutChatBubble.setBackgroundResource(
                if (isGiven) {
                    R.drawable.bg_chat_receive
                } else {
                    R.drawable.bg_chat_pay
                }
            )

            // Note
            binding.tvTransactionNote.apply {
                text = transaction.note.orEmpty()
                visibility = if (transaction.note.isNullOrBlank()) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
            }

            // Date
            binding.tvTransactionDate.text =
                formatDate(transaction.transactionDate)

            // Bubble alignment
            binding.chatBubbleContainer.gravity =
                if (isGiven) Gravity.START else Gravity.END

            // Bubble width
            binding.layoutChatBubble.layoutParams.width =
                ViewGroup.LayoutParams.WRAP_CONTENT

            binding.layoutChatBubble.requestLayout()
        }

        private fun formatAmount(amountPaise: Long): String {
            val amount = amountPaise / 100.0
            return "₹%,.2f".format(Locale("en", "IN"), amount)
        }

        private fun formatDate(timestamp: Long): String {
            val formatter = SimpleDateFormat(
                "dd MMM yyyy, hh:mm a",
                Locale.getDefault()
            )
            return formatter.format(Date(timestamp))
        }
    }

    class TransactionDiffCallback :
        DiffUtil.ItemCallback<TransactionEntity>() {

        override fun areItemsTheSame(
            oldItem: TransactionEntity,
            newItem: TransactionEntity
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: TransactionEntity,
            newItem: TransactionEntity
        ): Boolean {
            return oldItem == newItem
        }
    }
}
