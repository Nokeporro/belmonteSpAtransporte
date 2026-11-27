package cl.belmontespa.myapplication.viewmodel.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.repository.CuentaRepository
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
data class CambiarPasswordUiState(
    val passwordActual: String = "",
    val passwordNueva: String = "",
    val confirmacion: String = "",
    val cuenta: Cuenta? = null,
    val cargando: Boolean = true,
    val enviando: Boolean = false,
    val modificado: Boolean = false,
    val error: ErrorApp? = null,
    val aviso: Int? = null,
)

/** Gestiona el cambio de contraseña y limpia las claves escritas después de guardarlo.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class CambiarPasswordViewModel @JvmOverloads constructor(
    application: Application,
    private val cuentas: CuentaRepository = CuentaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(CambiarPasswordUiState())
    val estado: StateFlow<CambiarPasswordUiState> = _estado.asStateFlow()

    private var cargada = false

    // Carga una sola vez el perfil para comprobar las acciones permitidas.
    fun cargar() {
        if (cargada) return
        cargada = true
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            var cuenta: Cuenta? = null
            val error = capturar(ErrorApp.Inesperado) { cuenta = cuentas.obtenerPerfil().valor() }
            _estado.update { it.copy(cuenta = cuenta ?: it.cuenta, cargando = false, error = error) }
        }
    }

    // Repite la carga del registro actual aunque su identificador no haya cambiado.
    fun reintentar() {
        cargada = false
        cargar()
    }

    // Aplica un cambio del formulario, marca que hay datos sin guardar y limpia los avisos anteriores.
    private fun editar(cambio: CambiarPasswordUiState.() -> CambiarPasswordUiState) =
        _estado.update { it.cambio().copy(modificado = true, error = null, aviso = null) }

    // Los cambios de estos campos solo actualizan el formulario; se guardan cuando se confirma la acción.
    fun escribirActual(texto: String) = editar { copy(passwordActual = texto) }
    fun escribirNueva(texto: String) = editar { copy(passwordNueva = texto) }
    fun escribirConfirmacion(texto: String) = editar { copy(confirmacion = texto) }

    // Valida la contraseña actual, la nueva y su confirmación; los conductores no pueden usar este cambio.
    fun guardar() {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null, aviso = null) }
        viewModelScope.launch {
            val datos = _estado.value
            val error = capturar(DATOS_INVALIDOS) {
                val errores = Validaciones.cambioPassword(datos.passwordActual, datos.passwordNueva, datos.confirmacion)
                if (errores.isNotEmpty()) throw FalloPantalla(ErrorApp.Validacion(errores))
                if (datos.cuenta?.rol == Rol.CONDUCTOR) throw FalloPantalla(ErrorApp.SinPermiso())
                cuentas.cambiarPassword(datos.passwordActual, datos.passwordNueva).valor()
                _estado.update {
                    it.copy(passwordActual = "", passwordNueva = "", confirmacion = "", aviso = R.string.aviso_password_guardada)
                }
            }
            _estado.update { it.copy(enviando = false, modificado = error != null && it.modificado, error = error) }
        }
    }
}
