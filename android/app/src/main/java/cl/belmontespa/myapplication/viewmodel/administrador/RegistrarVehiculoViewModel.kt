package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.NuevoMovil
import cl.belmontespa.myapplication.repository.FlotaRepository
import cl.belmontespa.myapplication.util.Validaciones
import cl.belmontespa.myapplication.viewmodel.DATOS_INVALIDOS
import cl.belmontespa.myapplication.viewmodel.FalloPantalla
import cl.belmontespa.myapplication.viewmodel.capturar
import cl.belmontespa.myapplication.viewmodel.valor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class RegistrarVehiculoUiState(
    val patente: String = "",
    val capacidad: String = "",
    val gps: String = "",
    val enviando: Boolean = false,
    val modificado: Boolean = false,
    val error: ErrorApp? = null,
    val registrado: String? = null,
)

/** Prepara el alta de un vehículo con su patente, capacidad y GPS opcional.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class RegistrarVehiculoViewModel @JvmOverloads constructor(
    application: Application,
    private val flota: FlotaRepository = FlotaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(RegistrarVehiculoUiState())
    val estado: StateFlow<RegistrarVehiculoUiState> = _estado.asStateFlow()

    // Aplica un cambio del formulario, marca que hay datos sin guardar y limpia los avisos anteriores.
    private fun editar(cambio: RegistrarVehiculoUiState.() -> RegistrarVehiculoUiState) =
        _estado.update { it.cambio().copy(modificado = true, error = null) }

    // Los cambios de estos campos solo actualizan el formulario; se guardan cuando se confirma la acción.
    fun escribirPatente(texto: String) = editar { copy(patente = texto) }
    fun escribirCapacidad(texto: String) = editar { copy(capacidad = texto) }
    fun escribirGps(texto: String) = editar { copy(gps = texto) }

    // Normaliza la patente, convierte capacidad y GPS a números y valida antes de registrar el vehículo.
    fun guardar() {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            val datos = _estado.value
            val error = capturar(DATOS_INVALIDOS) {
                val gps = datos.gps.trim()
                val nuevo = NuevoMovil(
                    Validaciones.patente(datos.patente),
                    datos.capacidad.trim().toIntOrNull() ?: 0,
                    if (gps.isEmpty()) null else gps.toLongOrNull() ?: 0L,
                )
                val errores = Validaciones.movil(nuevo)
                if (errores.isNotEmpty()) throw FalloPantalla(ErrorApp.Validacion(errores))
                val movil = flota.registrarMovil(nuevo).valor()
                _estado.update { it.copy(registrado = movil.patente) }
            }
            _estado.update { it.copy(enviando = false, modificado = error != null && it.modificado, error = error) }
        }
    }

    // Limpia el identificador de éxito después de que la pantalla lo usó para navegar.
    fun consumirRegistrado() = _estado.update { it.copy(registrado = null) }
}
