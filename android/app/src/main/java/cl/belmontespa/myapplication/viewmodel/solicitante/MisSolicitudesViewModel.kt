package cl.belmontespa.myapplication.viewmodel.solicitante

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.viewmodel.capturar
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class MisSolicitudesUiState(
    val viajes: List<Viaje> = emptyList(),
    val estado: EstadoViaje? = null,
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
    // Hay una consulta al servidor sin responder; mantiene visible el indicador de deslizar.
    val actualizando: Boolean = false,
)

/** Mantiene el historial del solicitante y permite filtrarlo por estado del viaje.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class MisSolicitudesViewModel @JvmOverloads constructor(
    application: Application,
    private val viajes: ViajeRepository = ViajeRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(MisSolicitudesUiState())
    val estado: StateFlow<MisSolicitudesUiState> = _estado.asStateFlow()

    private var observacion: Job? = null
    private var consulta: Job? = null

    // Se llama cada vez que se abre la pantalla: la copia local se observa una sola vez y la lista se pide siempre.
    fun cargar() {
        if (observacion == null) observar()
        consultar()
    }

    // Cambia el estado elegido, reemplaza la observación con ese filtro y pide esos viajes.
    fun filtrar(estado: EstadoViaje?) {
        _estado.update { it.copy(estado = estado) }
        observar()
        consultar()
    }

    // Vuelve a observar la lista y a pedirla al servidor; también atiende «Reintentar».
    fun actualizar() {
        observar()
        consultar()
    }

    // Pide la lista al servidor; Room publica lo que llegue. Si falla, avisa y deja visible lo guardado.
    private fun consultar() {
        consulta?.cancel()
        consulta = viewModelScope.launch {
            _estado.update { it.copy(error = null, actualizando = true) }
            val resultado = viajes.refrescarViajes(FiltroViajes(estado = _estado.value.estado))
            _estado.update { it.copy(actualizando = false) }
            if (resultado is Resultado.Fallo) _estado.update { it.copy(error = resultado.error, cargando = false) }
        }
    }

    // Sustituye la escucha anterior y publica las solicitudes y sus posibles errores.
    private fun observar() {
        observacion?.cancel()
        observacion = viewModelScope.launch {
            _estado.update { it.copy(error = null) }
            val error = capturar(ErrorApp.Inesperado) {
                viajes.observarViajes(FiltroViajes(estado = _estado.value.estado)).collect { datos ->
                    _estado.update { it.copy(viajes = datos, cargando = false) }
                }
            }
            _estado.update { it.copy(cargando = false, error = error) }
        }
    }
}
