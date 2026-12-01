package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Retraso
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.asignable
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.repository.CuentaRepository
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.util.Reloj
import cl.belmontespa.myapplication.viewmodel.errorDeLectura
import java.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Opciones visibles del filtro; TODAS usa null para consultar sin limitar el estado.
enum class FiltroSolicitudes(val estado: EstadoViaje?) {
    PENDIENTES(EstadoViaje.PENDIENTE),
    ASIGNADO(EstadoViaje.ASIGNADO),
    EN_CURSO(EstadoViaje.EN_CURSO),
    FINALIZADO(EstadoViaje.FINALIZADO),
    CANCELADO(EstadoViaje.CANCELADO),
    TODAS(null),
}

// Añade al viaje la información calculada que necesita cada tarjeta de la lista.
data class SolicitudFila(
    val viaje: Viaje,
    val retraso: Retraso?,
    val puedeAsignar: Boolean,
)

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class SolicitudesUiState(
    val filtro: FiltroSolicitudes = FiltroSolicitudes.PENDIENTES,
    val filas: List<SolicitudFila> = emptyList(),
    val cuentasPorAprobar: Int = 0,
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
    // Hay una consulta al servidor sin responder; mantiene visible el indicador de deslizar.
    val actualizando: Boolean = false,
)

/** Mantiene las solicitudes del administrador con filtro, avisos de retraso y cantidad de cuentas por aprobar.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class SolicitudesViewModel @JvmOverloads constructor(
    application: Application,
    private val guardado: SavedStateHandle,
    private val viajes: ViajeRepository = ViajeRepository(application),
    private val cuentas: CuentaRepository = CuentaRepository(application),
    private val clock: Clock = Reloj.santiago,
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(SolicitudesUiState(filtro = filtroGuardado()))
    val estado: StateFlow<SolicitudesUiState> = _estado.asStateFlow()

    private var observacion: Job? = null

    // Conserva la última lista para recalcular retrasos sin necesitar otra consulta.
    private var ultimos: List<Viaje> = emptyList()

    private var consultasEnCurso = 0

    init {
        actualizar()
    }

    // Guarda el filtro elegido para recuperarlo al recrear la pantalla y vuelve a pedir los viajes.
    fun elegirFiltro(filtro: FiltroSolicitudes) {
        if (filtro == _estado.value.filtro) return
        guardado[CLAVE_FILTRO] = filtro.name
        ultimos = emptyList()
        _estado.update { it.copy(filtro = filtro, filas = emptyList(), cargando = true, error = null) }
        observar(filtro)
        viewModelScope.launch { pedirViajes(FiltroViajes(estado = filtro.estado)) }
    }

    // Reinicia la observación y solicita datos recientes junto con el conteo de cuentas pendientes.
    fun actualizar() {
        _estado.update { it.copy(error = null) }
        observar(_estado.value.filtro)
        viewModelScope.launch {
            pedirViajes(FiltroViajes(estado = _estado.value.filtro.estado))
            actualizarCuentasPendientes()
        }
    }

    // Pide los viajes al servidor; el indicador sigue activo mientras quede alguna consulta sin responder.
    private suspend fun pedirViajes(filtro: FiltroViajes) {
        consultasEnCurso++
        _estado.update { it.copy(actualizando = true) }
        val resultado = try {
            viajes.refrescarViajes(filtro)
        } finally {
            consultasEnCurso--
            _estado.update { it.copy(actualizando = consultasEnCurso > 0) }
        }
        avisarSiFalla(resultado)
    }

    // Recalcula los retrasos con la hora actual y actualiza el contador de cuentas por revisar.
    fun alVolverAPrimerPlano() {
        _estado.update { it.copy(filas = filas(ultimos)) }
        viewModelScope.launch { actualizarCuentasPendientes() }
    }

    // Cuenta las solicitudes de cuenta pendientes sin cambiar el filtro de viajes.
    private suspend fun actualizarCuentasPendientes() {
        when (val resultado = cuentas.listarSolicitantesPendientes()) {
            is Resultado.Exito -> _estado.update { it.copy(cuentasPorAprobar = resultado.valor.size) }
            else -> avisarSiFalla(resultado)
        }
    }

    // Escucha la lista del filtro elegido y reemplaza la escucha anterior para evitar duplicados.
    private fun observar(filtro: FiltroSolicitudes) {
        observacion?.cancel()
        observacion = viewModelScope.launch {
            viajes.observarViajes(FiltroViajes(estado = filtro.estado))
                .catch { fallo -> _estado.update { it.copy(cargando = false, error = errorDeLectura(fallo)) } }
                .collect { lista ->
                    ultimos = lista
                    _estado.update { it.copy(filas = filas(lista), cargando = false) }
                }
        }
    }

    // Añade a cada viaje su retraso y si se puede mostrar el botón de asignación.
    private fun filas(lista: List<Viaje>): List<SolicitudFila> = lista.map { viaje ->
        SolicitudFila(
            viaje = viaje,
            retraso = viaje.retraso(clock),
            puedeAsignar = viaje.estado == EstadoViaje.PENDIENTE && viaje.asignable(clock),
        )
    }

    // Convierte un fallo del repositorio en el aviso visible y termina la carga.
    private fun avisarSiFalla(resultado: Resultado<*>) {
        if (resultado is Resultado.Fallo) {
            _estado.update { it.copy(error = resultado.error, cargando = false) }
        }
    }

    // Recupera el filtro guardado; si no existe o ya no es válido comienza en Pendientes.
    private fun filtroGuardado(): FiltroSolicitudes =
        guardado.get<String>(CLAVE_FILTRO)
            ?.let { nombre -> FiltroSolicitudes.entries.firstOrNull { it.name == nombre } }
            ?: FiltroSolicitudes.PENDIENTES

    private companion object {
        const val CLAVE_FILTRO = "filtro"
    }
}
