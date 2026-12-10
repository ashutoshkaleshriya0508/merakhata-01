package com.book.mykhata

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.book.mykhata.data.local.MeraKhataDatabase
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransactionDaoTest {

    private lateinit var database: MeraKhataDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        database = Room.inMemoryDatabaseBuilder(
            context,
            MeraKhataDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() {
        if (::database.isInitialized) {
            database.close()
        }
    }

    @Test
    fun calculatePersonBalanceCorrectly() = runBlocking {

        val person = PersonEntity(name = "Rahul")

        database.personDao().insertPerson(person)

        database.transactionDao().insertTransaction(
            TransactionEntity(
                personId = person.id,
                amountPaise = 100000,
                type = "GIVEN"
            )
        )

        database.transactionDao().insertTransaction(
            TransactionEntity(
                personId = person.id,
                amountPaise = 40000,
                type = "RECEIVED"
            )
        )

        val totalGiven = database.transactionDao()
            .getTotalGivenByPerson(person.id).first()

        val totalReceived = database.transactionDao()
            .getTotalReceivedByPerson(person.id).first()

        val balance = totalGiven - totalReceived

        assertEquals(100000L, totalGiven)
        assertEquals(40000L, totalReceived)
        assertEquals(60000L, balance)
    }

    @Test
    fun deletedTransactionShouldNotAffectBalance() = runBlocking {

        val person = PersonEntity(name = "Rahul")
        database.personDao().insertPerson(person)

        val transaction = TransactionEntity(
            personId = person.id,
            amountPaise = 100000,
            type = "GIVEN"
        )

        database.transactionDao().insertTransaction(transaction)

        database.transactionDao().deleteTransaction(transaction.id)

        val totalGiven = database.transactionDao()
            .getTotalGivenByPerson(person.id).first()

        val history = database.transactionDao()
            .getPersonTransactionHistory(person.id).first()

        assertEquals(0L, totalGiven)
        assertEquals(1, history.size)
        assertEquals(true, history.first().isDeleted)
    }

    @Test
    fun updatedTransactionShouldUpdateBalance() = runBlocking {

        val person = PersonEntity(name = "Rahul")
        database.personDao().insertPerson(person)

        val transaction = TransactionEntity(
            personId = person.id,
            amountPaise = 100000,
            type = "GIVEN"
        )

        database.transactionDao().insertTransaction(transaction)

        val updatedTransaction = transaction.copy(
            amountPaise = 150000
        )

        database.transactionDao().updateTransaction(updatedTransaction)

        val totalGiven = database.transactionDao()
            .getTotalGivenByPerson(person.id).first()

        assertEquals(150000L, totalGiven)
    }

    @Test
    fun receivedTransactionShouldReduceBalance() = runBlocking {

        val person = PersonEntity(name = "Rahul")
        database.personDao().insertPerson(person)

        database.transactionDao().insertTransaction(
            TransactionEntity(
                personId = person.id,
                amountPaise = 100000,
                type = "GIVEN"
            )
        )

        database.transactionDao().insertTransaction(
            TransactionEntity(
                personId = person.id,
                amountPaise = 30000,
                type = "RECEIVED"
            )
        )

        val totalGiven = database.transactionDao()
            .getTotalGivenByPerson(person.id).first()

        val totalReceived = database.transactionDao()
            .getTotalReceivedByPerson(person.id).first()

        val balance = totalGiven - totalReceived

        assertEquals(70000L, balance)
    }
}