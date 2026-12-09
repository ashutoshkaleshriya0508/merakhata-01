package com.book.mykhata.data.local

import android.content.Context
import androidx.room.Room

object DatabaseProvider {

    @Volatile
    private var INSTANCE: MeraKhataDatabase? = null

    fun getDatabase(context: Context): MeraKhataDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                MeraKhataDatabase::class.java,
                "mera_khata_database"
            )
                .build()

            INSTANCE = instance
            instance
        }
    }
}