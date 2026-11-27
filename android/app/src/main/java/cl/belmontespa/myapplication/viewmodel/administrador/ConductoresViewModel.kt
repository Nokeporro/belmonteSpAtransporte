package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.Conductor
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.repository.FlotaRepository
import cl.belmontespa.myapplication.viewmodel.capturar
import cl.belmontespa.myapplication.viewmodel.valor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class ConductoresUiState(
    val conductores: List<Conductor> = emptyList(),
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
)

/** Carga la lista de conductores para el administrador y conserva la lista anterior si la consulta falla.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class ConductoresViewModel @JvmOverloads constructor(
    application: Application,
    private val flota: FlotaRepository = FlotaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(ConductoresUiState())
    val estado: StateFlow<ConductoresUiState> = _estado.asStateFlow()

    // Consulta los conductores y publica la lista o el error al terminar.
    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            var lista: List<Conductor> = emptyList()
            val error = capturar(ErrorApp.Inesperado) { lista = flota.listarConductores().valor() }
            _estado.update { it.copy(conductores = if (error == null) lista else it.conductores, cargando = false, error = error) }
        }
    }
}
