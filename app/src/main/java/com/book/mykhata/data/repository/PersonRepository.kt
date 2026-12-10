package com.book.mykhata.data.repository

import com.book.mykhata.data.local.dao.PersonDao
import com.book.mykhata.data.local.entity.PersonEntity
import javax.inject.Inject

class PersonRepository @Inject constructor(
    private val personDao: PersonDao
) {

    fun getAllPersons() = personDao.getAllPersons()

    suspend fun getPersonById(personId: String) =
        personDao.getPersonById(personId)

    fun observePersonById(personId: String) =
        personDao.observePersonById(personId)

    suspend fun insertPerson(person: PersonEntity) =
        personDao.insertPerson(person)

    suspend fun updatePerson(person: PersonEntity) =
        personDao.updatePerson(person)

    suspend fun deletePerson(personId: String) =
        personDao.softDeletePerson(personId)

    suspend fun isPhoneNumberExists(phone: String): Boolean {
        return personDao.isPhoneNumberExists(phone)
    }
}