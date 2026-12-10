package com.book.mykhata

import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.book.mykhata.databinding.ActivityMainBinding
import com.book.mykhata.presentation.ui.bottomsheet.AddPersonBottomSheet
import com.book.mykhata.presentation.ui.fragments.PersonListFragment
import com.book.mykhata.presentation.viewmodel.PersonViewModel
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val personViewModel: PersonViewModel by viewModels()
    private val transactionViewModel: TransactionViewModel by viewModels()

    private val currencyFormat: NumberFormat =
        NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyWindowInsets()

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

    private fun applyWindowInsets() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        val initialLeft = binding.root.paddingLeft
        val initialTop = binding.root.paddingTop
        val initialRight = binding.root.paddingRight
        val buttonInitialBottomMargin =
            (binding.btnAddPerson.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(
                initialLeft + insets.left,
                initialTop + insets.top,
                initialRight + insets.right,
                0
            )
            binding.btnAddPerson.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = buttonInitialBottomMargin + insets.bottom
            }
            windowInsets
        }
    }

    private fun observeTransactions() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                combine(
                    personViewModel.persons,
                    transactionViewModel.allTransactions
                ) { persons, transactions ->

                    val activePersonIds = persons.mapTo(HashSet()) { it.id }
                    val activeTransactions = transactions.filter { it.personId in activePersonIds }

                    val totalYouGot = activeTransactions
                        .filter { it.type == "RECEIVED" }
                        .sumOf { it.amountPaise }

                    val totalYouGave = activeTransactions
                        .filter { it.type == "GIVEN" }
                        .sumOf { it.amountPaise }

                    val netBalance = totalYouGave - totalYouGot

                    Triple(totalYouGot, totalYouGave, netBalance)
                }.collect { (totalYouGot, totalYouGave, netBalance) ->

                    binding.balanceLayout.tvToReceive.text =
                        formatAmount(totalYouGot)

                    binding.balanceLayout.tvToPay.text =
                        formatAmount(totalYouGave)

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

                    binding.balanceLayout.tvNetBalanceStatus.text = when {
                        netBalance > 0L -> getString(R.string.net_balance_to_receive)
                        netBalance < 0L -> getString(R.string.net_balance_to_pay)
                        else -> getString(R.string.settled)
                    }
                }
            }
        }
    }

    private fun formatAmount(amountPaise: Long): String {
        return currencyFormat.format(amountPaise / 100.0)
    }
}
