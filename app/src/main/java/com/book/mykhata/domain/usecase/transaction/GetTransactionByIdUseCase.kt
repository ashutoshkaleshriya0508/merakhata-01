
package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.repository.TransactionRepository
import javax.inject.Inject

class GetTransactionByIdUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    suspend operator fun invoke(transactionId: String) =
        repository.getTransactionById(transactionId)
}
