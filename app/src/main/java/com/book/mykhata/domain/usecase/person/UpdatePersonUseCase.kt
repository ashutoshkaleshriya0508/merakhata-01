
package com.book.mykhata.domain.usecase.person

import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.repository.PersonRepository
import javax.inject.Inject

class UpdatePersonUseCase @Inject constructor(
    private val repository: PersonRepository
) {
    suspend operator fun invoke(person: PersonEntity) {
        require(person.name.isNotBlank()) {
            "Person name cannot be empty"
        }

        repository.updatePerson(person)
    }
}
