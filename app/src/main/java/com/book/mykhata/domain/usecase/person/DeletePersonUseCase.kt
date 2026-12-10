package com.book.mykhata.domain.usecase.person

import com.book.mykhata.data.repository.PersonRepository
import com.book.mykhata.data.repository.TransactionRepository
import javax.inject.Inject

class DeletePersonUseCase @Inject constructor(
    private val personRepository: PersonRepository,
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(personId: String) {
        require(personId.isNotBlank()) {
            "Person ID cannot be empty"
        }

        transactionRepository.deleteTransactionsByPerson(personId)
        personRepository.deletePerson(personId)
    }
}
