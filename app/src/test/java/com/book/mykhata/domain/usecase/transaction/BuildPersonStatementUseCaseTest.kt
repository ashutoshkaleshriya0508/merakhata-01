package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class BuildPersonStatementUseCaseTest {

    private val useCase = BuildPersonStatementUseCase()

    private fun dateMillis(year: Int, month: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun groupsByMonthAndCalculatesRunningNetBalance() {
        val person = PersonEntity(
            id = "p1",
            name = "Aman",
            phone = "9876543210",
            openingBalance = 0L
        )
        val nov10 = dateMillis(2026, Calendar.NOVEMBER, 10)
        val dec02 = dateMillis(2026, Calendar.DECEMBER, 2)
        val dec05 = dateMillis(2026, Calendar.DECEMBER, 5)

        val transactions = listOf(
            TransactionEntity(
                id = "t1",
                personId = "p1",
                amountPaise = 100_000L, // ₹1,000 sent
                type = "GIVEN",
                note = "Advance",
                transactionDate = nov10,
                createdAt = nov10
            ),
            TransactionEntity(
                id = "t2",
                personId = "p1",
                amountPaise = 40_000L, // ₹400 received
                type = "RECEIVED",
                note = "Partial return",
                transactionDate = dec02,
                createdAt = dec02
            ),
            TransactionEntity(
                id = "t3",
                personId = "p1",
                amountPaise = 25_000L, // ₹250 sent
                type = "GIVEN",
                note = null,
                transactionDate = dec05,
                createdAt = dec05
            )
        )

        val statement = useCase(
            person = person,
            transactions = transactions,
            startDateMillis = nov10,
            endDateMillis = dec05
        )

        assertEquals("Aman", statement.personName)
        assertEquals("9876543210", statement.personPhone)
        assertEquals(0L, statement.openingBalancePaise)
        assertEquals(40_000L, statement.totalReceivedPaise)
        assertEquals(125_000L, statement.totalSentPaise)
        assertEquals(85_000L, statement.netBalancePaise)

        assertEquals(2, statement.monthSections.size)
        assertEquals("2026-11", statement.monthSections[0].monthKey)
        assertEquals("2026-12", statement.monthSections[1].monthKey)

        val novRow = statement.monthSections[0].rows[0]
        assertNull(novRow.receivedPaise)
        assertEquals(100_000L, novRow.sentPaise)
        assertEquals(100_000L, novRow.runningBalancePaise)

        val decRows = statement.monthSections[1].rows
        assertEquals(2, decRows.size)
        assertEquals(40_000L, decRows[0].receivedPaise)
        assertNull(decRows[0].sentPaise)
        assertEquals(60_000L, decRows[0].runningBalancePaise)

        assertNull(decRows[1].receivedPaise)
        assertEquals(25_000L, decRows[1].sentPaise)
        assertEquals(85_000L, decRows[1].runningBalancePaise)
    }

    @Test
    fun priorTransactionsContributeToOpeningBalanceAndDeletedAreExcluded() {
        val person = PersonEntity(
            id = "p1",
            name = "Ashu",
            openingBalance = 10_000L // ₹100 initial opening
        )
        val nov15 = dateMillis(2026, Calendar.NOVEMBER, 15)
        val dec01 = dateMillis(2026, Calendar.DECEMBER, 1)
        val dec10 = dateMillis(2026, Calendar.DECEMBER, 10)

        val transactions = listOf(
            TransactionEntity(
                id = "t1",
                personId = "p1",
                amountPaise = 50_000L, // ₹500 sent before Dec
                type = "GIVEN",
                transactionDate = nov15,
                createdAt = nov15
            ),
            TransactionEntity(
                id = "t2",
                personId = "p1",
                amountPaise = 20_000L, // ₹200 received in Dec
                type = "RECEIVED",
                transactionDate = dec01,
                createdAt = dec01
            ),
            TransactionEntity(
                id = "t3",
                personId = "p1",
                amountPaise = 99_900L, // deleted, must be ignored
                type = "GIVEN",
                transactionDate = dec10,
                createdAt = dec10,
                isDeleted = true
            )
        )

        val statement = useCase(
            person = person,
            transactions = transactions,
            startDateMillis = dec01,
            endDateMillis = dec10
        )

        assertEquals(60_000L, statement.openingBalancePaise)
        assertEquals(20_000L, statement.totalReceivedPaise)
        assertEquals(0L, statement.totalSentPaise)
        assertEquals(40_000L, statement.netBalancePaise)

        assertEquals(1, statement.monthSections.size)
        assertEquals(1, statement.monthSections[0].rows.size)
        assertEquals(40_000L, statement.monthSections[0].rows[0].runningBalancePaise)
    }

    @Test
    fun calculatesMonthlyAndYearlyTotalsAcrossYears() {
        val person = PersonEntity(
            id = "p1",
            name = "Rahul",
            openingBalance = 0L
        )
        val nov2025 = dateMillis(2025, Calendar.NOVEMBER, 10)
        val dec2025 = dateMillis(2025, Calendar.DECEMBER, 15)
        val jan2026 = dateMillis(2026, Calendar.JANUARY, 5)
        val jan2026Second = dateMillis(2026, Calendar.JANUARY, 20)

        val transactions = listOf(
            TransactionEntity(
                id = "t1",
                personId = "p1",
                amountPaise = 100_000L,
                type = "GIVEN",
                transactionDate = nov2025,
                createdAt = nov2025
            ),
            TransactionEntity(
                id = "t2",
                personId = "p1",
                amountPaise = 30_000L,
                type = "RECEIVED",
                transactionDate = dec2025,
                createdAt = dec2025
            ),
            TransactionEntity(
                id = "t3",
                personId = "p1",
                amountPaise = 50_000L,
                type = "GIVEN",
                transactionDate = jan2026,
                createdAt = jan2026
            ),
            TransactionEntity(
                id = "t4",
                personId = "p1",
                amountPaise = 20_000L,
                type = "RECEIVED",
                transactionDate = jan2026Second,
                createdAt = jan2026Second
            )
        )

        val statement = useCase(
            person = person,
            transactions = transactions,
            startDateMillis = nov2025,
            endDateMillis = jan2026Second
        )

        assertEquals(2, statement.yearSections.size)

        val year2025 = statement.yearSections[0]
        assertEquals(2025, year2025.year)
        assertEquals("2025", year2025.yearLabel)
        assertEquals(30_000L, year2025.totalReceivedPaise)
        assertEquals(100_000L, year2025.totalSentPaise)
        assertEquals(70_000L, year2025.netBalancePaise)
        assertEquals(2, year2025.monthSections.size)
        assertEquals(0L, year2025.monthSections[0].totalReceivedPaise)
        assertEquals(100_000L, year2025.monthSections[0].totalSentPaise)
        assertEquals(100_000L, year2025.monthSections[0].netBalancePaise)
        assertEquals(30_000L, year2025.monthSections[1].totalReceivedPaise)
        assertEquals(0L, year2025.monthSections[1].totalSentPaise)
        assertEquals(-30_000L, year2025.monthSections[1].netBalancePaise)

        val year2026 = statement.yearSections[1]
        assertEquals(2026, year2026.year)
        assertEquals("2026", year2026.yearLabel)
        assertEquals(20_000L, year2026.totalReceivedPaise)
        assertEquals(50_000L, year2026.totalSentPaise)
        assertEquals(30_000L, year2026.netBalancePaise)
        assertEquals(1, year2026.monthSections.size)
        assertEquals(20_000L, year2026.monthSections[0].totalReceivedPaise)
        assertEquals(50_000L, year2026.monthSections[0].totalSentPaise)
        assertEquals(30_000L, year2026.monthSections[0].netBalancePaise)
    }
}
