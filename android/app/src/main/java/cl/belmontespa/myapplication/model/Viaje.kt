// Modelos del dominio de viajes: reúnen los datos que necesitan las pantallas sin depender de Room o HTTP.
package cl.belmontespa.myapplication.model

import java.time.LocalDate
import java.time.LocalDateTime

// Además de la dirección visible guarda coordenadas para el mapa de consulta y la navegación externa.
data class Ubicacion(
    val direccion: String,
    val comuna: String,
    val region: String,
    val latitud: Double,
    val longitud: Double,
)

// La huella identifica al pasajero; una hora de abordaje null indica que aún falta.
data class PasajeroViaje(
    val dniHash: String,
    val nombre: String,
    val fhAbordaje: LocalDateTime?,
)

// Detalle completo del traslado; las fechas y asignaciones opcionales aparecen a medida que avanza.
data class Viaje(
    val folio: String,
    val estado: EstadoViaje,
    val correoSolicitante: String,
    val nombreSolicitante: String,
    val telefonoSolicitante: String?,
    val razonSocial: String,
    val origen: Ubicacion,
    val destino: Ubicacion,
    val fhCreacion: LocalDateTime,
    val fhAgenda: LocalDateTime,
    val fhAsignacion: LocalDateTime?,
    val fhInicio: LocalDateTime?,
    val fhFin: LocalDateTime?,
    val numeroVuelo: String?,
    val cantidadPasajeros: Int,
    val correoConductor: String?,
    val nombreConductor: String?,
    val patenteMovil: String?,
    val hashPago: String?,
    val estadoPago: EstadoPago?,
    val motivo: String?,
    val pasajeros: List<PasajeroViaje>,
    // Representa un cambio solicitado sin red, separado del estado confirmado por el servidor.
    val cambioPendiente: CambioPendiente? = null,
)

// Un valor null deja ese criterio sin filtrar.
data class FiltroViajes(
    val estado: EstadoViaje? = null,
    val fecha: LocalDate? = null,
)

// El documento solo se usa para validar o registrar; luego se trabaja con su huella.
data class NuevoPasajero(
    val tipoDocumento: TipoDocumento,
    val dni: String,
    val nombre: String,
)

// Agrupa el formulario completo antes de crear el viaje y asociar sus pasajeros.
data class NuevaSolicitud(
    val fhAgenda: LocalDateTime,
    val origen: Ubicacion,
    val destino: Ubicacion,
    val numeroVuelo: String?,
    val pasajeros: List<NuevoPasajero>,
)
