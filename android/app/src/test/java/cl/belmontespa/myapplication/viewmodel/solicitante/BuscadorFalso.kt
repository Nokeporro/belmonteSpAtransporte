/*
 * Sustituye la búsqueda de direcciones: anota lo que se consulta y responde lo que la prueba indique.
 * Se ejecuta en la JVM, sin arrancar un teléfono ni usar la red.
 */
package cl.belmontespa.myapplication.viewmodel.solicitante

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.repository.api.BuscadorDeLugares
import kotlinx.coroutines.CompletableDeferred

internal class BuscadorFalso(override var disponible: Boolean = true) : BuscadorDeLugares {
    val consultas = mutableListOf<String>()
    var respuestas = mutableMapOf<String, List<Ubicacion>>()
    var fallo: ErrorApp? = null
    // Retiene la respuesta para comprobar qué ocurre mientras la búsqueda sigue en curso.
    var espera: CompletableDeferred<Unit>? = null

    override suspend fun buscar(texto: String): Resultado<List<Ubicacion>> {
        consultas += texto
        espera?.await()
        return fallo?.let { Resultado.Fallo(it) } ?: Resultado.Exito(respuestas[texto].orEmpty())
    }
}
