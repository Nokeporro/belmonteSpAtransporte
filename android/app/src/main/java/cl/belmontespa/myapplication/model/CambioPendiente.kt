// Representa un cambio del conductor que aún espera confirmación del servidor.
package cl.belmontespa.myapplication.model

data class CambioPendiente(
    val estadoDestino: EstadoViaje,
    // Un conflicto requiere revisión de la persona y no debe mostrarse como cambio confirmado.
    val enConflicto: Boolean = false,
    val mensajeError: String? = null,
)

// Muestra provisionalmente el estado solicitado si no hay conflicto; conserva el estado confirmado cuando sí lo hay.
fun Viaje.vigente(): Viaje {
    val cambio = cambioPendiente?.takeUnless { it.enConflicto } ?: return this
    return copy(estado = cambio.estadoDestino)
}
