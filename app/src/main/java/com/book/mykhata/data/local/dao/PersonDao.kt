package com.book.mykhata.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.book.mykhata.data.local.entity.PersonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerson(person: PersonEntity)

    @Update
    suspend fun updatePerson(person: PersonEntity)

    @Query(
        """
        SELECT * FROM persons
        WHERE isDeleted = 0
        ORDER BY createdAt DESC, rowid DESC
    """
    )
    fun getAllPersons(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM persons WHERE id = :personId AND isDeleted = 0 LIMIT 1")
    suspend fun getPersonById(personId: String): PersonEntity?

    @Query("SELECT * FROM persons WHERE id = :personId AND isDeleted = 0 LIMIT 1")
    fun observePersonById(personId: String): Flow<PersonEntity?>

    @Query("UPDATE persons SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :personId")
    suspend fun softDeletePerson(personId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT EXISTS( SELECT 1 FROM persons WHERE phone = :phone AND isDeleted = 0)")
    suspend fun isPhoneNumberExists(phone: String): Boolean
}