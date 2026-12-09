
package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.data.repository.TransactionRepository
import javax.inject.Inject

class UpdateTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    suspend operator fun invoke(transaction: TransactionEntity) {
        require(transaction.amountPaise > 0) {
            "Transaction amount must be greater than zero"
        }

        require(transaction.type in listOf("GIVEN", "RECEIVED")) {
            "Invalid transaction type"
        }

        repository.updateTransaction(transaction)
    }
}
