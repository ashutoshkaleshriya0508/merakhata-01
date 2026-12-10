package com.book.mykhata.presentation.ui.bottomsheet

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.databinding.BottomSheetStatementOptionsBinding
import com.book.mykhata.domain.usecase.transaction.BuildPersonStatementUseCase
import com.book.mykhata.presentation.pdf.PersonStatementPdfGenerator
import com.book.mykhata.presentation.pdf.PersonStatementPrintAdapter
import com.book.mykhata.presentation.viewmodel.PersonViewModel
import com.book.mykhata.presentation.viewmodel.TransactionViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class StatementOptionsBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetStatementOptionsBinding? = null
    private val binding get() = _binding!!

    private val personViewModel: PersonViewModel by activityViewModels()
    private val transactionViewModel: TransactionViewModel by activityViewModels()

    @Inject
    lateinit var pdfGenerator: PersonStatementPdfGenerator

    private var personId: String = ""
    private var currentPerson: PersonEntity? = null
    private var activeTransactions: List<TransactionEntity> = emptyList()

    private var startDateMillis: Long = System.currentTimeMillis()
    private var endDateMillis: Long = System.currentTimeMillis()

    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    companion object {
        private const val ARG_PERSON_ID = "person_id"

        fun newInstance(personId: String): StatementOptionsBottomSheet {
            return StatementOptionsBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_PERSON_ID, personId)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        personId = requireArguments().getString(ARG_PERSON_ID).orEmpty()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetStatementOptionsBinding.inflate(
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

        bottomSheetDialog.window?.navigationBarColor = ContextCompat.getColor(
            requireContext(),
            R.color.background
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setActionsEnabled(false)
        loadStatementContext()

        binding.layoutStartDate.setOnClickListener {
            showDatePicker(isStartDate = true)
        }

        binding.layoutEndDate.setOnClickListener {
            showDatePicker(isStartDate = false)
        }

        binding.btnPrintSavePdf.setOnClickListener {
            printOrSavePdf()
        }

        binding.btnSharePdf.setOnClickListener {
            sharePdf()
        }
    }

    private fun loadStatementContext() {
        viewLifecycleOwner.lifecycleScope.launch {
            val person = personViewModel.getPersonById(personId)
            if (person == null) {
                dismiss()
                return@launch
            }

            val transactions = transactionViewModel
                .getActiveTransactionsByPersonOnce(personId)

            val now = System.currentTimeMillis()
            val earliestTx = transactions.minOfOrNull { it.transactionDate }
            val latestTx = transactions.maxOfOrNull { it.transactionDate }

            currentPerson = person
            activeTransactions = transactions

            startDateMillis = BuildPersonStatementUseCase.startOfDay(
                earliestTx ?: person.createdAt
            )
            endDateMillis = BuildPersonStatementUseCase.endOfDay(
                maxOf(latestTx ?: now, startDateMillis)
            )

            val phoneLabel = person.phone?.takeIf { it.isNotBlank() }
                ?: getString(R.string.no_phone_number)
            binding.tvStatementPersonInfo.text = "${person.name} • $phoneLabel"

            updateDateLabels()
            setActionsEnabled(true)
        }
    }

    private fun showDatePicker(isStartDate: Boolean) {
        val currentMillis = if (isStartDate) startDateMillis else endDateMillis
        val calendar = Calendar.getInstance().apply {
            timeInMillis = currentMillis
        }

        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }.timeInMillis

                if (isStartDate) {
                    val newStart = BuildPersonStatementUseCase.startOfDay(picked)
                    if (newStart > endDateMillis) {
                        Toast.makeText(
                            requireContext(),
                            getString(R.string.statement_error_date_range),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@DatePickerDialog
                    }
                    startDateMillis = newStart
                } else {
                    val newEnd = BuildPersonStatementUseCase.endOfDay(picked)
                    if (newEnd < startDateMillis) {
                        Toast.makeText(
                            requireContext(),
                            getString(R.string.statement_error_date_range),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@DatePickerDialog
                    }
                    endDateMillis = newEnd
                }

                updateDateLabels()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateLabels() {
        binding.tvStartDateValue.text = displayDateFormat.format(Date(startDateMillis))
        binding.tvEndDateValue.text = displayDateFormat.format(Date(endDateMillis))
    }

    private fun printOrSavePdf() {
        val person = currentPerson ?: return
        val statement = transactionViewModel.buildPersonStatement(
            person = person,
            transactions = activeTransactions,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis
        )

        val printManager = requireContext().getSystemService(PrintManager::class.java)
        val safeName = person.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "statement" }
        val jobName = "MyKhata_${safeName}_Statement"

        val adapter = PersonStatementPrintAdapter(
            statement = statement,
            pdfGenerator = pdfGenerator,
            documentFileName = "$jobName.pdf"
        )

        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()

        printManager.print(jobName, adapter, attributes)
        dismiss()
    }

    private fun sharePdf() {
        val person = currentPerson ?: return
        val statement = transactionViewModel.buildPersonStatement(
            person = person,
            transactions = activeTransactions,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis
        )

        setActionsEnabled(false)

        viewLifecycleOwner.lifecycleScope.launch {
            val file = try {
                withContext(Dispatchers.IO) {
                    pdfGenerator.writeToCacheFile(statement)
                }
            } catch (e: IOException) {
                null
            }

            if (!isAdded) return@launch

            if (file == null) {
                setActionsEnabled(true)
                Toast.makeText(
                    requireContext(),
                    getString(R.string.statement_error_generate),
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${person.name} - ${getString(R.string.pdf_statement_title)}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(
                Intent.createChooser(
                    shareIntent,
                    getString(R.string.statement_share_chooser)
                )
            )
            dismiss()
        }
    }

    private fun setActionsEnabled(enabled: Boolean) {
        if (_binding == null) return
        binding.btnPrintSavePdf.isEnabled = enabled
        binding.btnSharePdf.isEnabled = enabled
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
