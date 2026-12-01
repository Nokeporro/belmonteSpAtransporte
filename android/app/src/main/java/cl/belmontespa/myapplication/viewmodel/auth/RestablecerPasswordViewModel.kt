package cl.belmontespa.myapplication.viewmodel.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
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

// Datos que la pantalla observa: valores del formulario, envío y avisos.
data class RestablecerPasswordUiState(
    val correo: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val enviando: Boolean = false,
    val modificado: Boolean = false,
    val error: ErrorApp? = null,
    val aviso: Int? = null,
)

/** Fija la contraseña de un Solicitante o de otro Administrador con la que escribe quien la restablece.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class RestablecerPasswordViewModel @JvmOverloads constructor(
    application: Application,
    private val cuentas: CuentaRepository = CuentaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(RestablecerPasswordUiState())
    val estado: StateFlow<RestablecerPasswordUiState> = _estado.asStateFlow()

    // Aplica un cambio del formulario, marca que hay datos sin enviar y limpia los avisos anteriores.
    private fun editar(cambio: RestablecerPasswordUiState.() -> RestablecerPasswordUiState) =
        _estado.update { it.cambio().copy(modificado = true, error = null, aviso = null) }

    // Los cambios de estos campos solo actualizan el formulario; se envían cuando se confirma la acción.
    fun escribirCorreo(texto: String) = editar { copy(correo = texto) }
    fun escribirPassword(texto: String) = editar { copy(password = texto) }
    fun escribirConfirmacion(texto: String) = editar { copy(confirmacion = texto) }

    // Valida el formulario y envía una sola vez la contraseña nueva; al terminar la quita de la pantalla.
    fun restablecer() {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null, aviso = null) }
        viewModelScope.launch {
            val datos = _estado.value
            val error = capturar(DATOS_INVALIDOS) {
                val errores = Validaciones.restablecerPassword(datos.correo, datos.password, datos.confirmacion)
                if (errores.isNotEmpty()) throw FalloPantalla(ErrorApp.Validacion(errores))
                cuentas.restablecerPassword(Validaciones.correo(datos.correo), datos.password).valor()
                _estado.update { it.copy(password = "", confirmacion = "", aviso = R.string.restablecer_listo) }
            }
            _estado.update {
                it.copy(enviando = false, modificado = error != null && it.modificado, error = error.deCorreo())
            }
        }
    }

    // Sitúa el caso de cuenta inexistente junto al campo de correo en vez de como un error general.
    private fun ErrorApp?.deCorreo(): ErrorApp? =
        if (this == ErrorApp.NoEncontrado) ErrorApp.Validacion(mapOf("correo" to SIN_CUENTA)) else this

    private companion object {
        const val SIN_CUENTA = "No hay un Solicitante ni un Administrador con ese correo."
    }
}
