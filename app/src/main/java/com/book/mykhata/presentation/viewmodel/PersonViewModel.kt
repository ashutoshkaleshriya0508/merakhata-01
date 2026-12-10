
package com.book.mykhata.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.domain.usecase.person.AddPersonUseCase
import com.book.mykhata.domain.usecase.person.DeletePersonUseCase
import com.book.mykhata.domain.usecase.person.GetAllPersonsUseCase
import com.book.mykhata.domain.usecase.person.GetPersonByIdUseCase
import com.book.mykhata.domain.usecase.person.IsPhoneNumberExistsUseCase
import com.book.mykhata.domain.usecase.person.ObservePersonByIdUseCase
import com.book.mykhata.domain.usecase.person.UpdatePersonUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PersonViewModel @Inject constructor(
    private val addPersonUseCase: AddPersonUseCase,
    private val getAllPersonsUseCase: GetAllPersonsUseCase,
    private val getPersonByIdUseCase: GetPersonByIdUseCase,
    private val observePersonByIdUseCase: ObservePersonByIdUseCase,
    private val updatePersonUseCase: UpdatePersonUseCase,
    private val deletePersonUseCase: DeletePersonUseCase,
    private val isPhoneNumberExistsUseCase: IsPhoneNumberExistsUseCase
) : ViewModel() {

    val persons = getAllPersonsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addPerson(person: PersonEntity) {
        viewModelScope.launch {
            addPersonUseCase(person)
        }
    }

    fun updatePerson(person: PersonEntity) {
        viewModelScope.launch {
            updatePersonUseCase(person)
        }
    }

    fun deletePerson(personId: String) {
        viewModelScope.launch {
            deletePersonUseCase(personId)
        }
    }

    suspend fun getPersonById(personId: String): PersonEntity? {
        return getPersonByIdUseCase(personId)
    }

    fun observePersonById(personId: String) =
        observePersonByIdUseCase(personId)

    suspend fun isPhoneNumberExists(phone: String): Boolean {
        return isPhoneNumberExistsUseCase(phone)
    }
}
