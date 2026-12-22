package com.kelompok.sigapwarga.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val email: String,
    val fullName: String,
    val password: String,
    val role: String // "CITIZEN" atau "ADMIN"
)