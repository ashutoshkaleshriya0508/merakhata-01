
package com.book.mykhata.presentation.ui.bottomsheet

import android.Manifest
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.book.mykhata.R
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.databinding.BottomSheetAddPersonBinding
import com.book.mykhata.presentation.ui.adapters.ContactAdapter
import com.book.mykhata.presentation.ui.adapters.ContactItem
import com.book.mykhata.presentation.viewmodel.PersonViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AddPersonBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetAddPersonBinding? = null
    private val binding get() = _binding!!

    private val personViewModel: PersonViewModel by viewModels()

    private lateinit var contactAdapter: ContactAdapter

    private var allContacts = listOf<ContactItem>()

    private val requestContactsPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                loadContacts()
            } else {
                binding.tvNoContactFound.visibility = View.VISIBLE
                binding.tvNoContactFound.text =
                    "Contacts permission denied. You can add a person manually."
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = BottomSheetAddPersonBinding.inflate(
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

        val height = (620 * resources.displayMetrics.density).toInt()

        bottomSheet.layoutParams.height = height

        bottomSheet.setBackgroundResource(
            R.drawable.bg_bottom_sheet
        )

        bottomSheetDialog.behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
            peekHeight = height
            isDraggable = true
        }

        bottomSheet.requestLayout()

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

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        setupInitialVisibility()
        setupRecyclerView()
        setupSearch()
        setupButtons()
        checkContactsPermission()
    }

    private fun setupInitialVisibility() {

        binding.layoutContacts.visibility = View.VISIBLE
        binding.layoutPersonDetails.visibility = View.GONE

        binding.tvNoContactFound.visibility = View.GONE
    }

    private fun setupRecyclerView() {

        contactAdapter = ContactAdapter { contact ->
            selectContact(contact)
        }

        binding.rvContacts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = contactAdapter
        }
    }

    private fun setupSearch() {

        binding.etSearchContact.addTextChangedListener(
            object : TextWatcher {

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
                    filterContacts(s.toString())
                }

                override fun afterTextChanged(s: Editable?) = Unit
            }
        )
    }

    private fun setupButtons() {

        // Add Person manually
        binding.layoutAddPerson.setOnClickListener {

            val searchText =
                binding.etSearchContact.text.toString().trim()

            showPersonDetails(searchText, "")
        }

        // Save Person
        binding.btnSavePerson.setOnClickListener {
            savePerson()
        }
    }

    private fun checkContactsPermission() {

        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED -> {

                loadContacts()
            }

            else -> {
                requestContactsPermission.launch(
                    Manifest.permission.READ_CONTACTS
                )
            }
        }
    }

    private fun loadContacts() {

        val contacts = mutableListOf<ContactItem>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val sortOrder =
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"

        var cursor: Cursor? = null

        try {

            cursor = requireContext().contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )

            cursor?.use {

                val idIndex = it.getColumnIndex(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID
                )

                val nameIndex = it.getColumnIndex(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                )

                val phoneIndex = it.getColumnIndex(
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )

                while (it.moveToNext()) {

                    val id = it.getLong(idIndex)
                    val name = it.getString(nameIndex) ?: ""
                    val phone = it.getString(phoneIndex) ?: ""

                    if (name.isNotBlank() && phone.isNotBlank()) {

                        contacts.add(
                            ContactItem(
                                id = id,
                                name = name,
                                phone = phone
                            )
                        )
                    }
                }
            }

        } catch (e: Exception) {

            Toast.makeText(
                requireContext(),
                "Unable to load contacts",
                Toast.LENGTH_SHORT
            ).show()
        }

        allContacts = contacts.distinctBy {
            "${it.id}_${it.phone}"
        }

        contactAdapter.submitList(allContacts)

        binding.tvNoContactFound.visibility =
            if (allContacts.isEmpty()) View.VISIBLE else View.GONE

        if (allContacts.isEmpty()) {
            binding.tvNoContactFound.text = "No contacts found"
        }
    }

    private fun filterContacts(query: String) {

        val filteredContacts = allContacts.filter { contact ->

            contact.name.contains(
                query,
                ignoreCase = true
            ) || contact.phone.contains(
                query,
                ignoreCase = true
            )
        }

        contactAdapter.submitList(filteredContacts)

        binding.tvNoContactFound.visibility =
            if (filteredContacts.isEmpty()) View.VISIBLE else View.GONE

        if (filteredContacts.isEmpty()) {
            binding.tvNoContactFound.text = "No contacts found"
        }
    }

    private fun selectContact(contact: ContactItem) {

        showPersonDetails(
            contact.name,
            contact.phone
        )
    }

    private fun showPersonDetails(
        name: String,
        phone: String
    ) {

        binding.etPersonName.setText(name)
        binding.etPersonPhone.setText(phone)

        binding.layoutContacts.visibility = View.GONE
        binding.layoutPersonDetails.visibility = View.VISIBLE
    }


    private fun savePerson() {

        val name = binding.etPersonName.text.toString().trim()
        val phone = binding.etPersonPhone.text.toString().trim()

        if (name.isBlank()) {
            binding.etPersonName.error = "Enter person name"
            binding.etPersonName.requestFocus()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {

            // Check duplicate phone number
            if (phone.isNotBlank() &&
                personViewModel.isPhoneNumberExists(phone)
            ) {
                binding.etPersonPhone.error =
                    "This phone number is already added"

                binding.etPersonPhone.requestFocus()

                Toast.makeText(
                    requireContext(),
                    "This person is already added",
                    Toast.LENGTH_SHORT
                ).show()

                return@launch
            }

            val person = PersonEntity(
                name = name,
                phone = phone.ifBlank { null }
            )

            personViewModel.addPerson(person)

            Toast.makeText(
                requireContext(),
                "Person added successfully",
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
