package com.book.mykhata.presentation.ui.bottomsheet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.databinding.BottomSheetEditPersonBinding
import com.book.mykhata.presentation.viewmodel.PersonViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class EditPersonBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetEditPersonBinding? = null
    private val binding get() = _binding!!

    private val personViewModel: PersonViewModel by viewModels()

    private var personId: String = ""
    private var currentPerson: PersonEntity? = null

    companion object {
        private const val ARG_PERSON_ID = "person_id"

        fun newInstance(personId: String): EditPersonBottomSheet {
            return EditPersonBottomSheet().apply {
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
        _binding = BottomSheetEditPersonBinding.inflate(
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

        loadPersonDetails()

        binding.btnUpdatePerson.setOnClickListener {
            updatePerson()
        }
    }

    private fun loadPersonDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            val person = personViewModel.getPersonById(personId)
            if (person == null) {
                dismiss()
                return@launch
            }

            currentPerson = person
            binding.etPersonName.setText(person.name)
            binding.etPersonPhone.setText(person.phone.orEmpty())
            binding.etPersonName.setSelection(person.name.length)
        }
    }

    private fun updatePerson() {
        val person = currentPerson ?: return
        val name = binding.etPersonName.text.toString().trim()
        val phone = binding.etPersonPhone.text.toString().trim()

        if (name.isBlank()) {
            binding.etPersonName.error = getString(R.string.error_enter_person_name)
            binding.etPersonName.requestFocus()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            if (phone.isNotBlank() &&
                phone != person.phone &&
                personViewModel.isPhoneNumberExists(phone)
            ) {
                binding.etPersonPhone.error = getString(R.string.error_phone_already_exists)
                binding.etPersonPhone.requestFocus()
                Toast.makeText(
                    requireContext(),
                    getString(R.string.toast_person_already_exists),
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            personViewModel.updatePerson(
                person.copy(
                    name = name,
                    phone = phone.ifBlank { null },
                    updatedAt = System.currentTimeMillis()
                )
            )

            Toast.makeText(
                requireContext(),
                getString(R.string.toast_person_updated),
                Toast.LENGTH_SHORT
            ).show()

            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
