package com.book.mykhata.di

import android.content.Context
import androidx.room.Room
import com.book.mykhata.data.local.MeraKhataDatabase
import com.book.mykhata.data.local.dao.PersonDao
import com.book.mykhata.data.local.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): MeraKhataDatabase {
        return Room.databaseBuilder(
            context,
            MeraKhataDatabase::class.java,
            "mera_khata_database"
        ).build()
    }

    @Provides
    fun providePersonDao(
        database: MeraKhataDatabase
    ): PersonDao {
        return database.personDao()
    }

    @Provides
    fun provideTransactionDao(
        database: MeraKhataDatabase
    ): TransactionDao {
        return database.transactionDao()
    }
}