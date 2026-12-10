package com.book.mykhata.presentation.ui.adapters

import android.graphics.Paint
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.databinding.ItemChatTransactionBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatTransactionAdapter(
    private val onTransactionMenuClick: (TransactionEntity, View) -> Unit
) : ListAdapter<TransactionEntity, ChatTransactionAdapter.ChatViewHolder>(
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
        return ChatViewHolder(binding, onTransactionMenuClick)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ChatViewHolder(
        private val binding: ItemChatTransactionBinding,
        private val onTransactionMenuClick: (TransactionEntity, View) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: TransactionEntity) {
            val context = binding.root.context
            val isReceived = transaction.type == "RECEIVED"
            val isDeleted = transaction.isDeleted
            val isUpdated = !isDeleted && transaction.updatedAt > transaction.createdAt + 500L

            // Transaction type
            binding.tvTransactionType.text = context.getString(
                if (isReceived) R.string.you_got else R.string.you_gave
            )

            binding.tvTransactionType.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isReceived) R.color.receive else R.color.pay
                )
            )

            // Amount & deleted strikethrough
            binding.tvTransactionAmount.text = formatAmount(transaction.amountPaise)
            binding.tvTransactionAmount.paintFlags = if (isDeleted) {
                binding.tvTransactionAmount.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                binding.tvTransactionAmount.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            // Bubble background & faded deleted state
            binding.layoutChatBubble.setBackgroundResource(
                if (isReceived) {
                    R.drawable.bg_chat_receive
                } else {
                    R.drawable.bg_chat_pay
                }
            )
            binding.layoutChatBubble.alpha = if (isDeleted) 0.45f else 1.0f

            // Note
            binding.tvTransactionNote.apply {
                text = transaction.note.orEmpty()
                visibility = if (transaction.note.isNullOrBlank()) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
            }

            // Original transaction date
            binding.tvTransactionDate.text = formatDate(transaction.transactionDate)

            // Updated / Deleted timestamp
            binding.tvTransactionUpdated.apply {
                when {
                    isDeleted -> {
                        visibility = View.VISIBLE
                        text = context.getString(
                            R.string.transaction_deleted_at,
                            formatDate(transaction.updatedAt)
                        )
                    }
                    isUpdated -> {
                        visibility = View.VISIBLE
                        text = context.getString(
                            R.string.transaction_updated_at,
                            formatDate(transaction.updatedAt)
                        )
                    }
                    else -> {
                        visibility = View.GONE
                    }
                }
            }

            // Bubble actions (disabled for deleted transactions)
            if (isDeleted) {
                binding.ivTransactionMore.visibility = View.GONE
                binding.ivTransactionMore.setOnClickListener(null)
                binding.layoutChatBubble.setOnClickListener(null)
                binding.layoutChatBubble.setOnLongClickListener(null)
                binding.layoutChatBubble.isClickable = false
                binding.layoutChatBubble.isLongClickable = false
            } else {
                binding.ivTransactionMore.visibility = View.VISIBLE
                binding.ivTransactionMore.setOnClickListener {
                    onTransactionMenuClick(transaction, binding.ivTransactionMore)
                }
                binding.layoutChatBubble.isClickable = true
                binding.layoutChatBubble.isLongClickable = true
                binding.layoutChatBubble.setOnClickListener {
                    onTransactionMenuClick(transaction, binding.layoutChatBubble)
                }
                binding.layoutChatBubble.setOnLongClickListener {
                    onTransactionMenuClick(transaction, binding.layoutChatBubble)
                    true
                }
            }

            // Bubble alignment
            binding.chatBubbleContainer.gravity =
                if (isReceived) Gravity.START else Gravity.END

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
