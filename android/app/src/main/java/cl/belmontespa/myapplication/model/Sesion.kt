// Identidad y permisos de la persona conectada; el token acredita la sesión ante el servidor.
package cl.belmontespa.myapplication.model

// Cada rol determina las pantallas y acciones a las que se tiene acceso.
enum class Rol { SOLICITANTE, ADMINISTRADOR, CONDUCTOR }

data class Sesion(
    val token: String,
    val correo: String,
    val rol: Rol,
    // Hora de vencimiento expresada en milisegundos desde el inicio del tiempo Unix.
    val expiraEn: Long,
)

sealed interface EstadoSesion {
    data object SinSesion : EstadoSesion
    // La contraseña temporal permite entrar solo para cambiarla.
    data class Temporal(val sesion: Sesion) : EstadoSesion
    // La sesión completa permite usar las funciones correspondientes al rol.
    data class Autenticada(val sesion: Sesion) : EstadoSesion
}
