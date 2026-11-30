package cl.belmontespa.myapplication.viewmodel.solicitante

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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class DetalleSolicitudUiState(
    val viaje: Viaje? = null,
    val pago: Pago? = null,
    val cargandoPago: Boolean = false,
    val errorPago: ErrorApp? = null,
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
)

/** Muestra al solicitante su viaje y carga el pago por separado para poder avisar si solo falla esa consulta.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class DetalleSolicitudViewModel @JvmOverloads constructor(
    application: Application,
    private val viajes: ViajeRepository = ViajeRepository(application),
    private val pagos: PagoRepository = PagoRepository(application),
    private val clock: Clock = Reloj.santiago,
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(DetalleSolicitudUiState())
    val estado: StateFlow<DetalleSolicitudUiState> = _estado.asStateFlow()

    private var folio: String? = null
    private var consulta: Job? = null

    // Refresca el viaje, observa sus cambios y vuelve a consultar el pago asociado sin mezclar ambos errores.
    fun cargar(folio: String, forzar: Boolean = false) {
        if (folio == this.folio && !forzar) return
        this.folio = folio
        consulta?.cancel()
        consulta = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null, viaje = null, pago = null) }
            val error = capturar(ErrorApp.Inesperado) {
                viajes.refrescarViaje(folio).valor()
                _estado.update { it.copy(cargando = false) }
                viajes.observarViaje(folio).collectLatest { viaje ->
                    _estado.update {
                        it.copy(
                            viaje = viaje, cargando = false, pago = null, errorPago = null,
                            cargandoPago = viaje?.hashPago != null,
                            error = if (viaje == null) ErrorApp.NoEncontrado else null,
                        )
                    }
                    val resultado = viaje?.hashPago?.let { hash ->
                        try {
                            pagos.obtenerPago(hash)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            Resultado.Fallo(ErrorApp.Inesperado)
                        }
                    }
                    _estado.update {
                        it.copy(
                            pago = (resultado as? Resultado.Exito)?.valor,
                            cargandoPago = false,
                            errorPago = when (resultado) {
                                is Resultado.Fallo -> resultado.error
                                Resultado.Encolado -> ErrorApp.Inesperado
                                else -> null
                            },
                        )
                    }
                }
            }
            _estado.update { it.copy(cargando = false, error = error ?: it.error) }
        }
    }

    // Repite la carga del registro actual aunque su identificador no haya cambiado.
    fun reintentar() {
        folio?.let { cargar(it, forzar = true) }
    }

    // Actualiza la información que puede haber cambiado mientras la pantalla no estaba visible.
    fun alVolverAPrimerPlano() {
        if (!_estado.value.cargando) reintentar()
    }

    // Usa el reloj compartido de la app para evaluar las reglas con la misma hora que el resto de la pantalla.
    fun ahora(): LocalDateTime = LocalDateTime.now(clock)
}
