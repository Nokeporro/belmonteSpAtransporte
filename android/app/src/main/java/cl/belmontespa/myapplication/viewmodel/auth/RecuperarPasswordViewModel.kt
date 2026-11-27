package cl.belmontespa.myapplication.viewmodel.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.PasswordTemporal
import cl.belmontespa.myapplication.repository.AuthRepository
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
data class RecuperarPasswordUiState(
    val correo: String = "",
    val enviando: Boolean = false,
    val modificado: Boolean = false,
    val error: ErrorApp? = null,
    val temporal: PasswordTemporal? = null,
)

/** Solicita una contraseña temporal para una cuenta de Solicitante o Administrador.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class RecuperarPasswordViewModel @JvmOverloads constructor(
    application: Application,
    private val auth: AuthRepository = AuthRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(RecuperarPasswordUiState())
    val estado: StateFlow<RecuperarPasswordUiState> = _estado.asStateFlow()

    // Guarda lo escrito en el formulario y quita el aviso anterior para permitir corregirlo.
    fun escribirCorreo(texto: String) =
        _estado.update { it.copy(correo = texto, modificado = true, error = null, temporal = null) }

    // Valida y normaliza el correo y pide la contraseña temporal; evita enviar dos solicitudes a la vez.
    fun recuperar() {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null, temporal = null) }
        viewModelScope.launch {
            val correo = _estado.value.correo
            val error = capturar(DATOS_INVALIDOS) {
                val errores = Validaciones.recuperarPassword(correo)
                if (errores.isNotEmpty()) throw FalloPantalla(ErrorApp.Validacion(errores))
                val temporal = auth.recuperarPassword(Validaciones.correo(correo)).valor()
                _estado.update { it.copy(temporal = temporal) }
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
