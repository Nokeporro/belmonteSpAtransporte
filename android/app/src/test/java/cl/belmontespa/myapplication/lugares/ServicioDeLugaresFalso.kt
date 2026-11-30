/*
 * Simula el buscador de lugares con respuestas controladas, sin conectarse a Google Places.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 */
package cl.belmontespa.myapplication.lugares

import android.content.Context
import android.content.Intent
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Resultado

internal class ServicioDeLugaresFalso(override var disponible: Boolean = true) : ServicioDeLugares {
    // Cada identificador apunta al lugar que devolverá la búsqueda simulada.
    val lugares = mutableMapOf<String, LugarCrudo>()
    // Registra qué identificadores se pidieron para revisar si el ViewModel consultó el lugar correcto.
    val consultas = mutableListOf<String>()
    var resultado: ResultadoDeBusqueda = ResultadoDeBusqueda.Cancelado
    var fallo: ErrorApp? = null

    // La JVM no abre pantallas de Android; invocar esta ruta indica que la prueba está usando el camino equivocado.
    override fun intentDeBusqueda(contexto: Context): Intent = error("No se usa en las pruebas JVM.")

    // Devuelve el resultado que la prueba preparó, incluida una cancelación del usuario.
    override fun resultadoDeBusqueda(codigo: Int, datos: Intent?): ResultadoDeBusqueda = resultado

    // Registra la consulta y devuelve el fallo elegido, el lugar preparado o NoEncontrado.
    override suspend fun obtener(placeId: String): Resultado<LugarCrudo> {
        consultas += placeId
        fallo?.let { return Resultado.Fallo(it) }
        return lugares[placeId]?.let { Resultado.Exito(it) } ?: Resultado.Fallo(ErrorApp.NoEncontrado)
    }
}
