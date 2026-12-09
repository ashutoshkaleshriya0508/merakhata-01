package com.book.mykhata.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.book.mykhata.data.local.dao.PersonDao
import com.book.mykhata.data.local.dao.TransactionDao
import com.book.mykhata.data.local.entity.PersonEntity
import com.book.mykhata.data.local.entity.TransactionEntity

@Database(
    entities = [
        PersonEntity::class,
        TransactionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MeraKhataDatabase : RoomDatabase() {

    abstract fun personDao(): PersonDao

    abstract fun transactionDao(): TransactionDao
}