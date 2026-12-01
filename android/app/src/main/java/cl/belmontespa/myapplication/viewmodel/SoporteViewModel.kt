package cl.belmontespa.myapplication.viewmodel

import android.database.SQLException
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Resultado
import kotlinx.coroutines.CancellationException

// Permite salir de una operación de pantalla llevando un error conocido de la app.
internal class FalloPantalla(val error: ErrorApp) : RuntimeException()

// Extrae un resultado correcto; si hubo un fallo lo entrega a capturar mediante FalloPantalla.
internal fun <T> Resultado<T>.valor(): T = when (this) {
    is Resultado.Exito -> valor
    is Resultado.Fallo -> throw FalloPantalla(error)
    Resultado.Encolado -> throw FalloPantalla(ErrorApp.Conflicto("El cambio está pendiente de sincronizar."))
}

// Mensaje de respaldo para una operación de formulario que no pudo completar sus datos.
internal val DATOS_INVALIDOS = ErrorApp.Validacion(mapOf("datos" to "Revisa los datos ingresados."))

// Ejecuta una operación y devuelve un error presentable; la cancelación de una tarea siempre se propaga.
internal suspend fun capturar(ante: ErrorApp, bloque: suspend () -> Unit): ErrorApp? = try {
    bloque()
    null
// Cancelar una pantalla no se convierte en un error: se deja terminar la tarea cancelada.
} catch (e: CancellationException) {
    throw e
} catch (e: FalloPantalla) {
    e.error
} catch (_: SQLException) {
    ErrorApp.DatosLocales
} catch (_: Exception) {
    ante
}

// Un fallo al leer lo guardado en el teléfono se distingue de cualquier otro problema.
internal fun errorDeLectura(fallo: Throwable): ErrorApp =
    if (fallo is SQLException) ErrorApp.DatosLocales else ErrorApp.Inesperado
