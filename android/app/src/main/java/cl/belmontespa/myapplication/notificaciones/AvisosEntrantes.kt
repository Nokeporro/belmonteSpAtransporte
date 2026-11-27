// Canal interno para que las pantallas abiertas se enteren de un aviso nuevo sin esperar a tocarlo.
package cl.belmontespa.myapplication.notificaciones

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object AvisosEntrantes {
    // Guarda como máximo ocho eventos pendientes; si se llena, descarta el más antiguo.
    private val avisos = MutableSharedFlow<AvisoPush>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    // Los consumidores pueden escuchar los eventos, pero no escribir directamente en el canal.
    val flujo: SharedFlow<AvisoPush> = avisos.asSharedFlow()

    // Intenta entregar el evento sin detener el servicio que recibe el mensaje.
    fun publicar(aviso: AvisoPush) {
        avisos.tryEmit(aviso)
    }
}
