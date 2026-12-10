package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class StatementRow(
    val transactionId: String,
    val dateMillis: Long,
    val description: String,
    val receivedPaise: Long?,
    val sentPaise: Long?,
    val runningBalancePaise: Long
)

data class StatementMonthSection(
    val monthKey: String,
    val monthLabel: String,
    val year: Int,
    val rows: List<StatementRow>,
    val totalReceivedPaise: Long,
    val totalSentPaise: Long,
    val netBalancePaise: Long
)

data class StatementYearSection(
    val year: Int,
    val yearLabel: String,
    val monthSections: List<StatementMonthSection>,
    val totalReceivedPaise: Long,
    val totalSentPaise: Long,
    val netBalancePaise: Long
)

data class PersonStatement(
    val personName: String,
    val personPhone: String?,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val openingBalancePaise: Long,
    val totalReceivedPaise: Long,
    val totalSentPaise: Long,
    val netBalancePaise: Long,
    val monthSections: List<StatementMonthSection>,
    val yearSections: List<StatementYearSection>
)

class BuildPersonStatementUseCase @Inject constructor() {

    operator fun invoke(
        person: PersonEntity,
        transactions: List<TransactionEntity>,
        startDateMillis: Long,
        endDateMillis: Long
    ): PersonStatement {
        val normalizedStart = startOfDay(startDateMillis)
        val normalizedEnd = endOfDay(maxOf(startDateMillis, endDateMillis))

        val activeSorted = transactions
            .filter { !it.isDeleted }
            .sortedWith(compareBy<TransactionEntity> { it.transactionDate }.thenBy { it.createdAt })

        val priorTransactions = activeSorted.filter { it.transactionDate < normalizedStart }
        val priorSent = priorTransactions
            .filter { it.type == "GIVEN" }
            .sumOf { it.amountPaise }
        val priorReceived = priorTransactions
            .filter { it.type == "RECEIVED" }
            .sumOf { it.amountPaise }

        val openingBalancePaise = person.openingBalance + priorSent - priorReceived

        val inRangeTransactions = activeSorted.filter {
            it.transactionDate in normalizedStart..normalizedEnd
        }

        val totalReceivedPaise = inRangeTransactions
            .filter { it.type == "RECEIVED" }
            .sumOf { it.amountPaise }

        val totalSentPaise = inRangeTransactions
            .filter { it.type == "GIVEN" }
            .sumOf { it.amountPaise }

        val netBalancePaise = openingBalancePaise + totalSentPaise - totalReceivedPaise

        var runningBalance = openingBalancePaise
        val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthLabelFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val calendar = Calendar.getInstance()

        val groupedRows = LinkedHashMap<String, Triple<Int, String, MutableList<StatementRow>>>()

        for (tx in inRangeTransactions) {
            val isReceived = tx.type == "RECEIVED"
            if (isReceived) {
                runningBalance -= tx.amountPaise
            } else {
                runningBalance += tx.amountPaise
            }

            calendar.timeInMillis = tx.transactionDate
            val txYear = calendar.get(Calendar.YEAR)
            val dateObj = Date(tx.transactionDate)
            val key = monthKeyFormat.format(dateObj)
            val label = monthLabelFormat.format(dateObj)

            val bucket = groupedRows.getOrPut(key) {
                Triple(txYear, label, mutableListOf())
            }

            bucket.third.add(
                StatementRow(
                    transactionId = tx.id,
                    dateMillis = tx.transactionDate,
                    description = tx.note?.trim().orEmpty(),
                    receivedPaise = if (isReceived) tx.amountPaise else null,
                    sentPaise = if (!isReceived) tx.amountPaise else null,
                    runningBalancePaise = runningBalance
                )
            )
        }

        val monthSections = groupedRows.map { (key, triple) ->
            val rows = triple.third
            val monthReceived = rows.sumOf { it.receivedPaise ?: 0L }
            val monthSent = rows.sumOf { it.sentPaise ?: 0L }
            StatementMonthSection(
                monthKey = key,
                monthLabel = triple.second,
                year = triple.first,
                rows = rows,
                totalReceivedPaise = monthReceived,
                totalSentPaise = monthSent,
                netBalancePaise = monthSent - monthReceived
            )
        }

        val yearSections = monthSections
            .groupBy { it.year }
            .map { (year, months) ->
                val yearReceived = months.sumOf { it.totalReceivedPaise }
                val yearSent = months.sumOf { it.totalSentPaise }
                StatementYearSection(
                    year = year,
                    yearLabel = year.toString(),
                    monthSections = months,
                    totalReceivedPaise = yearReceived,
                    totalSentPaise = yearSent,
                    netBalancePaise = yearSent - yearReceived
                )
            }

        return PersonStatement(
            personName = person.name,
            personPhone = person.phone?.takeIf { it.isNotBlank() },
            startDateMillis = normalizedStart,
            endDateMillis = normalizedEnd,
            openingBalancePaise = openingBalancePaise,
            totalReceivedPaise = totalReceivedPaise,
            totalSentPaise = totalSentPaise,
            netBalancePaise = netBalancePaise,
            monthSections = monthSections,
            yearSections = yearSections
        )
    }

    companion object {
        fun startOfDay(timestamp: Long): Long {
            return Calendar.getInstance().apply {
                timeInMillis = timestamp
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        fun endOfDay(timestamp: Long): Long {
            return Calendar.getInstance().apply {
                timeInMillis = timestamp
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
    }
}
