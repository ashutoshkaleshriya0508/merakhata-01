
package com.book.mykhata.domain.usecase.person

import com.book.mykhata.data.repository.PersonRepository
import javax.inject.Inject

class DeletePersonUseCase @Inject constructor(
    private val repository: PersonRepository
) {
    suspend operator fun invoke(personId: String) {
        require(personId.isNotBlank()) {
            "Person ID cannot be empty"
        }

        repository.deletePerson(personId)
    }
}
