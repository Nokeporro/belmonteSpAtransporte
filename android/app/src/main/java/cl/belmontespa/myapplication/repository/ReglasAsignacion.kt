// Comprueba si una pareja conductor/vehículo puede atender un viaje.
// Devuelve el primer motivo de rechazo; null significa que la asignación se permite.
package cl.belmontespa.myapplication.repository

import cl.belmontespa.myapplication.model.EstadoViaje
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.abs

// Resume las condiciones de un conductor o vehículo sin cargar sus datos completos.
internal data class ParticipanteAsignacion(
    val activo: Boolean,
    val disponible: Boolean,
    val agendaDeOtrosViajes: List<LocalDateTime>,
    val yaAsignado: Boolean,
)

private const val MINUTOS_ENTRE_VIAJES = 120L

// Al reasignar solo vuelve a exigir disponibilidad y agenda para el participante que cambia.
internal fun conflictoDeAsignacion(
    estado: EstadoViaje,
    fhAgenda: LocalDateTime,
    cantidadPasajeros: Int,
    ahora: LocalDateTime,
    conductor: ParticipanteAsignacion,
    movil: ParticipanteAsignacion,
    capacidad: Int,
    habilitado: Boolean,
): String? {
    if (estado != EstadoViaje.PENDIENTE && estado != EstadoViaje.ASIGNADO) return "El viaje ya no se puede asignar"
    if (ahora.isAfter(fhAgenda.plusHours(1))) return "El viaje está vencido"
    if (cantidadPasajeros == 0) return "El viaje no tiene pasajeros"
    val cambiaConductor = !conductor.yaAsignado
    val cambiaMovil = !movil.yaAsignado
    if (!cambiaConductor && !cambiaMovil) return null
    if (cambiaConductor) {
        if (!conductor.activo) return "El conductor no está activo"
        if (!conductor.disponible) return "El conductor no está disponible"
    }
    if (cambiaMovil) {
        if (!movil.activo) return "El móvil no está activo"
        if (!movil.disponible) return "El móvil no está disponible"
    }
    // Además de estar disponibles, el conductor debe estar autorizado para ese vehículo.
    if (!habilitado) return "El conductor no está habilitado para el móvil"
    if (cambiaMovil && cantidadPasajeros > capacidad) return "Los pasajeros superan la capacidad del móvil"
    if (cambiaConductor && conductor.agendaDeOtrosViajes.any { cercano(fhAgenda, it) }) {
        return "El conductor ya tiene un viaje a menos de 2 horas"
    }
    if (cambiaMovil && movil.agendaDeOtrosViajes.any { cercano(fhAgenda, it) }) {
        return "El móvil ya tiene un viaje a menos de 2 horas"
    }
    return null
}

// Dos agendas chocan si están separadas por menos de dos horas; exactamente dos horas sí se permiten.
private fun cercano(fhAgenda: LocalDateTime, otra: LocalDateTime): Boolean =
    abs(Duration.between(fhAgenda, otra).toMinutes()) < MINUTOS_ENTRE_VIAJES
