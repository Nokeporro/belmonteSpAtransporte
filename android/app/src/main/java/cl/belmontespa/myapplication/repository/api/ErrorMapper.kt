// Convierte fallos de red y respuestas HTTP en errores que las pantallas pueden explicar.
package cl.belmontespa.myapplication.repository.api

import android.database.SQLException
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.MotivoSinPermiso
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException

@Serializable
private data class ErrorApi(val message: String? = null)

object ErrorMapper {
    private val json = Json { ignoreUnknownKeys = true }
    private val LINEA_DE_CAMPO = Regex("""^([\w.]+): (.+)$""")

    // Distingue un rechazo del servidor, una conexión fallida y un problema inesperado.
    fun aErrorApp(error: Throwable): ErrorApp = when (error) {
        is HttpException -> desdeHttp(error.code(), error.response()?.errorBody()?.string())
        // Así avisa OkHttp que venció un plazo. Sigue siendo un IOException: la cola de envíos lo reintenta.
        is InterruptedIOException -> ErrorApp.TiempoAgotado
        is IOException -> ErrorApp.SinConexion
        // Cubre los errores de SQLite al guardar lo que respondió el servidor.
        is SQLException -> ErrorApp.DatosLocales
        else -> ErrorApp.Inesperado
    }

    // Lee el mensaje JSON si tiene un formato reconocible; un cuerpo inválido no provoca otro fallo.
    fun mensajeDe(cuerpo: String?): String? =
        cuerpo?.let { runCatching { json.decodeFromString<ErrorApi>(it).message }.getOrNull() }

    // Asocia cada estado HTTP conocido con una respuesta estable de la app.
    fun desdeHttp(codigo: Int, cuerpo: String?): ErrorApp {
        val mensaje = mensajeDe(cuerpo)
        return when (codigo) {
            400 -> ErrorApp.Validacion(campos(mensaje))
            401 -> ErrorApp.SesionExpirada
            403 -> ErrorApp.SinPermiso(motivo(mensaje))
            404 -> ErrorApp.NoEncontrado
            409 -> ErrorApp.Conflicto(mensaje ?: "La operación no se pudo completar.")
            else -> ErrorApp.Inesperado
        }
    }

    // Convierte líneas como campo: motivo en errores de formulario; usa un mensaje general si el formato no coincide.
    private fun campos(mensaje: String?): Map<String, String> {
        val lineas = mensaje?.lines()?.filter { it.isNotBlank() }.orEmpty()
        val encontradas = lineas.mapNotNull { LINEA_DE_CAMPO.matchEntire(it)?.destructured }
        if (lineas.isEmpty() || encontradas.size != lineas.size) {
            return mapOf("datos" to "Revisa los datos ingresados.")
        }
        return encontradas.associate { (campo, motivo) -> campo to motivo }
    }

    // Reconoce el motivo de un 403 para explicar el estado de aprobación de la cuenta.
    private fun motivo(mensaje: String?): MotivoSinPermiso = when {
        mensaje == null -> MotivoSinPermiso.GENERAL
        "espera la aprobación" in mensaje -> MotivoSinPermiso.CUENTA_PENDIENTE
        "no fue aprobada" in mensaje -> MotivoSinPermiso.CUENTA_RECHAZADA
        else -> MotivoSinPermiso.GENERAL
    }
}
