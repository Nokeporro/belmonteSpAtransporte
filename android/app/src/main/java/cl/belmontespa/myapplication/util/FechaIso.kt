// Formato común de fechas para JSON y base local: año-mes-día, T, hora:minuto:segundo, sin zona.
package cl.belmontespa.myapplication.util

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object FechaIso {
    private val formato = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

    // Escribe una fecha local sin fracciones de segundo.
    fun texto(fechaHora: LocalDateTime): String = formato.format(fechaHora)

    // Lee el formato ISO recibido, incluidas fracciones de segundo cuando vienen del servidor.
    fun leer(texto: String): LocalDateTime = LocalDateTime.parse(texto)
}
