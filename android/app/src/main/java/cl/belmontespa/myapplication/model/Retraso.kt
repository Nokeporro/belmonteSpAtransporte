// Calcula las reglas horarias con un reloj recibido, para que las pruebas puedan fijar la hora.
package cl.belmontespa.myapplication.model

import java.time.Clock
import java.time.LocalDateTime

enum class Retraso { ATRASADO, VENCIDO }

// Solo marca viajes pendientes o asignados: atrasado después de la agenda y vencido después de una hora.
fun Viaje.retraso(clock: Clock): Retraso? {
    if (estado != EstadoViaje.PENDIENTE && estado != EstadoViaje.ASIGNADO) return null
    val ahora = LocalDateTime.now(clock)
    return when {
        ahora > fhAgenda.plusHours(1) -> Retraso.VENCIDO
        ahora > fhAgenda -> Retraso.ATRASADO
        else -> null
    }
}

enum class Inicio { HABILITADO, ANTES_DE_LA_VENTANA, VENCIDO, NO_APLICA }

// La ventana incluye una hora antes y una hora después de la agenda; fuera de un viaje asignado no aplica.
fun ventanaDeInicio(fhAgenda: LocalDateTime, ahora: LocalDateTime): Inicio = when {
    ahora < fhAgenda.minusHours(1) -> Inicio.ANTES_DE_LA_VENTANA
    ahora > fhAgenda.plusHours(1) -> Inicio.VENCIDO
    else -> Inicio.HABILITADO
}

// La ventana incluye una hora antes y una hora después de la agenda; fuera de un viaje asignado no aplica.
fun Viaje.ventanaDeInicio(clock: Clock): Inicio =
    if (estado == EstadoViaje.ASIGNADO) ventanaDeInicio(fhAgenda, LocalDateTime.now(clock)) else Inicio.NO_APLICA

// Es la primera hora a la que se puede ofrecer el botón de inicio.
fun Viaje.disponibleDesde(): LocalDateTime = fhAgenda.minusHours(1)

// Un viaje debe seguir pendiente o asignado, tener pasajeros y no estar vencido.
fun Viaje.asignable(clock: Clock): Boolean =
    (estado == EstadoViaje.PENDIENTE || estado == EstadoViaje.ASIGNADO) &&
        cantidadPasajeros > 0 &&
        retraso(clock) != Retraso.VENCIDO

// El cliente solo cancela antes de vencer, en estado pendiente o asignado.
fun Viaje.cancelablePorSolicitante(ahora: LocalDateTime): Boolean =
    estado in listOf(EstadoViaje.PENDIENTE, EstadoViaje.ASIGNADO) && ahora <= fhAgenda.plusHours(1)
