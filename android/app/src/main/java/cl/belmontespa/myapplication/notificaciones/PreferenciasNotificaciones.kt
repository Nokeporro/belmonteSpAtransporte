// Conserva el token del teléfono y si ya se solicitó el permiso, independientemente de la sesión de usuario.
package cl.belmontespa.myapplication.notificaciones

import android.content.Context

class PreferenciasNotificaciones(contexto: Context, archivo: String = "notificaciones") : TokenDispositivo {
    private val preferencias = contexto.applicationContext.getSharedPreferences(archivo, Context.MODE_PRIVATE)

    // Devuelve null si todavía no se ha obtenido un token válido.
    override fun leerToken(): String? = preferencias.getString(TOKEN, null)?.takeIf { it.isNotBlank() }

    // No sobrescribe el token conocido con un texto vacío.
    fun guardarToken(token: String) {
        if (token.isNotBlank()) preferencias.edit().putString(TOKEN, token).apply()
    }

    val permisoSolicitado: Boolean get() = preferencias.getBoolean(PERMISO_SOLICITADO, false)

    // Registra de forma persistente que el usuario ya vio la solicitud de permiso.
    fun marcarPermisoSolicitado() {
        preferencias.edit().putBoolean(PERMISO_SOLICITADO, true).apply()
    }

    private companion object {
        const val TOKEN = "token_fcm"
        const val PERMISO_SOLICITADO = "permiso_solicitado"
    }
}
