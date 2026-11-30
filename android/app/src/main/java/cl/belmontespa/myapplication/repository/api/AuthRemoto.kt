// Realiza en el servidor las operaciones de acceso y guarda el resultado de sesión en el teléfono.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.PasswordTemporal
import cl.belmontespa.myapplication.model.RegistroSolicitante
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.dto.LoginRequest
import cl.belmontespa.myapplication.repository.dto.RecuperarPasswordRequest
import cl.belmontespa.myapplication.repository.dto.SolicitanteRequest
import cl.belmontespa.myapplication.repository.dto.TokenFcmRequest
import cl.belmontespa.myapplication.repository.dto.aModelo
import cl.belmontespa.myapplication.util.Validaciones
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

internal class AuthRemoto(private val local: SoporteLocal) {
    private val api get() = ApiClient.de(local.sesiones)

    // Normaliza el correo, envía el token de avisos y calcula cuándo vencerá la sesión recibida.
    suspend fun iniciarSesion(correo: String, password: String): Resultado<EstadoSesion> = llamar {
        val respuesta = api.login(LoginRequest(Validaciones.correo(correo), password, local.tokenDispositivo.leerToken()))
        val sesion = Sesion(
            respuesta.accessToken,
            respuesta.correo,
            Rol.valueOf(respuesta.rol),
            local.clock.millis() + respuesta.expiresIn * 1000,
        )
        // Al cambiar de cuenta evita mostrar datos guardados por la persona anterior.
        if (local.sesiones.ultimaCuenta.first() != sesion.correo) local.db.viajeDao().borrarCache()
        // Una sesión temporal queda restringida; una sesión completa puede retomar los envíos pendientes.
        if (respuesta.cambioPasswordRequerido) {
            local.sesiones.guardarTemporal(sesion)
            EstadoSesion.Temporal(sesion)
        } else {
            local.sesiones.guardar(sesion)
            if (local.db.operacionPendienteDao().contarDeLaCuenta(sesion.correo) > 0) local.programador.programar()
            EstadoSesion.Autenticada(sesion)
        }
    }

    // Consulta si quedan envíos de otra cuenta antes de permitir cambiar de usuario.
    suspend fun hayCambiosDeOtraCuenta(correo: String): Boolean =
        local.db.operacionPendienteDao().contarDeOtraCuenta(correo.trim()) > 0

    // Envía datos limpios y transforma la respuesta de registro al modelo de la app.
    suspend fun registrarSolicitante(registro: RegistroSolicitante): Resultado<Solicitante> = llamar {
        api.registrarSolicitante(
            SolicitanteRequest(
                nombre = registro.nombre.trim(),
                correo = Validaciones.correo(registro.correo),
                telefono = Validaciones.telefono(registro.telefono)?.takeIf { it.isNotBlank() },
                password = registro.password,
                razonSocial = registro.razonSocial.trim(),
                rutEmpresa = Validaciones.rut(registro.rutEmpresa),
            ),
        ).aModelo()
    }

    // Solicita una contraseña temporal al servidor y conserva su fecha de vencimiento.
    suspend fun recuperarPassword(correo: String): Resultado<PasswordTemporal> = llamar {
        api.recuperarPassword(RecuperarPasswordRequest(Validaciones.correo(correo))).aModelo()
    }

    // Reemplaza en el servidor el token de avisos asociado a la sesión actual.
    suspend fun actualizarTokenFcm(token: String): Resultado<Unit> = llamar { api.tokenFcm(TokenFcmRequest(token)) }

    // Intenta avisar al servidor y después borra sesión y copia de viajes, aunque la red falle.
    suspend fun cerrarSesion(): Resultado<Unit> {
        try {
            api.logout()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        local.db.viajeDao().borrarCache()
        local.sesiones.borrar()
        return Resultado.Exito(Unit)
    }
}
