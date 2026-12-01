package cl.belmontespa.myapplication.viewmodel.conductor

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
import cl.belmontespa.myapplication.model.disponibleDesde
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.model.vigente
import cl.belmontespa.myapplication.notificaciones.AvisoPush
import cl.belmontespa.myapplication.notificaciones.AvisosEntrantes
import cl.belmontespa.myapplication.notificaciones.TipoAviso
import cl.belmontespa.myapplication.repository.CuentaRepository
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.util.Reloj
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos de una tarjeta de agenda, incluido si aún es demasiado temprano para iniciar.
data class ViajeFila(
    val viaje: Viaje,
    val retraso: Retraso?,
    val antesDeLaVentana: Boolean,
)

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class MisViajesUiState(
    val fecha: LocalDate,
    val hoy: LocalDate,
    val conductor: String? = null,
    val filas: List<ViajeFila> = emptyList(),
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
    val sinConexion: Boolean = false,
    // Hay una consulta al servidor sin responder; mantiene visible el indicador de deslizar.
    val actualizando: Boolean = false,
) {
    val esHoy: Boolean get() = fecha == hoy
    val bannerSinConexion: Boolean get() = sinConexion && filas.any { it.viaje.cambioPendiente?.enConflicto == false }
}

/** Mantiene la agenda del conductor por fecha, con retrasos, cambios pendientes y refrescos por notificación.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class MisViajesViewModel @JvmOverloads constructor(
    application: Application,
    private val guardado: SavedStateHandle,
    private val viajes: ViajeRepository = ViajeRepository(application),
    private val cuentas: CuentaRepository = CuentaRepository(application),
    private val clock: Clock = Reloj.santiago,
    private val avisos: Flow<AvisoPush> = AvisosEntrantes.flujo,
) : AndroidViewModel(application) {

    // null significa seguir mostrando hoy, incluso cuando cambie el día.
    private var fechaElegida: LocalDate? = fechaGuardada()

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(
        LocalDate.now(clock).let { hoy -> MisViajesUiState(fecha = fechaElegida ?: hoy, hoy = hoy) },
    )
    val estado: StateFlow<MisViajesUiState> = _estado.asStateFlow()

    private var observacion: Job? = null

    // Conserva los viajes para recalcular los avisos al volver a primer plano.
    private var ultimos: List<Viaje> = emptyList()

    private var consultasEnCurso = 0

    init {
        actualizar()
        cargarNombre()
        viewModelScope.launch {
            avisos.collect { aviso ->
                if (aviso.tipo == TipoAviso.VIAJE || aviso.tipo == TipoAviso.AGENDA) {
                    pedirViajes()
                }
            }
        }
    }

    // Guarda una fecha distinta de hoy y reinicia la agenda con ese filtro.
    fun elegirFecha(fecha: LocalDate) {
        val nueva = fecha.takeUnless { it == _estado.value.hoy }
        if (nueva == fechaElegida) return
        fechaElegida = nueva
        if (nueva == null) guardado.remove<String>(CLAVE_FECHA) else guardado[CLAVE_FECHA] = nueva.toString()
        empezarDeNuevo()
    }

    // Escucha la agenda guardada y solicita una versión reciente al servidor.
    fun actualizar() {
        _estado.update { it.copy(error = null) }
        observar()
        viewModelScope.launch { pedirViajes() }
    }

    // Pide la agenda al servidor; el indicador sigue activo mientras quede alguna consulta sin responder.
    private suspend fun pedirViajes() {
        consultasEnCurso++
        _estado.update { it.copy(actualizando = true) }
        val resultado = try {
            viajes.refrescarViajes(filtro())
        } finally {
            consultasEnCurso--
            _estado.update { it.copy(actualizando = consultasEnCurso > 0) }
        }
        avisarSiFalla(resultado)
    }

    // Detecta el cambio de día y recalcula los avisos de hora al volver a la app.
    fun alVolverAPrimerPlano() {
        val hoy = LocalDate.now(clock)
        if (hoy != _estado.value.hoy) {
            _estado.update { it.copy(hoy = hoy) }
            empezarDeNuevo()
        } else {
            _estado.update { it.copy(filas = filas(ultimos)) }
        }
    }

    // Vacía las filas de la fecha anterior antes de observar y actualizar la nueva agenda.
    private fun empezarDeNuevo() {
        ultimos = emptyList()
        _estado.update {
            it.copy(fecha = fechaElegida ?: it.hoy, filas = emptyList(), cargando = true, error = null)
        }
        observar()
        viewModelScope.launch { pedirViajes() }
    }

    // Construye el filtro con la fecha que se está mostrando.
    private fun filtro() = FiltroViajes(fecha = _estado.value.fecha)

    // Escucha viajes locales y retira el aviso de conexión cuando los pendientes terminan de sincronizar.
    private fun observar() {
        observacion?.cancel()
        observacion = viewModelScope.launch {
            viajes.observarViajes(filtro())
                .catch { _estado.update { it.copy(cargando = false, error = ErrorApp.Inesperado) } }
                .collect { lista ->
                    val sincronizado = ultimos.any { it.cambioPendiente?.enConflicto == false } && lista.none { it.cambioPendiente?.enConflicto == false }
                    ultimos = lista
                    _estado.update {
                        val base = if (sincronizado && it.error == ErrorApp.SinConexion) it.copy(error = null, sinConexion = false) else it
                        base.copy(filas = filas(lista), cargando = false)
                    }
                }
        }
    }

    // Añade a cada viaje su retraso y la indicación de que aún no abre la ventana de inicio.
    private fun filas(lista: List<Viaje>): List<ViajeFila> {
        val ahora = LocalDateTime.now(clock)
        return lista.map { viaje ->
            val vigente = viaje.vigente()
            ViajeFila(
                viaje = viaje,
                retraso = vigente.retraso(clock),
                antesDeLaVentana = vigente.estado == EstadoViaje.ASIGNADO && ahora < vigente.disponibleDesde(),
            )
        }
    }

    // Obtiene el nombre del conductor desde su perfil para mostrarlo en la agenda.
    private fun cargarNombre() {
        viewModelScope.launch {
            val perfil = cuentas.obtenerPerfil()
            if (perfil is Resultado.Exito) _estado.update { it.copy(conductor = perfil.valor.nombre) }
        }
    }

    // Muestra el fallo de actualización y recuerda si se debió a falta de conexión.
    private fun avisarSiFalla(resultado: Resultado<*>) {
        if (resultado is Resultado.Fallo) {
            _estado.update { it.copy(error = resultado.error, cargando = false, sinConexion = resultado.error == ErrorApp.SinConexion) }
        } else {
            _estado.update { it.copy(sinConexion = false) }
        }
    }

    // Lee la fecha guardada y la ignora si no tiene un formato válido.
    private fun fechaGuardada(): LocalDate? =
        guardado.get<String>(CLAVE_FECHA)?.let { texto -> runCatching { LocalDate.parse(texto) }.getOrNull() }

    private companion object {
        const val CLAVE_FECHA = "fecha"
    }
}
