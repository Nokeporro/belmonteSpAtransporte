// Traduce las operaciones de perfil y administración de cuentas a llamadas al servidor.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.NuevaCuenta
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.dto.AdministradorRequest
import cl.belmontespa.myapplication.repository.dto.LoginRequest
import cl.belmontespa.myapplication.repository.dto.RestablecerPasswordRequest
import cl.belmontespa.myapplication.repository.dto.UsuarioRequest
import cl.belmontespa.myapplication.repository.dto.aCuenta
import cl.belmontespa.myapplication.repository.dto.aModelo
import cl.belmontespa.myapplication.repository.obtener
import cl.belmontespa.myapplication.repository.sinPermiso
import cl.belmontespa.myapplication.util.Validaciones
import kotlinx.coroutines.CancellationException

internal class CuentaRemoto(private val local: SoporteLocal) {
    private val api get() = ApiClient.de(local.sesiones)

    // Combina el perfil común con la empresa si es solicitante.
    suspend fun obtenerPerfil(): Resultado<Cuenta> = intentar {
        val sesion = local.sesion().obtener { return@intentar it }
        val usuario = api.usuario(sesion.correo)
        val solicitante = if (sesion.rol == Rol.SOLICITANTE) api.solicitante(sesion.correo) else null
        Resultado.Exito(usuario.aCuenta(sesion.rol, solicitante))
    }

    // Actualiza el perfil conectado y vuelve a reunir la información específica del solicitante.
    suspend fun actualizarCuentaPropia(nombre: String, telefono: String?): Resultado<Cuenta> = intentar {
        val sesion = local.sesion().obtener { return@intentar it }
        val usuario = api.actualizarUsuario(
            sesion.correo,
            UsuarioRequest(nombre.trim(), sesion.correo, Validaciones.telefono(telefono)?.takeIf { it.isNotBlank() }),
        )
        val solicitante = if (sesion.rol == Rol.SOLICITANTE) api.solicitante(sesion.correo) else null
        Resultado.Exito(usuario.aCuenta(sesion.rol, solicitante))
    }

    // Cambia la clave y vuelve a iniciar sesión para renovar el token con la contraseña nueva.
    suspend fun cambiarPassword(passwordActual: String, passwordNueva: String): Resultado<Unit> = intentar {
        val sesion = local.sesion().obtener { return@intentar it }
        if (sesion.rol == Rol.CONDUCTOR) return@intentar sinPermiso()
        val perfil = api.usuario(sesion.correo)
        api.actualizarUsuario(
            sesion.correo,
            UsuarioRequest(perfil.nombre, sesion.correo, perfil.telefono, password = passwordNueva, passwordActual = passwordActual),
        )
        try {
            val respuesta = api.login(LoginRequest(sesion.correo, passwordNueva))
            local.sesiones.guardar(
                Sesion(respuesta.accessToken, respuesta.correo, Rol.valueOf(respuesta.rol), local.clock.millis() + respuesta.expiresIn * 1000),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Si la clave cambió pero el nuevo acceso falla, obliga a iniciar sesión de nuevo.
            local.sesiones.borrar()
        }
        Resultado.Exito(Unit)
    }

    // Envía solo la contraseña nueva; el servidor no cambia ningún otro dato de la cuenta.
    suspend fun restablecerPassword(correo: String, passwordNueva: String): Resultado<Unit> = llamar {
        api.restablecerPassword(correo, RestablecerPasswordRequest(passwordNueva))
        Unit
    }

    // Pide solo las cuentas que todavía esperan la revisión del administrador.
    suspend fun listarSolicitantesPendientes(): Resultado<List<Solicitante>> = llamar {
        api.solicitantes("PENDIENTE").map { it.aModelo() }
    }

    // Envía la aprobación para el correo normalizado.
    suspend fun aprobarSolicitante(correo: String): Resultado<Solicitante> = llamar {
        api.aprobarSolicitante(Validaciones.correo(correo)).aModelo()
    }

    // Envía el rechazo para el correo normalizado.
    suspend fun rechazarSolicitante(correo: String): Resultado<Solicitante> = llamar {
        api.rechazarSolicitante(Validaciones.correo(correo)).aModelo()
    }

    // Envía los datos del administrador y convierte su respuesta al modelo de cuenta.
    suspend fun registrarAdministrador(cuenta: NuevaCuenta): Resultado<Cuenta> = llamar {
        api.registrarAdministrador(
            AdministradorRequest(
                cuenta.nombre.trim(),
                Validaciones.correo(cuenta.correo),
                Validaciones.telefono(cuenta.telefono)?.takeIf { it.isNotBlank() },
                cuenta.password,
            ),
        ).aCuenta(Rol.ADMINISTRADOR)
    }
}
