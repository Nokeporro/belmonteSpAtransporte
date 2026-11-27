/*
 * Ofrece un reloj de pruebas cuya hora se puede mover a mano. Sirve para simular vencimientos y
 * ventanas horarias sin esperar tiempo real.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 */
package cl.belmontespa.myapplication

import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

// La prueba puede cambiar ahora para atravesar un límite horario sin esperar tiempo real.
internal class RelojMovil(var ahora: LocalDateTime, private val zona: ZoneId) : Clock() {
    override fun getZone(): ZoneId = zona
    // Este reloj simplificado conserva su zona original aunque el llamador pida otra.
    override fun withZone(zone: ZoneId?): Clock = this
    // Convierte la fecha y hora elegida a un instante usando la zona definida al crear el reloj.
    override fun instant(): Instant = ahora.atZone(zona).toInstant()
}
