package com.book.mykhata.presentation.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.book.mykhata.R
import com.book.mykhata.databinding.ItemPersonBinding

class PersonAdapter(
    private val onPersonClick: (String) -> Unit
) : androidx.recyclerview.widget.ListAdapter<PersonListItem, PersonAdapter.PersonViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PersonViewHolder {
        val binding = ItemPersonBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PersonViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: PersonViewHolder,
        position: Int
    ) {
        holder.bind(getItem(position))
    }

    inner class PersonViewHolder(
        private val binding: ItemPersonBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PersonListItem) = with(binding) {

            tvPersonInitial.text = item.name
                .firstOrNull()
                ?.uppercaseChar()
                ?.toString() ?: "?"

            tvPersonName.text = item.name
            tvLastTransaction.text = item.lastTransaction
            tvPersonBalance.text = item.balance
            tvBalanceStatus.text = item.balanceStatus
            tvTransactionDate.text = item.date

            val colorRes = when (item.balanceStatus) {
                root.context.getString(R.string.status_will_get) -> R.color.receive
                root.context.getString(R.string.status_have_to_pay) -> R.color.pay
                else -> R.color.text_secondary
            }

            val color = ContextCompat.getColor(root.context, colorRes)

            tvPersonBalance.setTextColor(color)
            tvBalanceStatus.setTextColor(color)

            root.setOnClickListener {
                onPersonClick(item.personId)
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<PersonListItem>() {

            override fun areItemsTheSame(
                oldItem: PersonListItem,
                newItem: PersonListItem
            ): Boolean {
                return oldItem.personId == newItem.personId
            }

            override fun areContentsTheSame(
                oldItem: PersonListItem,
                newItem: PersonListItem
            ): Boolean {
                return oldItem == newItem
            }
        }
    }
}

data class PersonListItem(
    val personId: String,
    val name: String,
    val lastTransaction: String,
    val balance: String,
    val balanceStatus: String,
    val date: String,
    val isToReceive: Boolean
)
