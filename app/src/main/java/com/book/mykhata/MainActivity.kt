package com.book.mykhata

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.book.mykhata.databinding.ActivityMainBinding
import com.book.mykhata.presentation.ui.bottomsheet.AddPersonBottomSheet
import com.book.mykhata.presentation.ui.fragments.PersonListFragment
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val transactionViewModel: TransactionViewModel by viewModels()

    private val currencyFormat: NumberFormat =
        NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Load Person List Fragment
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(
                    R.id.transactionsContainer,
                    PersonListFragment()
                )
                .commit()
        }

        // Add Person
        binding.btnAddPerson.setOnClickListener {
            AddPersonBottomSheet().show(
                supportFragmentManager,
                "AddPersonBottomSheet"
            )
        }

        observeTransactions()
    }

    private fun observeTransactions() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                transactionViewModel.allTransactions.collect { transactions ->

                    // GIVEN = To Receive
                    val totalReceive = transactions
                        .filter { it.type == "GIVEN" }
                        .sumOf { it.amountPaise }

                    // RECEIVED = To Pay
                    val totalPay = transactions
                        .filter { it.type == "RECEIVED" }
                        .sumOf { it.amountPaise }

                    // Net Balance = Receive - Pay
                    val netBalance = totalReceive - totalPay

                    binding.balanceLayout.tvToReceive.text =
                        formatAmount(totalReceive)

                    binding.balanceLayout.tvToPay.text =
                        formatAmount(totalPay)

                    val formattedNetAmount = formatAmount(abs(netBalance))

                    binding.balanceLayout.tvNetBalance.text = when {
                        netBalance > 0L -> "+ $formattedNetAmount"
                        netBalance < 0L -> "- $formattedNetAmount"
                        else -> formattedNetAmount
                    }

                    val netBalanceColor = ContextCompat.getColor(
                        this@MainActivity,
                        when {
                            netBalance > 0L -> R.color.receive
                            netBalance < 0L -> R.color.pay
                            else -> R.color.text_primary
                        }
                    )
                    binding.balanceLayout.tvNetBalance.setTextColor(netBalanceColor)
                }
            }
        }
    }

    private fun formatAmount(amountPaise: Long): String {
        return currencyFormat.format(amountPaise / 100.0)
    }
}
