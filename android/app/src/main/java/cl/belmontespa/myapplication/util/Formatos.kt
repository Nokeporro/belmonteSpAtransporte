// Prepara fechas, montos y códigos para lectura humana; no cambia los valores guardados.
package cl.belmontespa.myapplication.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatos {

    private val localeChile = Locale.forLanguageTag("es-CL")

    private val formatoLista =
        DateTimeFormatter.ofPattern("dd-MM · HH:mm", localeChile)

    private val formatoDetalle =
        DateTimeFormatter.ofPattern("dd-MM-yyyy · HH:mm", localeChile)

    private val formatoFecha =
        DateTimeFormatter.ofPattern("dd-MM-yyyy", localeChile)

    private val formatoHora =
        DateTimeFormatter.ofPattern("HH:mm", localeChile)

    private val telefonoNormalizado = Regex("""^\+56[0-9]{9}$""")

    // Usa un texto corto sin año para las tarjetas de una lista.
    fun fechaHoraLista(fechaHora: LocalDateTime): String =
        formatoLista.format(fechaHora)

    // Incluye el año para el detalle completo del viaje.
    fun fechaHoraDetalle(fechaHora: LocalDateTime): String =
        formatoDetalle.format(fechaHora)

    // Presenta una fecha como día-mes-año.
    fun fecha(fecha: LocalDate): String =
        formatoFecha.format(fecha)

    // Presenta solo hora y minutos en formato de 24 horas.
    fun hora(fechaHora: LocalDateTime): String =
        formatoHora.format(fechaHora)

    // Añade símbolo de pesos y puntos de miles; los montos de la app son enteros.
    fun monto(pesos: Int): String =
        "$" + conPuntosDeMiles(pesos.toString())

    // Agrupa los dígitos y separa el verificador con guion para facilitar la lectura.
    fun rut(rut: String): String {
        val limpio = rut.replace(".", "").replace("-", "").uppercase()
        if (limpio.length < 2) return rut

        return conPuntosDeMiles(limpio.dropLast(1)) + "-" + limpio.last()
    }

    // Separa visualmente un teléfono chileno normalizado; conserva sin cambios otros formatos.
    fun telefono(telefono: String): String {
        if (!telefonoNormalizado.matches(telefono)) return telefono

        val numero = telefono.removePrefix("+56")

        return "+56 ${numero.substring(0, 1)} " +
            "${numero.substring(1, 5)} ${numero.substring(5)}"
    }

    // Agrupa el código en bloques de cuatro caracteres para copiarlo sin perderse.
    fun codigoAbordaje(codigo: String): String =
        codigo
            .filterNot { it.isWhitespace() }
            .uppercase()
            .chunked(4)
            .joinToString(" ")

    // Agrupa desde la derecha para que funcione con cualquier cantidad de dígitos.
    private fun conPuntosDeMiles(digitos: String): String =
        digitos.reversed().chunked(3).joinToString(".").reversed()
}
