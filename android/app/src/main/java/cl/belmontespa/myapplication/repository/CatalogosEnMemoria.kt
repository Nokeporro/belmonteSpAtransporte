// Conserva en memoria los catálogos de la sesión abierta. En el servidor solo cambian con una
// migración, así que basta pedirlos una vez por sesión.
package cl.belmontespa.myapplication.repository

import cl.belmontespa.myapplication.model.Catalogos
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.session.SesionStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Es una sola para toda la app, porque cada formulario crea su propio CatalogoRepository.
internal object CatalogosEnMemoria {
    // La consulta en camino retiene el turno: quien llega mientras tanto la espera en vez de hacer otra.
    private val turno = Mutex()
    private var guardados: Guardados? = null

    private class Guardados(val sesiones: SesionStore, val token: String, val catalogos: Catalogos)

    // Entrega los de la sesión actual o los pide. Solo guarda los éxitos: tras un fallo se consulta de nuevo.
    suspend fun obtener(sesiones: SesionStore, pedir: suspend () -> Resultado<Catalogos>): Resultado<Catalogos> =
        turno.withLock {
            val token = (sesiones.estado.first() as? EstadoSesion.Autenticada)?.sesion?.token
            val vigentes = guardados?.takeIf { it.sesiones === sesiones && it.token == token }
            if (vigentes != null) return@withLock Resultado.Exito(vigentes.catalogos)
            val resultado = pedir()
            if (token != null && resultado is Resultado.Exito) guardados = Guardados(sesiones, token, resultado.valor)
            resultado
        }
}
