
package com.book.mykhata.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity
import com.book.mykhata.domain.usecase.transaction.AddTransactionUseCase
import com.book.mykhata.domain.usecase.transaction.BuildPersonStatementUseCase
import com.book.mykhata.domain.usecase.transaction.DeleteTransactionUseCase
import com.book.mykhata.domain.usecase.transaction.GetAllTransactionsUseCase
import com.book.mykhata.domain.usecase.transaction.GetPersonBalanceUseCase
import com.book.mykhata.domain.usecase.transaction.GetPersonTransactionHistoryUseCase
import com.book.mykhata.domain.usecase.transaction.GetTransactionByIdUseCase
import com.book.mykhata.domain.usecase.transaction.GetTransactionsByPersonUseCase
import com.book.mykhata.domain.usecase.transaction.PersonBalance
import com.book.mykhata.domain.usecase.transaction.PersonStatement
import com.book.mykhata.domain.usecase.transaction.UpdateTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val addTransactionUseCase: AddTransactionUseCase,
    private val getTransactionsByPersonUseCase: GetTransactionsByPersonUseCase,
    private val getPersonTransactionHistoryUseCase: GetPersonTransactionHistoryUseCase,
    private val getTransactionByIdUseCase: GetTransactionByIdUseCase,
    private val updateTransactionUseCase: UpdateTransactionUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
    private val getPersonBalanceUseCase: GetPersonBalanceUseCase,
    private val getAllTransactionsUseCase: GetAllTransactionsUseCase,
    private val buildPersonStatementUseCase: BuildPersonStatementUseCase
) : ViewModel() {

    val allTransactions = getAllTransactionsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun getPersonBalance(personId: String) =
        getPersonBalanceUseCase(personId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = PersonBalance(
                    totalGivenPaise = 0L,
                    totalReceivedPaise = 0L
                )
            )

    fun getTransactionsByPerson(personId: String) =
        getTransactionsByPersonUseCase(personId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    fun getPersonTransactionHistory(personId: String) =
        getPersonTransactionHistoryUseCase(personId)

    suspend fun getActiveTransactionsByPersonOnce(personId: String): List<TransactionEntity> =
        getTransactionsByPersonUseCase(personId).first()

    suspend fun getTransactionById(transactionId: String): TransactionEntity? =
        getTransactionByIdUseCase(transactionId)

    fun addTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            addTransactionUseCase(transaction)
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            updateTransactionUseCase(transaction)
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch {
            deleteTransactionUseCase(transactionId)
        }
    }

    fun buildPersonStatement(
        person: PersonEntity,
        transactions: List<TransactionEntity>,
        startDateMillis: Long,
        endDateMillis: Long
    ): PersonStatement {
        return buildPersonStatementUseCase(
            person = person,
            transactions = transactions,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis
        )
    }
}
