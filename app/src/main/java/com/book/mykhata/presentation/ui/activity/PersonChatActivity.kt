package com.book.mykhata.presentation.ui.activity

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.book.mykhata.R
import com.book.mykhata.databinding.ActivityPersonChatBinding
import com.book.mykhata.presentation.ui.adapters.ChatTransactionAdapter
import com.book.mykhata.presentation.ui.bottomsheet.AddTransactionBottomSheet
import com.book.mykhata.presentation.viewmodel.PersonViewModel
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import kotlin.math.abs

@AndroidEntryPoint
class PersonChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPersonChatBinding

    private val personViewModel: PersonViewModel by viewModels()
    private val transactionViewModel: TransactionViewModel by viewModels()

    private lateinit var chatAdapter: ChatTransactionAdapter

    private var personId: String = ""

    companion object {
        const val EXTRA_PERSON_ID = "PERSON_ID"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPersonChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        personId = intent.getStringExtra(EXTRA_PERSON_ID).orEmpty()

        if (personId.isBlank()) {
            finish()
            return
        }

        setupToolbar()
        setupRecyclerView()
        setupTransactionButtons()
        observePerson()
        observeTransactions()
        observeBalance()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatTransactionAdapter()

        binding.rvChatTransactions.apply {
            layoutManager = LinearLayoutManager(this@PersonChatActivity)
            adapter = chatAdapter
            setHasFixedSize(true)
        }
    }

    private fun setupTransactionButtons() {
        binding.btnToReceive.setOnClickListener {
            openTransactionBottomSheet("GIVEN")
        }

        binding.btnToPay.setOnClickListener {
            openTransactionBottomSheet("RECEIVED")
        }
    }

    private fun openTransactionBottomSheet(type: String) {
        AddTransactionBottomSheet
            .newInstance(personId, type)
            .show(supportFragmentManager, "AddTransactionBottomSheet")
    }

    private fun observePerson() {
        lifecycleScope.launch {
            val person = personViewModel.getPersonById(personId)

            if (person == null) {
                finish()
                return@launch
            }

            binding.tvPersonName.text = person.name
            binding.tvPersonPhone.text =
                person.phone?.takeIf { it.isNotBlank() } ?: getString(R.string.no_phone_number)

            binding.tvPersonInitial.text =
                person.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        }
    }

    private fun observeTransactions() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                transactionViewModel
                    .getTransactionsByPerson(personId)
                    .collect { transactions ->

                        chatAdapter.submitList(transactions)

                        if (transactions.isNotEmpty()) {
                            binding.rvChatTransactions.post {
                                binding.rvChatTransactions.scrollToPosition(
                                    chatAdapter.itemCount - 1
                                )
                            }
                        }
                    }
            }
        }
    }

    private fun observeBalance() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                transactionViewModel
                    .getPersonBalance(personId)
                    .collect { balance ->

                        val balancePaise =
                            balance.totalGivenPaise -
                                    balance.totalReceivedPaise

                        binding.tvChatBalance.text =
                            formatAmount(abs(balancePaise))

                        binding.tvChatBalanceStatus.text = when {
                            balancePaise > 0L -> getString(R.string.to_receive)
                            balancePaise < 0L -> getString(R.string.to_pay)
                            else -> getString(R.string.settled)
                        }
                    }
            }
        }
    }

    private fun formatAmount(amountPaise: Long): String {
        return DecimalFormat("₹#,##,##0.00")
            .format(amountPaise / 100.0)
    }
}
