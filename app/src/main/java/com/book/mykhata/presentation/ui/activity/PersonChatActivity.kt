package com.book.mykhata.presentation.ui.activity

import android.content.Intent
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.book.mykhata.MainActivity
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.databinding.ActivityPersonChatBinding
import com.book.mykhata.presentation.ui.adapters.ChatTransactionAdapter
import com.book.mykhata.presentation.ui.bottomsheet.AddTransactionBottomSheet
import com.book.mykhata.presentation.ui.bottomsheet.EditPersonBottomSheet
import com.book.mykhata.presentation.ui.bottomsheet.EditTransactionBottomSheet
import com.book.mykhata.presentation.ui.bottomsheet.StatementOptionsBottomSheet
import com.book.mykhata.presentation.viewmodel.PersonViewModel
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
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
    private var currentPerson: PersonEntity? = null
    private var isDeletingPerson: Boolean = false
    private var previousTransactionCount: Int = 0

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

        applyWindowInsets()
        setupToolbar()
        setupRecyclerView()
        setupTransactionButtons()
        observePerson()
        observeTransactions()
        observeBalance()
    }

    private fun applyWindowInsets() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        val headerInitialTop = binding.headerLayout.paddingTop
        val bottomInitialBottom = binding.bottomActionsLayout.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(insets.left, 0, insets.right, 0)
            binding.headerLayout.setPadding(
                binding.headerLayout.paddingLeft,
                headerInitialTop + insets.top,
                binding.headerLayout.paddingRight,
                binding.headerLayout.paddingBottom
            )
            binding.bottomActionsLayout.setPadding(
                binding.bottomActionsLayout.paddingLeft,
                binding.bottomActionsLayout.paddingTop,
                binding.bottomActionsLayout.paddingRight,
                bottomInitialBottom + insets.bottom
            )
            windowInsets
        }
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            navigateBackToMain()
        }

        binding.btnMoreOptions.setOnClickListener {
            showMoreOptionsMenu()
        }
    }

    private fun navigateBackToMain() {
        if (isTaskRoot) {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
        }
        finish()
    }

    private fun showMoreOptionsMenu() {
        val themedContext = ContextThemeWrapper(this, R.style.ThemeOverlay_MyKhata_PopupMenu)
        val popupMenu = PopupMenu(themedContext, binding.btnMoreOptions)
        popupMenu.menuInflater.inflate(R.menu.menu_person_chat, popupMenu.menu)
        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_print_pdf -> {
                    StatementOptionsBottomSheet
                        .newInstance(personId)
                        .show(supportFragmentManager, "StatementOptionsBottomSheet")
                    true
                }
                R.id.action_update_person -> {
                    EditPersonBottomSheet
                        .newInstance(personId)
                        .show(supportFragmentManager, "EditPersonBottomSheet")
                    true
                }
                R.id.action_delete_person -> {
                    showDeleteConfirmationDialog()
                    true
                }
                else -> false
            }
        }
        popupMenu.show()
    }

    private fun showDeleteConfirmationDialog() {
        val personName = currentPerson?.name ?: return

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_person_title)
            .setMessage(getString(R.string.delete_person_message, personName))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.menu_delete_person) { _, _ ->
                isDeletingPerson = true
                personViewModel.deletePerson(personId)
            }
            .show()
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatTransactionAdapter { transaction, anchorView ->
            showTransactionOptionsMenu(transaction, anchorView)
        }

        binding.rvChatTransactions.apply {
            layoutManager = LinearLayoutManager(this@PersonChatActivity)
            adapter = chatAdapter
            setHasFixedSize(true)
        }
    }

    private fun showTransactionOptionsMenu(
        transaction: TransactionEntity,
        anchorView: View
    ) {
        if (transaction.isDeleted) return

        val themedContext = ContextThemeWrapper(this, R.style.ThemeOverlay_MyKhata_PopupMenu)
        val popupMenu = PopupMenu(themedContext, anchorView)
        popupMenu.menuInflater.inflate(R.menu.menu_transaction_item, popupMenu.menu)
        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_update_transaction -> {
                    EditTransactionBottomSheet
                        .newInstance(transaction.id)
                        .show(supportFragmentManager, "EditTransactionBottomSheet")
                    true
                }
                R.id.action_delete_transaction -> {
                    showDeleteTransactionConfirmationDialog(transaction)
                    true
                }
                else -> false
            }
        }
        popupMenu.show()
    }

    private fun showDeleteTransactionConfirmationDialog(transaction: TransactionEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_transaction_title)
            .setMessage(R.string.delete_transaction_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.menu_delete_transaction) { _, _ ->
                transactionViewModel.deleteTransaction(transaction.id)
                Toast.makeText(
                    this,
                    getString(R.string.toast_transaction_deleted),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .show()
    }

    private fun setupTransactionButtons() {
        binding.btnToReceive.setOnClickListener {
            openTransactionBottomSheet("RECEIVED")
        }

        binding.btnToPay.setOnClickListener {
            openTransactionBottomSheet("GIVEN")
        }
    }

    private fun openTransactionBottomSheet(type: String) {
        AddTransactionBottomSheet
            .newInstance(personId, type)
            .show(supportFragmentManager, "AddTransactionBottomSheet")
    }

    private fun observePerson() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                personViewModel
                    .observePersonById(personId)
                    .collect { person ->
                        if (person == null) {
                            if (isDeletingPerson) {
                                Toast.makeText(
                                    this@PersonChatActivity,
                                    getString(R.string.toast_person_deleted),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            finish()
                            return@collect
                        }

                        currentPerson = person
                        binding.tvPersonName.text = person.name
                        binding.tvPersonPhone.text =
                            person.phone?.takeIf { it.isNotBlank() }
                                ?: getString(R.string.no_phone_number)

                        binding.tvPersonInitial.text =
                            person.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                    }
            }
        }
    }

    private fun observeTransactions() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                transactionViewModel
                    .getPersonTransactionHistory(personId)
                    .collect { transactions ->
                        val shouldScrollToBottom = transactions.size > previousTransactionCount
                        previousTransactionCount = transactions.size

                        chatAdapter.submitList(transactions) {
                            if (shouldScrollToBottom && transactions.isNotEmpty()) {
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
                combine(
                    personViewModel.observePersonById(personId),
                    transactionViewModel.getPersonBalance(personId)
                ) { person, balance ->
                    person to balance
                }.collect { (person, balance) ->
                    val balancePaise =
                        balance.totalGivenPaise -
                                balance.totalReceivedPaise

                    val formattedBalance = formatAmount(abs(balancePaise))

                    binding.tvChatBalance.text = when {
                        balancePaise > 0L -> "+ $formattedBalance"
                        balancePaise < 0L -> "- $formattedBalance"
                        else -> formattedBalance
                    }

                    val balanceColor = ContextCompat.getColor(
                        this@PersonChatActivity,
                        when {
                            balancePaise > 0L -> R.color.receive
                            balancePaise < 0L -> R.color.pay
                            else -> R.color.text_primary
                        }
                    )
                    binding.tvChatBalance.setTextColor(balanceColor)

                    val personName = person?.name.orEmpty()
                    binding.tvChatBalanceStatus.text = when {
                        balancePaise > 0L -> getString(R.string.chat_balance_to_receive, personName)
                        balancePaise < 0L -> getString(R.string.chat_balance_to_pay, personName)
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
