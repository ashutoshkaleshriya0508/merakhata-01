package com.book.mykhata.presentation.ui.bottomsheet

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.databinding.BottomSheetEditTransactionBinding
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

@AndroidEntryPoint
class EditTransactionBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetEditTransactionBinding? = null
    private val binding get() = _binding!!

    private val transactionViewModel: TransactionViewModel by activityViewModels()

    private var transactionId: String = ""
    private var currentTransaction: TransactionEntity? = null
    private var selectedType: String = "GIVEN"

    companion object {
        private const val ARG_TRANSACTION_ID = "transaction_id"

        fun newInstance(transactionId: String): EditTransactionBottomSheet {
            return EditTransactionBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_TRANSACTION_ID, transactionId)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        transactionId = requireArguments().getString(ARG_TRANSACTION_ID).orEmpty()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetEditTransactionBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onStart() {
        super.onStart()

        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return
        val bottomSheet = bottomSheetDialog.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet
        ) ?: return

        bottomSheet.setBackgroundResource(R.drawable.bg_bottom_sheet)

        bottomSheetDialog.behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }

        bottomSheetDialog.window?.apply {
            navigationBarColor = ContextCompat.getColor(
                requireContext(),
                R.color.background
            )
            setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTypeToggle()
        loadTransactionDetails()

        binding.btnUpdateTransaction.setOnClickListener {
            updateTransaction()
        }
    }

    private fun setupTypeToggle() {
        binding.btnTypeReceived.setOnClickListener {
            selectedType = "RECEIVED"
            updateTypeSelectionUi()
        }

        binding.btnTypeGiven.setOnClickListener {
            selectedType = "GIVEN"
            updateTypeSelectionUi()
        }
    }

    private fun loadTransactionDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            val transaction = transactionViewModel.getTransactionById(transactionId)
            if (transaction == null) {
                dismiss()
                return@launch
            }

            currentTransaction = transaction
            selectedType = transaction.type
            updateTypeSelectionUi()

            val formattedAmount = formatEditableAmount(transaction.amountPaise)
            binding.etTransactionAmount.setText(formattedAmount)
            binding.etTransactionAmount.setSelection(formattedAmount.length)
            binding.etTransactionNote.setText(transaction.note.orEmpty())
        }
    }

    private fun updateTypeSelectionUi() {
        val isReceived = selectedType == "RECEIVED"

        val receiveColor = ContextCompat.getColor(requireContext(), R.color.receive)
        val payColor = ContextCompat.getColor(requireContext(), R.color.pay)
        val unselectedBg = ContextCompat.getColor(requireContext(), R.color.secondary)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.text_white)
        val primaryTextColor = ContextCompat.getColor(requireContext(), R.color.text_primary)

        binding.btnTypeReceived.backgroundTintList = ColorStateList.valueOf(
            if (isReceived) receiveColor else unselectedBg
        )
        binding.btnTypeReceived.setTextColor(
            if (isReceived) whiteColor else primaryTextColor
        )

        binding.btnTypeGiven.backgroundTintList = ColorStateList.valueOf(
            if (!isReceived) payColor else unselectedBg
        )
        binding.btnTypeGiven.setTextColor(
            if (!isReceived) whiteColor else primaryTextColor
        )

        binding.btnUpdateTransaction.backgroundTintList = ColorStateList.valueOf(
            if (isReceived) receiveColor else payColor
        )
    }

    private fun updateTransaction() {
        val transaction = currentTransaction ?: return

        val amountText = binding.etTransactionAmount.text
            .toString()
            .trim()
            .replace(",", "")

        val note = binding.etTransactionNote.text
            .toString()
            .trim()

        if (amountText.isBlank()) {
            binding.etTransactionAmount.error = getString(R.string.error_enter_amount)
            binding.etTransactionAmount.requestFocus()
            return
        }

        val amountPaise = try {
            BigDecimal(amountText)
                .setScale(2, RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
                .longValueExact()
        } catch (e: NumberFormatException) {
            null
        } catch (e: ArithmeticException) {
            null
        }

        if (amountPaise == null || amountPaise <= 0L) {
            binding.etTransactionAmount.error = getString(R.string.error_invalid_amount)
            binding.etTransactionAmount.requestFocus()
            return
        }

        transactionViewModel.updateTransaction(
            transaction.copy(
                amountPaise = amountPaise,
                type = selectedType,
                note = note.ifBlank { null },
                updatedAt = System.currentTimeMillis()
            )
        )

        Toast.makeText(
            requireContext(),
            getString(R.string.toast_transaction_updated),
            Toast.LENGTH_SHORT
        ).show()

        dismiss()
    }

    private fun formatEditableAmount(amountPaise: Long): String {
        return if (amountPaise % 100L == 0L) {
            (amountPaise / 100L).toString()
        } else {
            BigDecimal.valueOf(amountPaise, 2).toPlainString()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
