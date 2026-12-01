package cl.belmontespa.myapplication.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.repository.AuthRepository
import cl.belmontespa.myapplication.repository.CatalogoRepository
import cl.belmontespa.myapplication.util.Reloj
import java.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Mantiene la sesión visible para toda la app y la da por vencida cuando llega su hora de término.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class SesionViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = AuthRepository(application),
    private val clock: Clock = Reloj.santiago,
    private val catalogos: CatalogoRepository = CatalogoRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow<EstadoSesion?>(null)

    val estado: StateFlow<EstadoSesion?> = _estado.asStateFlow()

    // Referencia a la espera del vencimiento; permite cancelarla cuando se reemplaza o cierra la sesión.
    private var vencimiento: Job? = null

    // Al crear el ViewModel escucha la sesión guardada y prepara el temporizador de cada cambio.
    init {
        // Ejecuta la tarea sin bloquear los botones ni el dibujo; se cancela al terminar la vida del ViewModel.
        viewModelScope.launch {
            authRepository.observarSesion().collect { nuevo ->
                _estado.value = nuevo
                esperarVencimiento(nuevo)
                pedirCatalogos(nuevo)
            }
        }
    }

    // Al entrar o abrir con sesión deja pedidos los catálogos, en una tarea aparte para no retrasar la
    // pantalla de inicio. Si falla no avisa: el formulario que los necesite los vuelve a pedir y lo explica.
    private fun pedirCatalogos(estado: EstadoSesion) {
        if (estado is EstadoSesion.Autenticada) viewModelScope.launch { catalogos.obtenerCatalogos() }
    }

    // Cancela el temporizador anterior y espera hasta que venza la sesión actual.
    private fun esperarVencimiento(estado: EstadoSesion) {
        vencimiento?.cancel()
        val sesion = (estado as? EstadoSesion.Autenticada)?.sesion ?: return
        vencimiento = viewModelScope.launch {
            delay(sesion.expiraEn - clock.millis())
            _estado.value = EstadoSesion.SinSesion
        }
    }

    // Pide al repositorio borrar la sesión; el cambio observado llevará al usuario al acceso.
    fun cerrarSesion() {
        viewModelScope.launch { authRepository.cerrarSesion() }
    }
}
