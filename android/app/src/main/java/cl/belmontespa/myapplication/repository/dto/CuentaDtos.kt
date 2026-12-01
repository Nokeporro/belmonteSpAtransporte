// Formatos JSON de acceso y cuentas. Request es lo que enviamos; Response es lo que devuelve el servidor.
// Serializable permite que la biblioteca convierta estas clases a JSON y desde JSON.
package cl.belmontespa.myapplication.repository.dto

import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.EstadoSolicitante
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Solicitante
import java.time.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
// El token FCM es opcional: identifica el teléfono para avisos, no sirve para iniciar sesión.
data class LoginRequest(val correo: String, val password: String, val tokenFcm: String? = null)

@Serializable
data class LoginResponse(
    val accessToken: String,
    val tokenType: String,
    // Duración de la sesión en segundos; se convierte a milisegundos al calcular el vencimiento local.
    val expiresIn: Long,
    val correo: String,
    val rol: String,
)

@Serializable
data class TokenFcmRequest(val tokenFcm: String)

@Serializable
// Cuerpo con que un administrador fija la contraseña de otra cuenta.
data class RestablecerPasswordRequest(val password: String)

@Serializable
data class SolicitanteRequest(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val password: String,
    val razonSocial: String,
    val rutEmpresa: String,
)

@Serializable
data class SolicitanteResponse(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    @Serializable(with = SerializadorFecha::class) val fechaRegistro: LocalDateTime,
    val razonSocial: String,
    val rutEmpresa: String,
    val estadoSolicitante: String,
)

@Serializable
// Las claves opcionales solo se envían cuando se quiere cambiar la contraseña.
data class UsuarioRequest(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val password: String? = null,
    val passwordActual: String? = null,
)

@Serializable
data class UsuarioResponse(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    @Serializable(with = SerializadorFecha::class) val fechaRegistro: LocalDateTime,
)

@Serializable
data class AdministradorRequest(val nombre: String, val correo: String, val telefono: String?, val password: String)

// Pasa de los campos de la respuesta al modelo de solicitante usado por la app.
fun SolicitanteResponse.aModelo() = Solicitante(
    nombre, correo, telefono, fechaRegistro, razonSocial, rutEmpresa, EstadoSolicitante.valueOf(estadoSolicitante),
)

// Combina el perfil común con la empresa si se consultó además el detalle del solicitante.
fun UsuarioResponse.aCuenta(rol: Rol, solicitante: SolicitanteResponse? = null) = Cuenta(
    nombre = nombre,
    correo = correo,
    telefono = telefono,
    rol = rol,
    fechaRegistro = fechaRegistro,
    razonSocial = solicitante?.razonSocial,
    rutEmpresa = solicitante?.rutEmpresa,
    estadoSolicitante = solicitante?.estadoSolicitante?.let(EstadoSolicitante::valueOf),
)
