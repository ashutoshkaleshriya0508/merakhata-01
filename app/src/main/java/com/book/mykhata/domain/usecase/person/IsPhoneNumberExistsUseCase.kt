
package com.book.mykhata.domain.usecase.person

import com.book.mykhata.data.repository.PersonRepository
import javax.inject.Inject

class IsPhoneNumberExistsUseCase @Inject constructor(
    private val personRepository: PersonRepository
) {
    suspend operator fun invoke(phone: String): Boolean {
        return personRepository.isPhoneNumberExists(phone)
    }
}
