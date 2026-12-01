package com.example.practica14.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabla de marcadores guardados por el usuario.
 * El ID se autogenera y las coordenadas se almacenan como Double.
 */
@Entity(tableName = "marcadores")
data class MarcadorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val latitud: Double,
    val longitud: Double,
    val titulo: String
)
