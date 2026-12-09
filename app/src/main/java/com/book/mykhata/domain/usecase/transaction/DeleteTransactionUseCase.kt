
package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.repository.TransactionRepository
import javax.inject.Inject

class DeleteTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    suspend operator fun invoke(transactionId: String) {
        require(transactionId.isNotBlank()) {
            "Transaction ID cannot be empty"
        }

        repository.deleteTransaction(transactionId)
    }
}
