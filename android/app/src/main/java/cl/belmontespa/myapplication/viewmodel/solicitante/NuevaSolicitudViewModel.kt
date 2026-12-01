package cl.belmontespa.myapplication.viewmodel.solicitante

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.database.DatosDemo
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.NuevaSolicitud
import cl.belmontespa.myapplication.model.NuevoPasajero
import cl.belmontespa.myapplication.model.Region
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.TipoDocumento
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.repository.CatalogoRepository
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.repository.api.BuscadorDeLugares
import cl.belmontespa.myapplication.repository.api.Nominatim
import cl.belmontespa.myapplication.util.Reloj
import cl.belmontespa.myapplication.util.Validaciones
import cl.belmontespa.myapplication.viewmodel.DATOS_INVALIDOS
import cl.belmontespa.myapplication.viewmodel.FalloPantalla
import cl.belmontespa.myapplication.viewmodel.capturar
import cl.belmontespa.myapplication.viewmodel.valor
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val CAMPO_ORIGEN = "origen"
internal const val CAMPO_DESTINO = "destino"
internal const val CAMPO_ORIGEN_COMUNA = "origen.comuna"
internal const val CAMPO_DESTINO_COMUNA = "destino.comuna"
internal const val CAMPO_PASAJERO_NOMBRE = "pasajeroNombre"
internal const val CAMPO_DOCUMENTO = "documento"

// Estado de «Buscar lugar» mientras está abierto, para el origen o el destino.
data class BusquedaDeLugar(
    val esOrigen: Boolean,
    val texto: String = "",
    val buscando: Boolean = false,
    val resultados: List<Ubicacion> = emptyList(),
    val sinResultados: Boolean = false,
    val fallo: Boolean = false,
) {
    val puedeBuscar: Boolean get() = !buscando && texto.isNotBlank()
}

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class NuevaSolicitudUiState(
    val fecha: LocalDate,
    val hora: LocalTime,
    val origen: String = "",
    val destino: String = "",
    val origenLugar: Ubicacion? = null,
    val destinoLugar: Ubicacion? = null,
    val regiones: List<Region> = emptyList(),
    val cargandoRegiones: Boolean = false,
    val conBusqueda: Boolean = false,
    val busqueda: BusquedaDeLugar? = null,
    val vuelo: String = "",
    val pasajeroNombre: String = "",
    val tipoDocumento: TipoDocumento = TipoDocumento.RUT,
    val documento: String = "",
    val pasajeros: List<NuevoPasajero> = emptyList(),
    val lugares: List<Ubicacion> = emptyList(),
    val enviando: Boolean = false,
    val modificado: Boolean = false,
    val error: ErrorApp? = null,
    val aviso: Int? = null,
    val creada: String? = null,
) {
    val origenSinComuna: Boolean get() = origenLugar?.comuna?.isBlank() == true
    val destinoSinComuna: Boolean get() = destinoLugar?.comuna?.isBlank() == true
    val puedeGuardar: Boolean
        get() = pasajeros.isNotEmpty() && origen.isNotBlank() && destino.isNotBlank() && !origenSinComuna && !destinoSinComuna
}

/** Arma una solicitud con fecha, lugares y pasajeros antes de enviarla al repositorio de viajes.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class NuevaSolicitudViewModel @JvmOverloads constructor(
    application: Application,
    private val viajes: ViajeRepository = ViajeRepository(application),
    private val clock: Clock = Reloj.santiago,
    private val lugares: List<Ubicacion> = DatosDemo.lugares,
    private val buscador: BuscadorDeLugares = Nominatim.compartido,
    private val catalogos: CatalogoRepository = CatalogoRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(inicial())
    val estado: StateFlow<NuevaSolicitudUiState> = _estado.asStateFlow()

    private var cargaDeRegiones: Job? = null
    private var consultaDeLugares: Job? = null

    // Propone una salida dentro de tres horas. Con búsqueda disponible no se ofrecen los lugares ficticios.
    private fun inicial(): NuevaSolicitudUiState {
        val propuesta = LocalDateTime.now(clock).plusHours(3).withSecond(0).withNano(0)
        return NuevaSolicitudUiState(
            propuesta.toLocalDate(), propuesta.toLocalTime(),
            lugares = if (buscador.disponible) emptyList() else lugares, conBusqueda = buscador.disponible,
        )
    }

    // Aplica un cambio del formulario, marca que hay datos sin guardar y limpia los avisos anteriores.
    private fun editar(cambio: NuevaSolicitudUiState.() -> NuevaSolicitudUiState) =
        _estado.update { it.cambio().copy(modificado = true, error = null, aviso = null) }

    // Los cambios de estos campos solo actualizan el formulario; se guardan cuando se confirma la acción.
    fun elegirFecha(fecha: LocalDate) = editar { copy(fecha = fecha) }
    fun elegirHora(hora: LocalTime) = editar { copy(hora = hora) }
    fun elegirOrigen(direccion: String) =
        editar { copy(origen = direccion, origenLugar = this.lugares.find { it.direccion == direccion }) }
    fun elegirDestino(direccion: String) =
        editar { copy(destino = direccion, destinoLugar = this.lugares.find { it.direccion == direccion }) }
    fun escribirVuelo(texto: String) = editar { copy(vuelo = texto) }
    fun escribirPasajeroNombre(texto: String) = editar { copy(pasajeroNombre = texto) }
    fun elegirTipoDocumento(tipo: String) = editar { copy(tipoDocumento = TipoDocumento.valueOf(tipo)) }
    fun escribirDocumento(texto: String) = editar { copy(documento = texto) }

    // Abre «Buscar lugar» vacío. No consulta nada hasta que la persona lo pida.
    fun abrirBusqueda(esOrigen: Boolean) {
        consultaDeLugares?.cancel()
        _estado.update { it.copy(busqueda = BusquedaDeLugar(esOrigen)) }
    }

    // Escribir solo cambia el texto: la política de Nominatim prohíbe consultar con cada tecla.
    fun escribirBusqueda(texto: String) = actualizarBusqueda { copy(texto = texto) }

    // Consulta el texto escrito. Mientras hay una consulta en curso se ignoran nuevas peticiones.
    fun buscarLugar() {
        val busqueda = _estado.value.busqueda?.takeIf { it.puedeBuscar } ?: return
        actualizarBusqueda { copy(buscando = true, resultados = emptyList(), sinResultados = false, fallo = false) }
        consultaDeLugares = viewModelScope.launch {
            val resultado = buscador.buscar(busqueda.texto.trim())
            actualizarBusqueda {
                val encontrados = (resultado as? Resultado.Exito)?.valor
                copy(
                    buscando = false, resultados = encontrados.orEmpty(),
                    sinResultados = encontrados?.isEmpty() == true, fallo = encontrados == null,
                )
            }
        }
    }

    // Fija el origen o el destino con el resultado elegido y pide regiones si no trae comuna.
    fun elegirResultado(lugar: Ubicacion) {
        val esOrigen = _estado.value.busqueda?.esOrigen ?: return
        editar {
            if (esOrigen) copy(origen = lugar.direccion, origenLugar = lugar, busqueda = null)
            else copy(destino = lugar.direccion, destinoLugar = lugar, busqueda = null)
        }
        if (lugar.comuna.isBlank()) cargarRegiones()
    }

    fun cerrarBusqueda() {
        consultaDeLugares?.cancel()
        _estado.update { it.copy(busqueda = null) }
    }

    private fun actualizarBusqueda(cambio: BusquedaDeLugar.() -> BusquedaDeLugar) =
        _estado.update { it.copy(busqueda = it.busqueda?.cambio()) }

    // Acepta una comuna únicamente cuando pertenece a la región del catálogo.
    fun corregirComuna(esOrigen: Boolean, region: String, comuna: String) {
        if (_estado.value.regiones.none { it.nombre == region && comuna in it.comunas }) return
        editar {
            if (esOrigen) copy(origenLugar = origenLugar?.copy(comuna = comuna, region = region))
            else copy(destinoLugar = destinoLugar?.copy(comuna = comuna, region = region))
        }
    }

    // Carga el catálogo una sola vez y evita consultas simultáneas por una comuna faltante.
    fun cargarRegiones() {
        if (_estado.value.regiones.isNotEmpty() || cargaDeRegiones?.isActive == true) return
        _estado.update { it.copy(cargandoRegiones = true) }
        cargaDeRegiones = viewModelScope.launch {
            val error = capturar(ErrorApp.Inesperado) {
                val regiones = catalogos.obtenerCatalogos().valor().regiones
                // Al recuperarlos con «Reintentar» se retira su aviso; los demás errores se conservan.
                _estado.update {
                    it.copy(regiones = regiones, error = it.error.takeUnless { e -> e == ErrorApp.CatalogosNoDisponibles })
                }
            }
            _estado.update { it.copy(cargandoRegiones = false, error = error ?: it.error) }
        }
    }

    // Valida nombre y documento, evita repetir pasajeros y limpia los campos después de agregarlos a la lista.
    fun agregarPasajero() {
        val datos = _estado.value
        if (datos.pasajeroNombre.isBlank() || datos.documento.isBlank()) {
            _estado.update { it.copy(aviso = R.string.aviso_campos_obligatorios) }
            return
        }
        val nuevo = NuevoPasajero(datos.tipoDocumento, datos.documento, datos.pasajeroNombre)
        val errores = Validaciones.pasajero(nuevo)
        if (errores.isNotEmpty()) {
            _estado.update {
                it.copy(error = ErrorApp.Validacion(errores.mapKeys { (k, _) -> if (k == "nombre") CAMPO_PASAJERO_NOMBRE else CAMPO_DOCUMENTO }))
            }
            return
        }
        if (datos.pasajeros.any { Validaciones.documento(it.dni) == Validaciones.documento(nuevo.dni) }) {
            _estado.update { it.copy(error = ErrorApp.Validacion(mapOf(CAMPO_DOCUMENTO to "El pasajero ya está en la solicitud."))) }
            return
        }
        _estado.update {
            it.copy(pasajeros = it.pasajeros + nuevo, pasajeroNombre = "", documento = "", modificado = true, error = null)
        }
    }

    // Elimina de la lista en preparación la fila indicada, sin enviar aún una solicitud.
    fun quitarPasajero(indice: Int) =
        _estado.update { it.copy(pasajeros = it.pasajeros.filterIndexed { i, _ -> i != indice }, modificado = true) }

    // Pasa el pasajero a los campos de edición y retira su fila anterior hasta que se vuelva a agregar.
    fun editarPasajero(indice: Int) {
        val pasajero = _estado.value.pasajeros.getOrNull(indice) ?: return
        _estado.update {
            it.copy(pasajeroNombre = pasajero.nombre, documento = pasajero.dni, tipoDocumento = pasajero.tipoDocumento)
        }
        quitarPasajero(indice)
    }

    // Exige lugares elegidos y comunas completas, arma la solicitud y conserva los errores para corregirla.
    fun guardar() {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null, aviso = null) }
        viewModelScope.launch {
            val datos = _estado.value
            val error = capturar(DATOS_INVALIDOS) {
                val origen = datos.origenLugar
                    ?: throw FalloPantalla(ErrorApp.Validacion(mapOf(CAMPO_ORIGEN to "Selecciona el origen.")))
                val destino = datos.destinoLugar
                    ?: throw FalloPantalla(ErrorApp.Validacion(mapOf(CAMPO_DESTINO to "Selecciona el destino.")))
                val sinComuna = buildMap {
                    if (origen.comuna.isBlank()) put(CAMPO_ORIGEN_COMUNA, "Falta la comuna.")
                    if (destino.comuna.isBlank()) put(CAMPO_DESTINO_COMUNA, "Falta la comuna.")
                }
                if (sinComuna.isNotEmpty()) throw FalloPantalla(ErrorApp.Validacion(sinComuna))
                val solicitud = NuevaSolicitud(
                    LocalDateTime.of(datos.fecha, datos.hora), origen, destino, datos.vuelo.ifBlank { null }, datos.pasajeros,
                )
                val folio = viajes.crearSolicitud(solicitud).valor()
                _estado.update { it.copy(creada = folio) }
            }
            val rechazadas = (error as? ErrorApp.Validacion)?.errores?.keys.orEmpty()
            val sinComunaOrigen = CAMPO_ORIGEN_COMUNA in rechazadas
            val sinComunaDestino = CAMPO_DESTINO_COMUNA in rechazadas
            _estado.update {
                it.copy(
                    enviando = false,
                    modificado = error != null && it.modificado,
                    error = error,
                    origenLugar = if (sinComunaOrigen) it.origenLugar?.copy(comuna = "") else it.origenLugar,
                    destinoLugar = if (sinComunaDestino) it.destinoLugar?.copy(comuna = "") else it.destinoLugar,
                )
            }
            if (sinComunaOrigen || sinComunaDestino) cargarRegiones()
            // El aviso ya está visible. Se recarga la lista para que muestre el viaje si alcanzó a crearse;
            // si la recarga también falla, el aviso se mantiene y «Mis solicitudes» vuelve a consultar al abrirse.
            if (error == ErrorApp.SolicitudSinConfirmar) viajes.refrescarViajes(FiltroViajes())
        }
    }

    // Borra el folio de éxito después de navegar para no abrir el detalle una segunda vez.
    fun consumirCreada() = _estado.update { it.copy(creada = null) }
}
