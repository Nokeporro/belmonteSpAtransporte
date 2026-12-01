// Reglas de registro del token separadas de Android para poder probar reintentos y permisos.
package cl.belmontespa.myapplication.notificaciones

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.Resultado

enum class ResultadoRegistroToken { LISTO, REINTENTAR }

// Solo registra con una sesión abierta y un token válido; los fallos temporales piden reintentar más tarde.
suspend fun registrarTokenFcm(
    estado: EstadoSesion,
    token: String?,
    enviar: suspend (String) -> Resultado<Unit>,
): ResultadoRegistroToken {
    if (estado !is EstadoSesion.Autenticada || token.isNullOrBlank()) return ResultadoRegistroToken.LISTO
    return when (val resultado = enviar(token)) {
        is Resultado.Exito -> ResultadoRegistroToken.LISTO
        is Resultado.Fallo -> when (resultado.error) {
            // Estos fallos podrían desaparecer al recuperar la red o el servicio.
            ErrorApp.SinConexion, ErrorApp.Inesperado -> ResultadoRegistroToken.REINTENTAR
            // Una sesión inválida o una denegación requieren un cambio de sesión, no repetir el mismo envío sin fin.
            else -> ResultadoRegistroToken.LISTO
        }
        Resultado.Encolado -> ResultadoRegistroToken.REINTENTAR
    }
}

// Android 13 o superior necesita permiso; se pide una vez y solo cuando la función remota está disponible.
internal fun debePedirPermisoNotificaciones(
    estado: EstadoSesion?, modoLocal: Boolean, configurado: Boolean,
    sdk: Int, concedido: Boolean, solicitado: Boolean,
): Boolean = estado is EstadoSesion.Autenticada && !modoLocal && configurado &&
    sdk >= 33 && !concedido && !solicitado
