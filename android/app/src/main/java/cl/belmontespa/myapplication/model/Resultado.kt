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

    // El servidor no respondió dentro del plazo. No significa que falte la conexión.
    data object TiempoAgotado : ErrorApp

    // El registro no respondió a tiempo: la cuenta pudo quedar creada en el servidor.
    data object RegistroSinConfirmar : ErrorApp

    // No llegaron las opciones que llenan un formulario, por un motivo que reintentar puede resolver.
    data object CatalogosNoDisponibles : ErrorApp

    // La base del teléfono no se pudo leer o escribir.
    data object DatosLocales : ErrorApp

    // No hay conexión y tampoco hay nada guardado que mostrar.
    data object SinDatosGuardados : ErrorApp
}

// Un 403 o un 404 al pedir un viaje: ya no es de esta cuenta o ya no existe, y su pantalla no tiene más que mostrar.
val ErrorApp.esSinAcceso: Boolean get() = this is ErrorApp.SinPermiso || this == ErrorApp.NoEncontrado

// Sin red o sin respuesta a tiempo: en ambos casos se sigue trabajando con lo guardado en el teléfono.
val ErrorApp.esDeRed: Boolean get() = this == ErrorApp.SinConexion || this == ErrorApp.TiempoAgotado

// Permite ofrecer una salida concreta, como esperar la aprobación.
enum class MotivoSinPermiso { GENERAL, CUENTA_PENDIENTE, CUENTA_RECHAZADA }
