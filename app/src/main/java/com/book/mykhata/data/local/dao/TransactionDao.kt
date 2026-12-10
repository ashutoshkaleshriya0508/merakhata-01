package com.book.mykhata.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.book.mykhata.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("""
        SELECT * FROM transactions
        WHERE personId = :personId
        AND isDeleted = 0
        ORDER BY transactionDate ASC, createdAt ASC
    """)
    fun getTransactionsByPerson(personId: String): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM transactions
        WHERE personId = :personId
        ORDER BY transactionDate ASC, createdAt ASC
    """)
    fun getPersonTransactionHistory(personId: String): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM transactions
        WHERE id = :transactionId
        AND isDeleted = 0
        LIMIT 1
    """)
    suspend fun getTransactionById(transactionId: String): TransactionEntity?

    @Query("""
        UPDATE transactions
        SET isDeleted = 1, updatedAt = :updatedAt
        WHERE id = :transactionId
    """)
    suspend fun deleteTransaction(
        transactionId: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("""
        UPDATE transactions
        SET isDeleted = 1, updatedAt = :updatedAt
        WHERE personId = :personId AND isDeleted = 0
    """)
    suspend fun softDeleteTransactionsByPerson(
        personId: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("""
    SELECT COALESCE(SUM(amountPaise), 0)
    FROM transactions
    WHERE personId = :personId
    AND type = 'GIVEN'
    AND isDeleted = 0
""")
    fun getTotalGivenByPerson(personId: String): Flow<Long>

    @Query("""
    SELECT COALESCE(SUM(amountPaise), 0)
    FROM transactions
    WHERE personId = :personId
    AND type = 'RECEIVED'
    AND isDeleted = 0
""")
    fun getTotalReceivedByPerson(personId: String): Flow<Long>

    @Query("""
    SELECT * FROM transactions
    WHERE isDeleted = 0
    ORDER BY transactionDate DESC
""")
    fun getAllTransactions(): Flow<List<TransactionEntity>>
}