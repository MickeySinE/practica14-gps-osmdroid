package com.example.practica14.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MarcadorDao {

    /** Flujo reactivo: Compose recibe la lista nueva en cuanto Room inserta un registro. */
    @Query("SELECT * FROM marcadores ORDER BY id ASC")
    fun observar(): Flow<List<MarcadorEntity>>

    @Insert
    suspend fun insertar(marcador: MarcadorEntity): Long

    @Query("SELECT COUNT(*) FROM marcadores")
    suspend fun contar(): Int

    @Query("DELETE FROM marcadores")
    suspend fun eliminarTodos()
}
