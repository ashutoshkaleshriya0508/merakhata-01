
package com.book.mykhata.data.repository

import com.book.mykhata.data.local.dao.TransactionDao
import com.book.mykhata.data.local.entity.TransactionEntity
import javax.inject.Inject

class TransactionRepository @Inject constructor(
    private val transactionDao: TransactionDao
) {

    fun getTransactionsByPerson(personId: String) =
        transactionDao.getTransactionsByPerson(personId)

    fun getPersonTransactionHistory(personId: String) =
        transactionDao.getPersonTransactionHistory(personId)

    fun getAllTransactions() =
        transactionDao.getAllTransactions()

    suspend fun getTransactionById(transactionId: String) =
        transactionDao.getTransactionById(transactionId)

    suspend fun insertTransaction(transaction: TransactionEntity) =
        transactionDao.insertTransaction(transaction)

    suspend fun updateTransaction(transaction: TransactionEntity) =
        transactionDao.updateTransaction(transaction)

    suspend fun deleteTransaction(transactionId: String) =
        transactionDao.deleteTransaction(transactionId)

    suspend fun deleteTransactionsByPerson(personId: String) =
        transactionDao.softDeleteTransactionsByPerson(personId)

    fun getTotalGivenByPerson(personId: String) =
        transactionDao.getTotalGivenByPerson(personId)

    fun getTotalReceivedByPerson(personId: String) =
        transactionDao.getTotalReceivedByPerson(personId)
}
