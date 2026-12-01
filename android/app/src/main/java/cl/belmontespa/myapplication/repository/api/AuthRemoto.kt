// Realiza en el servidor las operaciones de acceso y guarda el resultado de sesión en el teléfono.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.RegistroSolicitante
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.dto.LoginRequest
import cl.belmontespa.myapplication.repository.dto.SolicitanteRequest
import cl.belmontespa.myapplication.repository.dto.aModelo
import cl.belmontespa.myapplication.util.Validaciones
import java.io.InterruptedIOException
import kotlinx.coroutines.flow.first

internal class AuthRemoto(private val local: SoporteLocal) {
    private val api get() = ApiClient.de(local.sesiones)

    // Normaliza el correo y calcula cuándo vencerá la sesión recibida.
    suspend fun iniciarSesion(correo: String, password: String): Resultado<EstadoSesion> = llamar {
        val respuesta = api.login(LoginRequest(Validaciones.correo(correo), password))
        val sesion = Sesion(
            respuesta.accessToken,
            respuesta.correo,
            Rol.valueOf(respuesta.rol),
            local.clock.millis() + respuesta.expiresIn * 1000,
        )
        // Al cambiar de cuenta evita mostrar datos guardados por la persona anterior.
        if (local.sesiones.ultimaCuenta.first() != sesion.correo) local.db.viajeDao().borrarCache()
        local.sesiones.guardar(sesion)
        // Con la sesión abierta se retoman los envíos pendientes de esta cuenta.
        if (local.db.operacionPendienteDao().contarDeLaCuenta(sesion.correo) > 0) local.programador.programar()
        EstadoSesion.Autenticada(sesion)
    }

    // Consulta si quedan envíos de otra cuenta antes de permitir cambiar de usuario.
    suspend fun hayCambiosDeOtraCuenta(correo: String): Boolean =
        local.db.operacionPendienteDao().contarDeOtraCuenta(correo.trim()) > 0

    // Envía datos limpios y transforma la respuesta de registro al modelo de la app.
    // Si vence el plazo no reintenta ni asegura que falló: el servidor pudo crear la cuenta.
    suspend fun registrarSolicitante(registro: RegistroSolicitante): Resultado<Solicitante> = intentar {
        val peticion = SolicitanteRequest(
            nombre = registro.nombre.trim(),
            correo = Validaciones.correo(registro.correo),
            telefono = Validaciones.telefono(registro.telefono)?.takeIf { it.isNotBlank() },
            password = registro.password,
            razonSocial = registro.razonSocial.trim(),
            rutEmpresa = Validaciones.rut(registro.rutEmpresa),
        )
        try {
            Resultado.Exito(api.registrarSolicitante(peticion).aModelo())
        } catch (_: InterruptedIOException) {
            Resultado.Fallo(ErrorApp.RegistroSinConfirmar)
        }
    }

    // El servidor no guarda sesiones: basta borrar aquí la copia de viajes y la sesión, también sin red.
    suspend fun cerrarSesion(): Resultado<Unit> {
        local.db.viajeDao().borrarCache()
        local.sesiones.borrar()
        return Resultado.Exito(Unit)
    }
}
