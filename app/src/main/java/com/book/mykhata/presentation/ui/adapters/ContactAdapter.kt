package com.book.mykhata.presentation.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.book.mykhata.databinding.ItemContactBinding

data class ContactItem(
    val id: Long,
    val name: String,
    val phone: String
)

class ContactAdapter(
    private val onContactClick: (ContactItem) -> Unit
) : androidx.recyclerview.widget.ListAdapter<ContactItem, ContactAdapter.ContactViewHolder>(DiffCallback) {

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<ContactItem>() {
            override fun areItemsTheSame(
                oldItem: ContactItem,
                newItem: ContactItem
            ): Boolean = oldItem.id == newItem.id

            override fun areContentsTheSame(
                oldItem: ContactItem,
                newItem: ContactItem
            ): Boolean = oldItem == newItem
        }
    }

    inner class ContactViewHolder(
        private val binding: ItemContactBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(contact: ContactItem) {
            binding.tvContactName.text = contact.name
            binding.tvContactPhone.text = contact.phone
            binding.tvContactInitial.text =
                contact.name.firstOrNull()?.uppercase() ?: "?"

            binding.root.setOnClickListener {
                onContactClick(contact)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ContactViewHolder {
        val binding = ItemContactBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ContactViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ContactViewHolder,
        position: Int
    ) {
        holder.bind(getItem(position))
    }
}
