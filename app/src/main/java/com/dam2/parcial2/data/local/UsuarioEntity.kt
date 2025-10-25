package com.dam2.parcial2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val email: String,
    val nombre: String,
    val passwordHash: String,
    val lastSyncState: String = "OK"
)