// Añade automáticamente el token de sesión a las peticiones privadas.
// Así cada repositorio usa la identidad actual sin copiar esta lógica.
package cl.belmontespa.myapplication.repository.interceptor

import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.session.SesionStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

class AuthInterceptor(private val sesiones: SesionStore) : Interceptor {

    // Deja pasar las rutas públicas, añade Bearer a las privadas y borra una sesión rechazada con 401.
    override fun intercept(chain: Interceptor.Chain): Response {
        val pedido = chain.request()
        if (esPublica(pedido)) return chain.proceed(pedido)
        // OkHttp ejecuta este paso de forma síncrona; se lee la sesión almacenada antes de continuar.
        val sesion = when (val estado = runBlocking { sesiones.estado.first() }) {
            is EstadoSesion.Autenticada -> estado.sesion
            is EstadoSesion.Temporal -> estado.sesion
            EstadoSesion.SinSesion -> null
        }
        val conToken = sesion?.let { pedido.newBuilder().header("Authorization", "Bearer ${it.token}").build() } ?: pedido
        val respuesta = chain.proceed(conToken)
        if (respuesta.code == 401 && sesion != null) runBlocking { sesiones.borrar() }
        return respuesta
    }

    // Solo estas acciones POST pueden enviarse sin credenciales: acceso, registro y abordaje.
    private fun esPublica(pedido: Request): Boolean =
        pedido.method == "POST" && RUTAS_PUBLICAS.any { pedido.url.encodedPath.endsWith(it) }

    private companion object {
        val RUTAS_PUBLICAS = listOf("/api/v1/auth/login", "/api/v1/solicitantes", "/api/v1/abordajes")
    }
}
