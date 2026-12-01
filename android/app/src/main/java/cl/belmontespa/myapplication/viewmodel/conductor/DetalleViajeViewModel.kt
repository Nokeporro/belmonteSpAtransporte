package cl.belmontespa.myapplication.viewmodel.conductor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.model.Arqueo
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.Inicio
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Retraso
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.arqueo
import cl.belmontespa.myapplication.model.disponibleDesde
import cl.belmontespa.myapplication.model.esDeRed
import cl.belmontespa.myapplication.model.esSinAcceso
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.model.ventanaDeInicio
import cl.belmontespa.myapplication.model.vigente
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.util.Reloj
import cl.belmontespa.myapplication.util.Validaciones
import cl.belmontespa.myapplication.viewmodel.administrador.CAMPO_MOTIVO
import cl.belmontespa.myapplication.viewmodel.errorDeLectura
import java.time.Clock
import java.time.LocalDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class DetalleViajeUiState(
    val cargando: Boolean = true,
    val viaje: Viaje? = null,
    val retraso: Retraso? = null,
    val arqueo: Arqueo? = null,
    val inicio: Inicio = Inicio.NO_APLICA,
    val confirmandoFin: Boolean = false,
    val rechazando: Boolean = false,
    val motivo: String = "",
    val errores: Map<String, String> = emptyMap(),
    val enviando: Boolean = false,
    val error: ErrorApp? = null,
    // Se llena solo cuando la consulta del viaje responde 403 o 404: la pantalla debe volver a su lista.
    val sinAcceso: ErrorApp? = null,
    val rechazado: Boolean = false,
    val sinConexion: Boolean = false,
    // Hay una consulta al servidor sin responder; mantiene visible el indicador de deslizar.
    val actualizando: Boolean = false,
) {
    // El viaje vigente incorpora el estado local pendiente para que la pantalla refleje lo hecho sin conexión.
    val vigente: Viaje? get() = viaje?.vigente()
    private val estado: EstadoViaje? get() = vigente?.estado

    // Distingue un cambio rechazado por el servidor de uno que solo espera conexión.
    val enConflicto: Boolean get() = viaje?.cambioPendiente?.enConflicto == true
    val pendiente: Boolean get() = viaje?.cambioPendiente?.let { !it.enConflicto } == true
    val bannerSinConexion: Boolean get() = sinConexion && pendiente

    // Un conflicto bloquea las acciones hasta descartar el cambio que no se pudo aceptar.
    val conControles: Boolean get() = !enConflicto && (estado == EstadoViaje.ASIGNADO || estado == EstadoViaje.EN_CURSO)
    val puedeIniciar: Boolean get() = inicio == Inicio.HABILITADO && !enviando && !pendiente && !enConflicto
    val puedeFinalizar: Boolean get() = estado == EstadoViaje.EN_CURSO && !enviando && !enConflicto
    val puedeRechazar: Boolean get() = viaje?.estado == EstadoViaje.ASIGNADO && viaje.cambioPendiente == null && !enviando
    val puedeConfirmarRechazo: Boolean get() = puedeRechazar

    val disponibleDesde: LocalDateTime? get() = viaje?.takeIf { inicio == Inicio.ANTES_DE_LA_VENTANA }?.disponibleDesde()
}

/** Coordina las acciones del conductor: finalizar, rechazar y resolver cambios pendientes de sincronizar.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class DetalleViajeViewModel @JvmOverloads constructor(
    application: Application,
    private val viajes: ViajeRepository = ViajeRepository(application),
    private val clock: Clock = Reloj.santiago,
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(DetalleViajeUiState())
    val estado: StateFlow<DetalleViajeUiState> = _estado.asStateFlow()

    private var folio: String? = null
    private var observacion: Job? = null
    // Permite saber si todavía se espera una respuesta antes de mostrar que el viaje no existe.
    private var refrescosEnCurso = 0

    // Cambia al folio indicado y reconstruye la observación del detalle.
    fun cargar(folio: String) {
        if (folio == this.folio) return
        this.folio = folio
        _estado.value = DetalleViajeUiState()
        iniciar()
    }

    // Limpia el error y vuelve a iniciar la observación y la consulta del viaje.
    fun actualizar() {
        _estado.update { it.copy(error = null) }
        iniciar()
    }

    // Recalcula los controles horarios al volver a la pantalla sin tener que modificar el viaje.
    fun alVolverAPrimerPlano() {
        _estado.update { actual -> actual.viaje?.let { actual.derivado(it) } ?: actual }
    }

    // Abre la confirmación solamente si el viaje permite finalizar.
    fun pedirFinalizar() {
        if (_estado.value.puedeFinalizar) _estado.update { it.copy(confirmandoFin = true) }
    }

    // Cierra el diálogo de finalización sin modificar el viaje.
    fun descartarFinalizar() {
        _estado.update { it.copy(confirmandoFin = false) }
    }

    // Solicita Finalizado; el repositorio decide si lo envía o lo deja pendiente por falta de conexión.
    fun confirmarFinalizar() {
        val folio = folio ?: return
        if (!_estado.value.puedeFinalizar) return
        _estado.update { it.copy(enviando = true, confirmandoFin = false, error = null) }
        viewModelScope.launch { terminarEnvio(viajes.cambiarEstado(folio, EstadoViaje.FINALIZADO)) }
    }

    // Descarta un cambio local que entró en conflicto con el servidor.
    fun descartarCambio() {
        val folio = folio ?: return
        val actual = _estado.value
        if (!actual.enConflicto || actual.enviando) return
        _estado.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            val resultado = viajes.descartarCambio(folio)
            // Descartar vuelve a consultar el viaje: un 403 o un 404 allí también saca de la pantalla.
            val error = (resultado as? Resultado.Fallo)?.error
            _estado.update { it.copy(enviando = false, error = error, sinAcceso = error?.takeIf { e -> e.esSinAcceso }) }
        }
    }

    // Abre el formulario de rechazo si la asignación todavía se puede rechazar.
    fun pedirRechazo() {
        if (_estado.value.puedeRechazar) _estado.update { it.copy(rechazando = true) }
    }

    // Guarda el motivo y limpia el error de ese campo.
    fun escribirMotivo(texto: String) {
        _estado.update { it.copy(motivo = texto, errores = it.errores - CAMPO_MOTIVO) }
    }

    // Cierra el rechazo sin enviarlo y quita sus errores de campo.
    fun descartarRechazo() {
        _estado.update { it.copy(rechazando = false, errores = emptyMap()) }
    }

    // Valida el motivo, solicita el rechazo y marca el éxito para volver a la agenda.
    fun confirmarRechazo() {
        val folio = folio ?: return
        val actual = _estado.value
        if (!actual.puedeConfirmarRechazo) return
        Validaciones.motivo(actual.motivo)?.let { error ->
            _estado.update { it.copy(errores = mapOf(CAMPO_MOTIVO to error)) }
            return
        }
        _estado.update { it.copy(enviando = true, rechazando = false, errores = emptyMap(), error = null) }
        viewModelScope.launch {
            val resultado = viajes.rechazar(folio, actual.motivo.trim())
            if (resultado is Resultado.Exito) _estado.update { it.copy(motivo = "", rechazado = true) }
            terminarRechazo(resultado)
        }
    }

    // Reabre el formulario si el servidor rechazó el motivo y separa los demás errores.
    private fun terminarRechazo(resultado: Resultado<Unit>) {
        val error = (resultado as? Resultado.Fallo)?.error
        val deMotivo = (error as? ErrorApp.Validacion)?.errores?.get(CAMPO_MOTIVO)
        if (error is ErrorApp.Validacion && deMotivo != null) {
            val resto = error.errores - CAMPO_MOTIVO
            _estado.update {
                it.copy(
                    enviando = false, rechazando = true, errores = mapOf(CAMPO_MOTIVO to deMotivo),
                    error = ErrorApp.Validacion(resto).takeIf { resto.isNotEmpty() },
                )
            }
        } else {
            terminarEnvio(resultado)
        }
    }

    // Distingue éxito, fallo y cambio en cola; ante un conflicto consulta el estado real otra vez.
    private fun terminarEnvio(resultado: Resultado<Unit>) {
        when (resultado) {
            is Resultado.Exito -> _estado.update { it.copy(enviando = false) }
            is Resultado.Fallo -> {
                _estado.update { it.copy(enviando = false, error = resultado.error) }
                if (resultado.error is ErrorApp.Conflicto) refrescar()
            }
            Resultado.Encolado -> _estado.update { it.copy(enviando = false, sinConexion = true) }
        }
    }

    // Observa el viaje guardado y evita tratar su ausencia inicial como un error mientras llega la consulta.
    private fun iniciar() {
        val folio = folio ?: return
        contarConsulta()
        observacion?.cancel()
        observacion = viewModelScope.launch {
            viajes.observarViaje(folio)
                .catch { fallo -> _estado.update { it.copy(cargando = false, error = errorDeLectura(fallo)) } }
                .collect { viaje ->
                    if (viaje == null) {
                        _estado.update {
                            val sinViaje = it.copy(viaje = null, retraso = null, arqueo = null, inicio = Inicio.NO_APLICA)
                            if (refrescosEnCurso > 0) sinViaje
                            else sinViaje.copy(cargando = false, error = it.error ?: ErrorApp.NoEncontrado)
                        }
                    } else {
                        _estado.update { actual ->
                            val sincronizado = actual.viaje?.cambioPendiente?.enConflicto == false && viaje.cambioPendiente?.enConflicto != false
                            val base = if (sincronizado && actual.error?.esDeRed == true) actual.copy(error = null, sinConexion = false) else actual
                            base.copy(cargando = false).derivado(viaje)
                        }
                    }
                }
        }
        consultar(folio)
    }

    // Cuenta una consulta nueva antes de pedir la actualización del viaje.
    private fun refrescar() {
        val folio = folio ?: return
        contarConsulta()
        consultar(folio)
    }

    private fun contarConsulta() {
        refrescosEnCurso++
        _estado.update { it.copy(actualizando = true) }
    }

    // Mientras llega la primera respuesta, un viaje que aún no está en Room se ve cargando y no como «No encontrado».
    private fun consultar(folio: String) {
        viewModelScope.launch {
            val resultado = viajes.refrescarViaje(folio)
            refrescosEnCurso--
            _estado.update { it.copy(actualizando = refrescosEnCurso > 0) }
            if (resultado is Resultado.Fallo) {
                _estado.update {
                    it.copy(
                        cargando = false, error = resultado.error, sinConexion = resultado.error.esDeRed,
                        sinAcceso = resultado.error.takeIf { error -> error.esSinAcceso },
                    )
                }
            } else {
                val ausente = _estado.value.viaje == null && viajes.observarViaje(folio).catch { }.firstOrNull() == null
                _estado.update {
                    if (ausente) it.copy(cargando = false, error = it.error ?: ErrorApp.NoEncontrado, sinConexion = false)
                    else it.copy(sinConexion = false)
                }
            }
        }
    }

    // Calcula retraso, pasajeros abordados y botones usando el viaje y su posible cambio pendiente.
    private fun DetalleViajeUiState.derivado(viaje: Viaje): DetalleViajeUiState {
        val vigente = viaje.vigente()
        return copy(
            viaje = viaje,
            retraso = vigente.retraso(clock),
            arqueo = viaje.arqueo(),
            inicio = vigente.ventanaDeInicio(clock),
            error = error.takeUnless { it == ErrorApp.NoEncontrado },
        )
    }
}
