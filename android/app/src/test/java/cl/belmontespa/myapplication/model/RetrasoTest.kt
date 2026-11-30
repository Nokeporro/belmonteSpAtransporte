/*
 * Comprueba las diferencias entre viaje a tiempo, atrasado y vencido.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.model

import cl.belmontespa.myapplication.view.components.EtiquetaCalculada
import cl.belmontespa.myapplication.view.components.etiquetaCalculada
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RetrasoTest {

    private val zona = ZoneId.of("America/Santiago")
    private val fhAgenda = LocalDateTime.of(2026, 10, 28, 14, 30)

    private fun relojA(minutos: Long, agenda: LocalDateTime = fhAgenda): Clock =
        // Fija la hora de este escenario para repetir exactamente las mismas condiciones de vigencia y horarios.
        Clock.fixed(agenda.plusMinutes(minutos).atZone(zona).toInstant(), zona)

    private fun viaje(
        estado: EstadoViaje = EstadoViaje.ASIGNADO,
        agenda: LocalDateTime = fhAgenda,
        pasajeros: Int = 0,
    ): Viaje = viajeDePrueba(fhAgenda = agenda, estado = estado, cantidadPasajeros = pasajeros)

    @Test
    fun unMinutoAntesDeLaVentanaNoPuedeIniciarse() {
        val v = viaje()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(Inicio.ANTES_DE_LA_VENTANA, v.ventanaDeInicio(relojA(-61)))
        assertNull(v.retraso(relojA(-61)))
    }

    @Test
    fun laVentanaSeAbreUnaHoraAntesYIncluyeElExtremo() {
        val v = viaje()
        assertEquals(Inicio.HABILITADO, v.ventanaDeInicio(relojA(-60)))
        assertEquals(Inicio.HABILITADO, v.ventanaDeInicio(relojA(-59)))
        assertNull(v.retraso(relojA(-60)))
    }

    @Test
    fun laVentanaDeInicioDistingueAntesDentroYVencidoConAmbosBordesDentro() {
        fun en(minutos: Long) = ventanaDeInicio(fhAgenda, fhAgenda.plusMinutes(minutos))

        assertEquals(Inicio.ANTES_DE_LA_VENTANA, en(-61))
        assertEquals(Inicio.HABILITADO, en(-60))
        assertEquals(Inicio.HABILITADO, en(0))
        assertEquals(Inicio.HABILITADO, en(60))
        assertEquals(Inicio.VENCIDO, en(61))
        assertEquals(Inicio.ANTES_DE_LA_VENTANA, ventanaDeInicio(fhAgenda, fhAgenda.minusHours(1).minusSeconds(1)))
        assertEquals(Inicio.VENCIDO, ventanaDeInicio(fhAgenda, fhAgenda.plusHours(1).plusSeconds(1)))
    }

    @Test
    fun soloUnViajeAsignadoTieneVentanaDeInicio() {
        assertEquals(Inicio.HABILITADO, viaje().ventanaDeInicio(relojA(0)))
        for (estado in EstadoViaje.entries.filter { it != EstadoViaje.ASIGNADO }) {
            assertEquals(estado.name, Inicio.NO_APLICA, viaje(estado = estado).ventanaDeInicio(relojA(0)))
        }
    }

    @Test
    fun antesDeLaHoraAgendadaYEnPuntoNoHayRetraso() {
        val v = viaje()
        assertNull(v.retraso(relojA(-1)))
        assertNull(v.retraso(relojA(0)))
        assertEquals(Inicio.HABILITADO, v.ventanaDeInicio(relojA(-1)))
        assertEquals(Inicio.HABILITADO, v.ventanaDeInicio(relojA(0)))
    }

    @Test
    fun unMinutoDespuesDeLaHoraAgendadaEstaAtrasadoYAunPuedeIniciarse() {
        val v = viaje()
        assertEquals(Retraso.ATRASADO, v.retraso(relojA(1)))
        assertEquals(Inicio.HABILITADO, v.ventanaDeInicio(relojA(1)))
    }

    @Test
    fun alCumplirseUnaHoraSigueAtrasadoYLaVentanaIncluyeElExtremo() {
        val v = viaje()
        assertEquals(Retraso.ATRASADO, v.retraso(relojA(60)))
        assertEquals(Inicio.HABILITADO, v.ventanaDeInicio(relojA(60)))
    }

    @Test
    fun unMinutoDespuesDeLaHoraDeCierreEstaVencidoYFueraDeLaVentana() {
        val v = viaje()
        assertEquals(Retraso.VENCIDO, v.retraso(relojA(61)))
        assertEquals(Inicio.VENCIDO, v.ventanaDeInicio(relojA(61)))
    }

    @Test
    fun unViajePendienteTambienPuedeLlevarRetraso() {
        val v = viaje(EstadoViaje.PENDIENTE)
        assertNull(v.retraso(relojA(0)))
        assertEquals(Retraso.ATRASADO, v.retraso(relojA(30)))
        assertEquals(Retraso.VENCIDO, v.retraso(relojA(90)))
    }

    @Test
    fun soloPendienteYAsignadoLlevanRetraso() {
        listOf(EstadoViaje.EN_CURSO, EstadoViaje.FINALIZADO, EstadoViaje.CANCELADO).forEach { estado ->
            val v = viaje(estado)
            assertNull(estado.name, v.retraso(relojA(30)))
            assertNull(estado.name, v.retraso(relojA(180)))
        }
    }

    @Test
    fun cruzaLaMedianocheConAritmeticaCivil() {
        val noche = LocalDateTime.of(2026, 10, 28, 23, 30)
        val v = viaje(agenda = noche)
        assertEquals(Retraso.ATRASADO, v.retraso(relojA(50, noche)))
        assertEquals(Retraso.ATRASADO, v.retraso(relojA(60, noche)))
        assertEquals(Retraso.VENCIDO, v.retraso(relojA(61, noche)))
        assertEquals(LocalDateTime.of(2026, 10, 28, 22, 30), v.disponibleDesde())
    }

    @Test
    fun disponibleDesdeEsUnaHoraAntesDeLaAgenda() {
        assertEquals(LocalDateTime.of(2026, 10, 28, 13, 30), viaje().disponibleDesde())
    }

    @Test
    fun seAsignaUnViajePendienteConPasajerosQueNoEstaVencido() {
        val v = viaje(EstadoViaje.PENDIENTE, pasajeros = 2)
        assertTrue(v.asignable(relojA(-600)))
        assertTrue(v.asignable(relojA(1)))
        assertTrue(v.asignable(relojA(60)))
        assertFalse(v.asignable(relojA(61)))
    }

    @Test
    fun sinPasajerosNoSeAsigna() {
        assertFalse(viaje(EstadoViaje.PENDIENTE, pasajeros = 0).asignable(relojA(-600)))
    }

    @Test
    fun tambienSePuedeReasignarUnViajeAsignadoPeroNoLosDemasEstados() {
        assertTrue(viaje(EstadoViaje.ASIGNADO, pasajeros = 2).asignable(relojA(0)))
        listOf(EstadoViaje.EN_CURSO, EstadoViaje.FINALIZADO, EstadoViaje.CANCELADO).forEach { estado ->
            assertFalse(estado.name, viaje(estado, pasajeros = 2).asignable(relojA(0)))
        }
    }

    @Test
    fun cadaRetrasoTieneSuChip() {
        assertEquals(EtiquetaCalculada.ATRASADO, Retraso.ATRASADO.etiquetaCalculada)
        assertEquals(EtiquetaCalculada.VENCIDO, Retraso.VENCIDO.etiquetaCalculada)
    }
}
