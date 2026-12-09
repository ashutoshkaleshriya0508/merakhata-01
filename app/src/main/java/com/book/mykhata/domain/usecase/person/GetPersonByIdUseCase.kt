
package com.book.mykhata.domain.usecase.person

import com.book.mykhata.data.repository.PersonRepository
import javax.inject.Inject

class GetPersonByIdUseCase @Inject constructor(
    private val repository: PersonRepository
) {
    suspend operator fun invoke(personId: String) =
        repository.getPersonById(personId)
}
