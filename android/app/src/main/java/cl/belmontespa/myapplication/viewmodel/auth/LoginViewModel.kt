package cl.belmontespa.myapplication.viewmodel.auth

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.MotivoSinPermiso
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class LoginUiState(
    val correo: String = "",
    val password: String = "",
    val enviando: Boolean = false,
    @param:StringRes val error: Int? = null,
    val confirmandoOtraCuenta: Boolean = false,
)

/** Recibe las credenciales y gestiona el aviso si hay cambios sin enviar que pertenecen a otra cuenta.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class LoginViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = AuthRepository(application),
) : AndroidViewModel(application) {

    val modoDemo: Boolean = BuildConfig.MODO_LOCAL

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    // Actualiza el correo escrito y quita el error del intento anterior.
    fun cambiarCorreo(correo: String) = _estado.update { it.copy(correo = correo, error = null) }

    // Actualiza la contraseña escrita y quita el error del intento anterior.
    fun cambiarPassword(password: String) = _estado.update { it.copy(password = password, error = null) }

    // Bloquea intentos simultáneos y comprueba si hay cambios de otra cuenta antes de entrar.
    fun iniciarSesion() {
        val actual = _estado.value
        if (actual.enviando || actual.confirmandoOtraCuenta) return
        _estado.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            if (authRepository.hayCambiosDeOtraCuenta(actual.correo)) {
                _estado.update { it.copy(enviando = false, confirmandoOtraCuenta = true) }
            } else {
                entrar(actual)
            }
        }
    }

    // Continúa el acceso después de que el usuario acepta cambiar de cuenta con pendientes.
    fun confirmarOtraCuenta() {
        val actual = _estado.value
        if (!actual.confirmandoOtraCuenta) return
        _estado.update { it.copy(confirmandoOtraCuenta = false, enviando = true, error = null) }
        viewModelScope.launch { entrar(actual) }
    }

    // Cierra la confirmación y mantiene el formulario de acceso.
    fun cancelarOtraCuenta() {
        _estado.update { it.copy(confirmandoOtraCuenta = false) }
    }

    // Solicita el acceso y transforma los fallos en mensajes; si funciona borra la contraseña del formulario.
    private suspend fun entrar(actual: LoginUiState) {
        val resultado = authRepository.iniciarSesion(actual.correo, actual.password)
        _estado.update {
            if (resultado is Resultado.Fallo) {
                it.copy(enviando = false, error = mensajeLogin(resultado.error))
            } else {
                it.copy(enviando = false, password = "")
            }
        }
    }
}

@StringRes
// Elige el texto del error de acceso sin revelar detalles de las credenciales.
fun mensajeLogin(error: ErrorApp): Int = when (error) {
    ErrorApp.SesionExpirada -> R.string.error_credenciales
    is ErrorApp.SinPermiso -> when (error.motivo) {
        MotivoSinPermiso.CUENTA_PENDIENTE -> R.string.error_cuenta_pendiente
        MotivoSinPermiso.CUENTA_RECHAZADA -> R.string.error_cuenta_rechazada
        MotivoSinPermiso.GENERAL -> R.string.error_sin_permiso
    }
    ErrorApp.SinConexion -> R.string.error_sin_conexion
    is ErrorApp.Validacion -> R.string.error_revisa_datos
    ErrorApp.NoEncontrado -> R.string.error_no_encontrado
    ErrorApp.TiempoAgotado -> R.string.error_tiempo_agotado
    ErrorApp.DatosLocales -> R.string.error_datos_locales
    // El acceso no envía solicitudes ni usa lo demás, pero el compilador exige contemplar todos los tipos.
    is ErrorApp.Conflicto, ErrorApp.Inesperado, ErrorApp.SolicitudSinConfirmar, ErrorApp.RegistroSinConfirmar,
    ErrorApp.CatalogosNoDisponibles, ErrorApp.SinDatosGuardados -> R.string.error_inesperado
}
