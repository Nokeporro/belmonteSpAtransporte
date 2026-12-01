// Respuesta común de los repositorios: un valor correcto, un error o un envío guardado para después.
package cl.belmontespa.myapplication.model

sealed interface Resultado<out T> {
    // La operación terminó y su valor ya puede usarse.
    data class Exito<out T>(val valor: T) : Resultado<T>
    // La operación no terminó correctamente y lleva un motivo que la pantalla puede explicar.
    data class Fallo(val error: ErrorApp) : Resultado<Nothing>

    // El cambio aún no fue confirmado por el servidor; está guardado para enviarlo al recuperar conexión.
    data object Encolado : Resultado<Nothing>
}

// Usar tipos de error evita que cada pantalla tenga que interpretar excepciones o códigos HTTP.
sealed interface ErrorApp {
    // Relaciona cada campo del formulario con el mensaje que debe mostrarse junto a él.
    data class Validacion(val errores: Map<String, String>) : ErrorApp

    data object SinConexion : ErrorApp

    data object SesionExpirada : ErrorApp

    data class SinPermiso(val motivo: MotivoSinPermiso = MotivoSinPermiso.GENERAL) : ErrorApp

    data object NoEncontrado : ErrorApp

    // Los datos pueden ser correctos, pero el estado actual impide la operación.
    data class Conflicto(val mensaje: String) : ErrorApp

    data object Inesperado : ErrorApp

    // El envío de una solicitud no respondió a tiempo: el viaje pudo quedar creado en el servidor.
    data object SolicitudSinConfirmar : ErrorApp
}

// Permite ofrecer una salida concreta, como cambiar la clave o esperar aprobación.
enum class MotivoSinPermiso { GENERAL, CUENTA_PENDIENTE, CUENTA_RECHAZADA, CAMBIAR_PASSWORD }
