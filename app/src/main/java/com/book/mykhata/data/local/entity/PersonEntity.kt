package com.book.mykhata.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "persons")
data class PersonEntity(

    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    val name: String,

    val phone: String? = null,

    val notes: String? = null,

    val openingBalance: Long = 0L,

    val createdAt: Long = System.currentTimeMillis(),

    val updatedAt: Long = System.currentTimeMillis(),

    val isDeleted: Boolean = false
)