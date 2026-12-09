
package com.book.mykhata.domain.usecase.person

import com.book.mykhata.data.repository.PersonRepository
import javax.inject.Inject

class GetAllPersonsUseCase @Inject constructor(
    private val repository: PersonRepository
) {
    operator fun invoke() = repository.getAllPersons()
}
