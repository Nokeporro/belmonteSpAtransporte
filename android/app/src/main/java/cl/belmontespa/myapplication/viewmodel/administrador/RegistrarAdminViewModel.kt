package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.NuevaCuenta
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
data class RegistrarAdminUiState(
    val nombre: String = "",
    val correo: String = "",
    val telefono: String = "",
    val password: String = "",
    val cuenta: Cuenta? = null,
    val cargando: Boolean = true,
    val enviando: Boolean = false,
    val modificado: Boolean = false,
    val error: ErrorApp? = null,
    val aviso: Int? = null,
)

/** Crea otra cuenta de administrador y prepara la contraseña inicial que deberá cambiar al ingresar.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class RegistrarAdminViewModel @JvmOverloads constructor(
    application: Application,
    private val cuentas: CuentaRepository = CuentaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(RegistrarAdminUiState())
    val estado: StateFlow<RegistrarAdminUiState> = _estado.asStateFlow()

    private var cargada = false

    // Lee el perfil de quien registra para comprobar su rol antes de crear otra cuenta.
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
    private fun editar(cambio: RegistrarAdminUiState.() -> RegistrarAdminUiState) =
        _estado.update { it.cambio().copy(modificado = true, error = null, aviso = null) }

    // Los cambios de estos campos solo actualizan el formulario; se guardan cuando se confirma la acción.
    fun escribirNombre(texto: String) = editar { copy(nombre = texto) }
    fun escribirCorreo(texto: String) = editar { copy(correo = texto) }
    fun escribirTelefono(texto: String) = editar { copy(telefono = texto) }
    fun escribirPassword(texto: String) = editar { copy(password = texto) }

    // Valida los datos y el rol administrador; al guardar limpia la contraseña y deja el aviso de éxito.
    fun guardar() {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null, aviso = null) }
        viewModelScope.launch {
            val datos = _estado.value
            val error = capturar(DATOS_INVALIDOS) {
                val nueva = NuevaCuenta(datos.nombre, datos.correo, datos.telefono.ifBlank { null }, datos.password)
                if (datos.cuenta?.rol != Rol.ADMINISTRADOR) throw FalloPantalla(ErrorApp.SinPermiso())
                val errores = Validaciones.administrador(nueva)
                if (errores.isNotEmpty()) throw FalloPantalla(ErrorApp.Validacion(errores))
                val administrador = cuentas.registrarAdministrador(nueva).valor()
                _estado.update {
                    it.copy(
                        password = "", nombre = administrador.nombre, correo = administrador.correo,
                        telefono = administrador.telefono.orEmpty(), modificado = false, aviso = R.string.admin_alta_guardada,
                    )
                }
            }
            _estado.update { it.copy(enviando = false, error = error) }
        }
    }
}
