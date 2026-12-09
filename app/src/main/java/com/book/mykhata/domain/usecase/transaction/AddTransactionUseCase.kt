
package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.data.repository.TransactionRepository
import javax.inject.Inject

class AddTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    suspend operator fun invoke(transaction: TransactionEntity) {
        require(transaction.personId.isNotBlank()) {
            "Person ID cannot be empty"
        }

        require(transaction.amountPaise > 0) {
            "Transaction amount must be greater than zero"
        }

        require(transaction.type in listOf("GIVEN", "RECEIVED")) {
            "Invalid transaction type"
        }

        repository.insertTransaction(transaction)
    }
}
