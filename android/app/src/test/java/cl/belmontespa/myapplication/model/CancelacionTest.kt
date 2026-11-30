/*
 * Comprueba los estados y horarios que permiten cancelar una solicitud.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.model

import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class CancelacionTest {
    private val agenda = LocalDateTime.of(2026, 10, 23, 14, 30)
    @Test fun pendientesYAsignadosSonCancelablesHastaUnaHoraInclusive() {
        for (estado in listOf(EstadoViaje.PENDIENTE, EstadoViaje.ASIGNADO)) {
            val viaje = viajeDePrueba(agenda, estado = estado)
            // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
            assertTrue(viaje.cancelablePorSolicitante(agenda.minusDays(1)))
            assertTrue(viaje.cancelablePorSolicitante(agenda.plusHours(1)))
            assertFalse(viaje.cancelablePorSolicitante(agenda.plusHours(1).plusNanos(1)))
        }
    }
    @Test fun noSeCancelanViajesEnCursoFinalizadosOCancelados() {
        for (estado in listOf(EstadoViaje.EN_CURSO, EstadoViaje.FINALIZADO, EstadoViaje.CANCELADO)) {
            assertFalse(viajeDePrueba(agenda, estado = estado).cancelablePorSolicitante(agenda))
        }
    }
}
