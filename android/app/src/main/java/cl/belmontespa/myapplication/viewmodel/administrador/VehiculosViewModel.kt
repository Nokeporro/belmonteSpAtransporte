package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Movil
import cl.belmontespa.myapplication.repository.FlotaRepository
import cl.belmontespa.myapplication.viewmodel.capturar
import cl.belmontespa.myapplication.viewmodel.valor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class VehiculosUiState(
    val moviles: List<Movil> = emptyList(),
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
)

/** Carga la flota y conserva los vehículos ya mostrados si una actualización falla.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class VehiculosViewModel @JvmOverloads constructor(
    application: Application,
    private val flota: FlotaRepository = FlotaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(VehiculosUiState())
    val estado: StateFlow<VehiculosUiState> = _estado.asStateFlow()

    // Consulta los vehículos y publica la lista o el error al terminar.
    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            var lista: List<Movil> = emptyList()
            val error = capturar(ErrorApp.Inesperado) { lista = flota.listarMoviles().valor() }
            _estado.update { it.copy(moviles = if (error == null) lista else it.moviles, cargando = false, error = error) }
        }
    }
}
