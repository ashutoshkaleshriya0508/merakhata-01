
package com.book.mykhata.presentation.ui.bottomsheet

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.databinding.BottomSheetAddTransactionBinding
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import java.math.BigDecimal
import java.math.RoundingMode

@AndroidEntryPoint
class AddTransactionBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetAddTransactionBinding? = null
    private val binding get() = _binding!!

    private val transactionViewModel: TransactionViewModel by viewModels()

    private var personId: String = ""
    private var transactionType: String = "GIVEN"

    companion object {
        private const val ARG_PERSON_ID = "person_id"
        private const val ARG_TRANSACTION_TYPE = "transaction_type"

        fun newInstance(
            personId: String,
            transactionType: String
        ): AddTransactionBottomSheet {
            return AddTransactionBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_PERSON_ID, personId)
                    putString(ARG_TRANSACTION_TYPE, transactionType)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        personId = requireArguments().getString(ARG_PERSON_ID).orEmpty()
        transactionType = requireArguments()
            .getString(ARG_TRANSACTION_TYPE, "GIVEN") ?: "GIVEN"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetAddTransactionBinding.inflate(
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

        bottomSheetDialog.window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTransactionType()

        binding.btnSaveTransaction.setOnClickListener {
            saveTransaction()
        }
    }

    private fun setupTransactionType() {
        val isGiven = transactionType == "GIVEN"

        binding.tvTransactionTitle.text = getString(
            if (isGiven) R.string.to_receive else R.string.to_pay
        )

        val buttonColor = ContextCompat.getColor(
            requireContext(),
            if (isGiven) R.color.receive else R.color.pay
        )

        binding.btnSaveTransaction.backgroundTintList =
            ColorStateList.valueOf(buttonColor)

        binding.btnSaveTransaction.text = getString(
            if (isGiven) R.string.save_to_receive else R.string.save_to_pay
        )
    }

    private fun saveTransaction() {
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
        } catch (e: Exception) {
            null
        }

        if (amountPaise == null || amountPaise <= 0L) {
            binding.etTransactionAmount.error = getString(R.string.error_invalid_amount)
            binding.etTransactionAmount.requestFocus()
            return
        }

        val transaction = TransactionEntity(
            personId = personId,
            amountPaise = amountPaise,
            type = transactionType,
            note = note.ifBlank { null }
        )

        transactionViewModel.addTransaction(transaction)

        Toast.makeText(
            requireContext(),
            getString(R.string.toast_transaction_added),
            Toast.LENGTH_SHORT
        ).show()

        dismiss()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}