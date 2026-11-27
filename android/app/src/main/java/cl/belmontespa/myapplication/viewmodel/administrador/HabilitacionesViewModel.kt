package cl.belmontespa.myapplication.viewmodel.administrador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Conductor
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Habilitacion
import cl.belmontespa.myapplication.model.Movil
import cl.belmontespa.myapplication.repository.FlotaRepository
import cl.belmontespa.myapplication.viewmodel.DATOS_INVALIDOS
import cl.belmontespa.myapplication.viewmodel.FalloPantalla
import cl.belmontespa.myapplication.viewmodel.capturar
import cl.belmontespa.myapplication.viewmodel.valor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class HabilitacionesUiState(
    val conductores: List<Conductor> = emptyList(),
    val moviles: List<Movil> = emptyList(),
    val habilitaciones: List<Habilitacion> = emptyList(),
    val filtroVehiculo: String = "",
    val filtroConductor: String = "",
    val vehiculo: String = "",
    val conductor: String = "",
    val cargando: Boolean = true,
    val enviando: Boolean = false,
    val modificado: Boolean = false,
    val error: ErrorApp? = null,
    val aviso: Int? = null,
)

/** Gestiona qué conductores pueden usar cada vehículo y permite filtrar esas relaciones.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class HabilitacionesViewModel @JvmOverloads constructor(
    application: Application,
    private val flota: FlotaRepository = FlotaRepository(application),
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(HabilitacionesUiState())
    val estado: StateFlow<HabilitacionesUiState> = _estado.asStateFlow()

    private var origen: String? = null
    private var consulta: Job? = null

    // Carga flota y habilitaciones; en la primera entrada usa la referencia para preseleccionar vehículo o conductor.
    fun cargar(referencia: String, forzar: Boolean = false) {
        if (referencia == origen && !forzar) return
        val primera = origen == null
        origen = referencia
        consulta?.cancel()
        consulta = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            if (primera) {
                val vehiculo = referencia.removePrefix("vehiculo:").takeIf { referencia.startsWith("vehiculo:") }.orEmpty()
                val conductor = referencia.removePrefix("conductor:").takeIf { referencia.startsWith("conductor:") }.orEmpty()
                _estado.update {
                    it.copy(filtroVehiculo = vehiculo, filtroConductor = conductor, vehiculo = vehiculo, conductor = conductor)
                }
            }
            var conductores = emptyList<Conductor>()
            var moviles = emptyList<Movil>()
            var habilitaciones = emptyList<Habilitacion>()
            val error = capturar(ErrorApp.Inesperado) {
                conductores = flota.listarConductores().valor()
                moviles = flota.listarMoviles().valor()
                habilitaciones = leerHabilitaciones()
            }
            _estado.update {
                if (error != null) it.copy(cargando = false, error = error)
                else it.copy(conductores = conductores, moviles = moviles, habilitaciones = habilitaciones, cargando = false)
            }
        }
    }

    // Consulta las relaciones aplicando los filtros actuales; un campo vacío significa sin filtro.
    private suspend fun leerHabilitaciones(): List<Habilitacion> = flota.listarHabilitaciones(
        patente = _estado.value.filtroVehiculo.ifBlank { null },
        correo = _estado.value.filtroConductor.ifBlank { null },
    ).valor()

    // Repite la carga del registro actual aunque su identificador no haya cambiado.
    fun reintentar() {
        origen?.let { cargar(it, forzar = true) }
    }

    // Actualiza el filtro por patente y vuelve a consultar las relaciones.
    fun filtrarPorVehiculo(patente: String) {
        _estado.update { it.copy(filtroVehiculo = patente) }
        releer()
    }

    // Actualiza el filtro por correo y vuelve a consultar las relaciones.
    fun filtrarPorConductor(correo: String) {
        _estado.update { it.copy(filtroConductor = correo) }
        releer()
    }

    // Refresca únicamente las habilitaciones, conservando las listas de vehículos y conductores.
    private fun releer() {
        viewModelScope.launch {
            var lista = emptyList<Habilitacion>()
            val error = capturar(ErrorApp.Inesperado) { lista = leerHabilitaciones() }
            _estado.update { if (error != null) it.copy(error = error) else it.copy(habilitaciones = lista, error = null) }
        }
    }

    fun elegirVehiculo(patente: String) =
        _estado.update { it.copy(vehiculo = patente, modificado = true, error = null, aviso = null) }

    fun elegirConductor(correo: String) =
        _estado.update { it.copy(conductor = correo, modificado = true, error = null, aviso = null) }

    // Exige un vehículo y un conductor activos, guarda su relación y vuelve a leer las habilitaciones.
    fun habilitar() {
        if (_estado.value.enviando) return
        _estado.update { it.copy(enviando = true, error = null, aviso = null) }
        viewModelScope.launch {
            val datos = _estado.value
            val error = capturar(DATOS_INVALIDOS) {
                val errores = buildMap {
                    if (datos.moviles.none { it.patente == datos.vehiculo && it.activo }) put("vehiculo", "Selecciona un vehículo activo.")
                    if (datos.conductores.none { it.correo == datos.conductor && it.activo }) put("conductor", "Selecciona un conductor activo.")
                }
                if (errores.isNotEmpty()) throw FalloPantalla(ErrorApp.Validacion(errores))
                flota.habilitar(datos.vehiculo, datos.conductor).valor()
                val lista = leerHabilitaciones()
                _estado.update { it.copy(habilitaciones = lista, aviso = R.string.habilitacion_guardada, modificado = false) }
            }
            _estado.update { it.copy(enviando = false, error = error) }
        }
    }
}
