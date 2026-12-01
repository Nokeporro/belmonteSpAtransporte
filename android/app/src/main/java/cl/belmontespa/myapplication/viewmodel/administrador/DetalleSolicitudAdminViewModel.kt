package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Pago
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.repository.PagoRepository
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.util.Reloj
import cl.belmontespa.myapplication.viewmodel.capturar
import cl.belmontespa.myapplication.viewmodel.valor
import java.time.Clock
import java.time.LocalDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class DetalleSolicitudAdminUiState(
    val viaje: Viaje? = null,
    val pago: Pago? = null,
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
    // Se llena solo cuando la consulta del viaje responde 403 o 404: la pantalla debe volver a su lista.
    val sinAcceso: ErrorApp? = null,
    // Hay una consulta al servidor sin responder; mantiene visible el indicador de deslizar.
    val actualizando: Boolean = false,
)

/** Mantiene el detalle administrativo del viaje junto con el pago que tenga asociado.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class DetalleSolicitudAdminViewModel @JvmOverloads constructor(
    application: Application,
    private val viajes: ViajeRepository = ViajeRepository(application),
    private val pagos: PagoRepository = PagoRepository(application),
    private val clock: Clock = Reloj.santiago,
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(DetalleSolicitudAdminUiState())
    val estado: StateFlow<DetalleSolicitudAdminUiState> = _estado.asStateFlow()

    private var folio: String? = null
    private var observacion: Job? = null
    private var consulta: Job? = null

    // Muestra lo guardado mientras consulta al servidor. Al cambiar de viaje empieza de cero; al recargar el
    // mismo conserva en pantalla lo que ya se veía.
    fun cargar(folio: String, forzar: Boolean = false) {
        if (folio == this.folio && !forzar) return
        if (folio != this.folio) _estado.value = DetalleSolicitudAdminUiState()
        this.folio = folio
        observacion?.cancel()
        consulta?.cancel()
        _estado.update { it.copy(error = null, actualizando = true) }
        observacion = observar(folio)
        consulta = consultar(folio)
    }

    // Sigue el viaje guardado y busca de nuevo el pago cuando cambia el viaje.
    private fun observar(folio: String): Job = viewModelScope.launch {
        val fallo = capturar(ErrorApp.Inesperado) {
            viajes.observarViaje(folio).collectLatest { viaje ->
                if (viaje == null) {
                    _estado.update {
                        val vacio = it.copy(viaje = null, pago = null)
                        // Mientras el servidor no responda, que falte en el teléfono no significa que no exista.
                        if (it.actualizando) vacio else vacio.copy(cargando = false, error = it.error ?: ErrorApp.NoEncontrado)
                    }
                    return@collectLatest
                }
                // El viaje se muestra de inmediato, sin esperar la consulta del pago.
                _estado.update {
                    it.copy(
                        viaje = viaje, cargando = false,
                        pago = it.pago?.takeIf { pago -> pago.hash == viaje.hashPago },
                        error = it.error.takeUnless { error -> error == ErrorApp.NoEncontrado },
                    )
                }
                val pago = viaje.hashPago?.let { hash -> (pagos.obtenerPago(hash) as? Resultado.Exito)?.valor }
                // Si la consulta del pago falla, se conserva el que ya se veía.
                if (pago != null) _estado.update { it.copy(pago = pago) }
            }
        }
        if (fallo != null) _estado.update { it.copy(cargando = false, error = fallo) }
    }

    // Pide el viaje al servidor. Sin conexión u otro fallo pasajero, avisa y deja visible lo guardado.
    private fun consultar(folio: String): Job = viewModelScope.launch {
        val fallo = capturar(ErrorApp.Inesperado) { viajes.refrescarViaje(folio).valor() }
        if (fallo is ErrorApp.SinPermiso || fallo == ErrorApp.NoEncontrado) {
            // Sin acceso o sin registro no se muestra lo guardado, aunque siguiera en el teléfono.
            observacion?.cancel()
            _estado.value = DetalleSolicitudAdminUiState(cargando = false, error = fallo, sinAcceso = fallo)
            return@launch
        }
        // Una consulta correcta que no deja el viaje en el teléfono significa que no existe.
        val ausente = fallo == null && viajes.observarViaje(folio).catch { }.firstOrNull() == null
        _estado.update {
            it.copy(
                actualizando = false, cargando = false,
                error = fallo ?: if (ausente) it.error ?: ErrorApp.NoEncontrado else it.error,
            )
        }
    }

    // Repite la carga del registro actual aunque su identificador no haya cambiado.
    fun reintentar() {
        folio?.let { cargar(it, forzar = true) }
    }

    // Usa el reloj compartido de la app para evaluar las reglas con la misma hora que el resto de la pantalla.
    fun ahora(): LocalDateTime = LocalDateTime.now(clock)
}
