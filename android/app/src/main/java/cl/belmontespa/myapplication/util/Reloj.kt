// Reloj compartido para calcular las reglas del negocio con la hora de Santiago.
package cl.belmontespa.myapplication.util

import java.time.Clock
import java.time.ZoneId

object Reloj {
    // La zona se identifica por nombre para que Java aplique sus cambios de horario configurados.
    val santiago: Clock = Clock.system(ZoneId.of("America/Santiago"))
}
