
package com.book.mykhata.presentation.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.databinding.FragmentTransactionsBinding
import com.book.mykhata.presentation.ui.activity.PersonChatActivity
import com.book.mykhata.presentation.ui.adapters.PersonAdapter
import com.book.mykhata.presentation.ui.adapters.PersonListItem
import com.book.mykhata.presentation.viewmodel.PersonViewModel
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@AndroidEntryPoint
class PersonListFragment : Fragment() {

    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!

    private val personViewModel: PersonViewModel by viewModels()
    private val transactionViewModel: TransactionViewModel by viewModels()

    private lateinit var personAdapter: PersonAdapter

    private var allPersonItems = listOf<PersonListItem>()
    private var searchQuery = ""
    private var selectedFilter = FilterType.ALL

    private enum class FilterType {
        ALL, RECEIVE, PAY, SETTLED
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionsBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearch()
        setupFilters()
        observeData()
    }

    private fun setupRecyclerView() {
        personAdapter = PersonAdapter { personId ->

            val intent = Intent(
                requireContext(),
                PersonChatActivity::class.java
            )

            intent.putExtra(
                PersonChatActivity.EXTRA_PERSON_ID,
                personId
            )

            startActivity(intent)
        }

        val initialBottomPadding = binding.rvPersons.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.rvPersons) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                initialBottomPadding + insets.bottom
            )
            windowInsets
        }

        binding.rvPersons.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = personAdapter
            setHasFixedSize(true)
        }
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                combine(
                    personViewModel.persons,
                    transactionViewModel.allTransactions
                ) { persons, transactions ->

                    createPersonList(persons, transactions)

                }.collect { items ->

                    allPersonItems = items
                    applySearchAndFilter()
                }
            }
        }
    }

    private fun createPersonList(
        persons: List<PersonEntity>,
        transactions: List<TransactionEntity>
    ): List<PersonListItem> {

        return persons
            .map { person ->

                val personTransactions = transactions
                    .filter { it.personId == person.id }
                    .sortedByDescending { maxOf(it.transactionDate, it.createdAt) }

                val totalGiven = personTransactions
                    .filter { it.type == "GIVEN" }
                    .sumOf { it.amountPaise }

                val totalReceived = personTransactions
                    .filter { it.type == "RECEIVED" }
                    .sumOf { it.amountPaise }

                val balancePaise = totalGiven - totalReceived

                val latestTransaction = personTransactions.firstOrNull()

                val lastTransactionText = when (latestTransaction?.type) {
                    "GIVEN" -> getString(
                        R.string.last_transaction_given,
                        formatAmount(latestTransaction.amountPaise)
                    )
                    "RECEIVED" -> getString(
                        R.string.last_transaction_received,
                        formatAmount(latestTransaction.amountPaise)
                    )
                    else -> getString(R.string.no_transactions_yet)
                }

                val balanceStatus = when {
                    balancePaise > 0 -> getString(R.string.status_will_get)
                    balancePaise < 0 -> getString(R.string.status_have_to_pay)
                    else -> getString(R.string.settled)
                }

                val lastActivityAt = maxOf(
                    person.createdAt,
                    latestTransaction?.transactionDate ?: 0L,
                    latestTransaction?.createdAt ?: 0L
                )

                lastActivityAt to PersonListItem(
                    personId = person.id,
                    name = person.name,
                    lastTransaction = lastTransactionText,
                    balance = formatAmount(kotlin.math.abs(balancePaise)),
                    balanceStatus = balanceStatus,
                    date = latestTransaction?.let {
                        formatDate(it.transactionDate)
                    } ?: "",
                    isToReceive = balancePaise > 0
                )
            }
            .sortedByDescending { (lastActivityAt, _) -> lastActivityAt }
            .map { (_, item) -> item }
    }

    private fun setupSearch() {
        binding.btnClearSearch.visibility =
            if (binding.etSearchPerson.text.isNullOrEmpty()) View.GONE else View.VISIBLE

        binding.btnClearSearch.setOnClickListener {
            binding.etSearchPerson.text?.clear()
        }

        binding.etSearchPerson.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) = Unit

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                val rawText = s?.toString().orEmpty()
                binding.btnClearSearch.visibility =
                    if (rawText.isEmpty()) View.GONE else View.VISIBLE
                searchQuery = rawText.trim()
                applySearchAndFilter()
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun setupFilters() {

        binding.tvFilterAll.setOnClickListener {
            selectFilter(FilterType.ALL)
        }

        binding.tvFilterReceive.setOnClickListener {
            selectFilter(FilterType.RECEIVE)
        }

        binding.tvFilterPay.setOnClickListener {
            selectFilter(FilterType.PAY)
        }

        binding.tvFilterSettled.setOnClickListener {
            selectFilter(FilterType.SETTLED)
        }
    }

    private fun selectFilter(filter: FilterType) {
        selectedFilter = filter

        val filterViews = mapOf(
            FilterType.ALL to binding.tvFilterAll,
            FilterType.RECEIVE to binding.tvFilterReceive,
            FilterType.PAY to binding.tvFilterPay,
            FilterType.SETTLED to binding.tvFilterSettled
        )

        filterViews.forEach { (type, textView) ->
            updateFilterAppearance(
                textView,
                type == selectedFilter
            )
        }

        applySearchAndFilter()
    }

    private fun updateFilterAppearance(
        textView: TextView,
        selected: Boolean
    ) {
        textView.setBackgroundResource(
            if (selected) {
                R.drawable.bg_filter_selected
            } else {
                R.drawable.bg_filter_unselected
            }
        )

        textView.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.text_white
                else R.color.text_secondary
            )
        )
    }

    private fun applySearchAndFilter() {

        val filteredList = allPersonItems.filter { person ->

            val matchesSearch = person.name.contains(
                searchQuery,
                ignoreCase = true
            )

            val matchesFilter = when (selectedFilter) {
                FilterType.ALL -> true
                FilterType.RECEIVE -> person.balanceStatus == getString(R.string.status_will_get)
                FilterType.PAY -> person.balanceStatus == getString(R.string.status_have_to_pay)
                FilterType.SETTLED -> person.balanceStatus == getString(R.string.settled)
            }

            matchesSearch && matchesFilter
        }

        val wasAtTop = !binding.rvPersons.canScrollVertically(-1)
        personAdapter.submitList(filteredList) {
            if (wasAtTop && _binding != null && filteredList.isNotEmpty()) {
                binding.rvPersons.scrollToPosition(0)
            }
        }

        val showEmptyState =
            filteredList.isEmpty() && (searchQuery.isNotBlank() || allPersonItems.isNotEmpty())

        binding.tvNoCustomerFound.visibility = if (showEmptyState) View.VISIBLE else View.GONE
        binding.rvPersons.visibility = if (showEmptyState) View.GONE else View.VISIBLE
    }

    private fun formatAmount(amountPaise: Long): String {
        val amount = amountPaise / 100.0
        return DecimalFormat("₹#,##,##0.00").format(amount)
    }

    private fun formatDate(timestamp: Long): String {

        val transactionDate = Calendar.getInstance().apply {
            timeInMillis = timestamp
        }

        val today = Calendar.getInstance()

        val yesterday = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }

        return when {
            isSameDay(transactionDate, today) -> getString(R.string.date_today)
            isSameDay(transactionDate, yesterday) -> getString(R.string.date_yesterday)
            else -> SimpleDateFormat(
                "dd MMM yyyy",
                Locale.getDefault()
            ).format(Date(timestamp))
        }
    }

    private fun isSameDay(first: Calendar, second: Calendar): Boolean {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
                first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
