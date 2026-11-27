// Envuelve las llamadas de red para devolver siempre el mismo tipo de resultado a la aplicación.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.Resultado
import kotlinx.coroutines.CancellationException

// Convierte las excepciones en errores de la app, pero respeta la cancelación de tareas.
internal suspend fun <T> intentar(bloque: suspend () -> Resultado<T>): Resultado<T> = try {
    bloque()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Resultado.Fallo(ErrorMapper.aErrorApp(e))
}

// Envuelve un valor recibido correctamente como éxito y reutiliza el tratamiento común de errores.
internal suspend fun <T> llamar(bloque: suspend () -> T): Resultado<T> = intentar { Resultado.Exito(bloque()) }
