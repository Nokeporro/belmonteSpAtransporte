package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoSolicitante
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.repository.CuentaRepository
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
data class CuentasPendientesUiState(
    val pendientes: List<Solicitante> = emptyList(),
    val cuenta: Cuenta? = null,
    val cargando: Boolean = true,
    val enviando: Boolean = false,
    val error: ErrorApp? = null,
    val aviso: Int? = null,
)

/** Lista las cuentas por aprobar y permite que un administrador las apruebe o rechace.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class CuentasPendientesViewModel @JvmOverloads constructor(
    application: Application,
    private val cuentas: CuentaRepository = CuentaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(CuentasPendientesUiState())
    val estado: StateFlow<CuentasPendientesUiState> = _estado.asStateFlow()

    // Carga el perfil actual y las solicitudes de cuenta pendientes de revisión.
    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            var cuenta: Cuenta? = null
            var pendientes: List<Solicitante> = emptyList()
            val error = capturar(ErrorApp.Inesperado) {
                cuenta = cuentas.obtenerPerfil().valor()
                pendientes = cuentas.listarSolicitantesPendientes().valor()
            }
            _estado.update {
                it.copy(
                    cuenta = cuenta ?: it.cuenta,
                    pendientes = if (error == null) pendientes else it.pendientes,
                    cargando = false, error = error,
                )
            }
        }
    }

    // Inicia la revisión favorable de la cuenta indicada.
    fun aprobar(correo: String) = revisar(correo, aprobar = true)
    // Inicia el rechazo de la cuenta indicada.
    fun rechazar(correo: String) = revisar(correo, aprobar = false)

    // Verifica el rol y que la cuenta siga pendiente, guarda la decisión y actualiza la lista si hubo conflicto.
    private fun revisar(correo: String, aprobar: Boolean) {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null, aviso = null) }
        viewModelScope.launch {
            val datos = _estado.value
            val error = capturar(DATOS_INVALIDOS) {
                if (datos.cuenta?.rol != Rol.ADMINISTRADOR) throw FalloPantalla(ErrorApp.SinPermiso())
                val pendiente = datos.pendientes.find { it.correo == correo && it.estado == EstadoSolicitante.PENDIENTE }
                    ?: throw FalloPantalla(ErrorApp.Conflicto("La cuenta ya no está pendiente. Actualiza la lista."))
                if (aprobar) cuentas.aprobarSolicitante(pendiente.correo).valor()
                else cuentas.rechazarSolicitante(pendiente.correo).valor()
                _estado.update {
                    it.copy(
                        pendientes = it.pendientes.filterNot { c -> c.correo == pendiente.correo },
                        aviso = if (aprobar) R.string.cuenta_revision_aprobada else R.string.cuenta_revision_rechazada,
                    )
                }
            }
            val vigentes = if (error is ErrorApp.Conflicto) {
                (cuentas.listarSolicitantesPendientes() as? Resultado.Exito)?.valor
            } else null
            _estado.update { it.copy(enviando = false, error = error, pendientes = vigentes ?: it.pendientes) }
        }
    }
}
