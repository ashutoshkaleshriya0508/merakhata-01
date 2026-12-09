
package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.repository.TransactionRepository
import javax.inject.Inject

class GetTransactionsByPersonUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(personId: String) =
        repository.getTransactionsByPerson(personId)
}
