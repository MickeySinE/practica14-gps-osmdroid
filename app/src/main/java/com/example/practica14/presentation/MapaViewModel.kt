package com.example.practica14.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.practica14.data.AppDatabase
import com.example.practica14.data.MarcadorEntity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel que conecta Room con la interfaz.
 * Los marcadores se exponen como StateFlow y se actualizan solos gracias al Flow del DAO.
 */
class MapaViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.obtener(application).marcadorDao()

    val marcadores: StateFlow<List<MarcadorEntity>> = dao.observar()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _eventos = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val eventos: SharedFlow<String> = _eventos.asSharedFlow()

    fun agregarMarcador(latitud: Double, longitud: Double) {
        viewModelScope.launch {
            val numero = dao.contar() + 1
            dao.insertar(
                MarcadorEntity(
                    latitud = latitud,
                    longitud = longitud,
                    titulo = "Marcador $numero"
                )
            )
            _eventos.emit("Marcador $numero guardado en Room")
        }
    }

    fun limpiarMarcadores() {
        viewModelScope.launch {
            dao.eliminarTodos()
            _eventos.emit("Marcadores eliminados")
        }
    }
}
