// Modelos que transportan los datos de cuenta entre repositorios y pantallas.
// Los campos que pueden ser null representan información opcional o que no aplica a ese rol.
package cl.belmontespa.myapplication.model

import java.time.LocalDateTime

// La clave se muestra con su vencimiento para que el administrador pueda entregarla al usuario.
data class PasswordTemporal(val correo: String, val password: String, val expira: LocalDateTime)

// Perfil común; la empresa y el estado de aprobación solo corresponden a solicitantes.
data class Cuenta(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val rol: Rol,
    val fechaRegistro: LocalDateTime,
    val razonSocial: String? = null,
    val rutEmpresa: String? = null,
    val estadoSolicitante: EstadoSolicitante? = null,
)

// Combina el perfil del conductor con un resumen de sus viajes activos.
data class Conductor(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val fechaRegistro: LocalDateTime,
    val activo: Boolean,
    val estado: EstadoConductor,
    val viajesAsignados: Int,
    val folioEnCurso: String?,
)

// Incluye la empresa que solicita los viajes y si la cuenta ya fue aprobada.
data class Solicitante(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val fechaRegistro: LocalDateTime,
    val razonSocial: String,
    val rutEmpresa: String,
    val estado: EstadoSolicitante,
)

// Datos del formulario de autorregistro antes de crear una cuenta.
data class RegistroSolicitante(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val password: String,
    val razonSocial: String,
    val rutEmpresa: String,
)

// Entrada compartida para que el administrador cree conductores y otros administradores.
data class NuevaCuenta(
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val password: String,
)
