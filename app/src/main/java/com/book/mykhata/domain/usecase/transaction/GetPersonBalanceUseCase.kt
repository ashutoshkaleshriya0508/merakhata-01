package com.book.mykhata.domain.usecase.transaction

import com.book.mykhata.data.repository.TransactionRepository
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

data class PersonBalance(
    val totalGivenPaise: Long,
    val totalReceivedPaise: Long
) {
    val balancePaise: Long
        get() = totalGivenPaise - totalReceivedPaise
}

class GetPersonBalanceUseCase @Inject constructor(
    private val repository: TransactionRepository
) {

    operator fun invoke(personId: String): Flow<PersonBalance> {

        return combine(
            repository.getTotalGivenByPerson(personId),
            repository.getTotalReceivedByPerson(personId)
        ) { given, received ->

            PersonBalance(
                totalGivenPaise = given,
                totalReceivedPaise = received
            )
        }
    }
}