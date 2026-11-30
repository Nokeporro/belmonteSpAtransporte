// Contrato de búsqueda de direcciones para poder usar Google Places o un sustituto en pruebas.
package cl.belmontespa.myapplication.lugares

import android.content.Context
import android.content.Intent
import cl.belmontespa.myapplication.model.Resultado

// Cancelar es una decisión del usuario y no debe mostrarse como fallo de la búsqueda.
sealed interface ResultadoDeBusqueda {
    data class Elegido(val placeId: String) : ResultadoDeBusqueda

    data object Cancelado : ResultadoDeBusqueda

    data object Fallido : ResultadoDeBusqueda
}

interface ServicioDeLugares {
    val disponible: Boolean

    // Prepara la pantalla externa de búsqueda que Android abrirá.
    fun intentDeBusqueda(contexto: Context): Intent

    // Distingue una selección real de una cancelación o un error.
    fun resultadoDeBusqueda(codigo: Int, datos: Intent?): ResultadoDeBusqueda

    // Descarga los datos completos del lugar elegido usando su identificador.
    suspend fun obtener(placeId: String): Resultado<LugarCrudo>
}
