// Gestiona el perfil, las contraseñas y la revisión de cuentas solicitantes.
// La demo hace estas operaciones en Room; las otras variantes usan las rutas del servidor.
package cl.belmontespa.myapplication.repository

import android.app.Application
import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.EstadoSolicitante
import cl.belmontespa.myapplication.model.NuevaCuenta
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.model.UsuarioEntity
import cl.belmontespa.myapplication.repository.api.CuentaRemoto
import cl.belmontespa.myapplication.util.FechaIso
import cl.belmontespa.myapplication.util.Hashes
import cl.belmontespa.myapplication.util.Validaciones
import java.text.Collator
import java.util.Locale

internal const val CORREO_PROPIO = "Para tu cuenta usa «Cambiar contraseña» en tu Perfil."

open class CuentaRepository(private val local: SoporteLocal) {
    constructor(application: Application) : this(SoporteLocal.de(application))

    private val remoto by lazy { CuentaRemoto(local) }

    // Lee los datos de la persona conectada.
    open suspend fun obtenerPerfil(): Resultado<Cuenta> = if (!local.modoLocal) remoto.obtenerPerfil() else local.ejecutar {
        val sesion = local.sesion().obtener { return@ejecutar it }
        val usuario = local.buscarUsuario(sesion.correo) ?: return@ejecutar noEncontrado
        Resultado.Exito(aCuenta(usuario))
    }
    // Actualiza los datos de la persona conectada, conservando su identidad y rol.
    open suspend fun actualizarCuentaPropia(nombre: String, telefono: String?): Resultado<Cuenta> = if (!local.modoLocal) remoto.actualizarCuentaPropia(nombre, telefono) else local.ejecutar {
        if (nombre.isBlank()) return@ejecutar conflicto("Ingresa el nombre.")
        val sesion = local.sesion().obtener { return@ejecutar it }
        val u = (local.buscarUsuario(sesion.correo) ?: return@ejecutar noEncontrado).copy(nombre = nombre.trim(), telefono = telefono)
        local.db.usuarioDao().guardar(u)
        Resultado.Exito(aCuenta(u))
    }
    // Cambia la contraseña propia después de comprobar la actual; el Conductor no usa esta acción.
    open suspend fun cambiarPassword(passwordActual: String, passwordNueva: String): Resultado<Unit> =
        if (!local.modoLocal) remoto.cambiarPassword(passwordActual, passwordNueva) else local.ejecutar {
            val s = local.sesion().obtener { return@ejecutar it }
            if (s.rol == Rol.CONDUCTOR) return@ejecutar sinPermiso()
            val errores = Validaciones.cambioPassword(passwordActual, passwordNueva, passwordNueva)
            if (errores.isNotEmpty()) return@ejecutar invalido(errores)
            val u = local.buscarUsuario(s.correo) ?: return@ejecutar noEncontrado
            if (u.passwordSha256 != Hashes.password(passwordActual)) {
                return@ejecutar invalido(mapOf("passwordActual" to "No coincide."))
            }
            local.db.usuarioDao().guardar(u.copy(passwordSha256 = Hashes.password(passwordNueva)))
            Resultado.Exito(Unit)
        }
    // Un administrador fija la contraseña de un Solicitante o de otro Administrador (RF21). La app no la
    // genera ni la envía: quien la define la manda desde su correo institucional.
    open suspend fun restablecerPassword(correo: String, passwordNueva: String): Resultado<Unit> {
        val sesion = local.sesion(Rol.ADMINISTRADOR).obtener { return it }
        val destino = Validaciones.correo(correo)
        // La cuenta propia se cambia en el Perfil, porque exige la contraseña actual.
        if (destino == Validaciones.correo(sesion.correo)) return invalido(mapOf("correo" to CORREO_PROPIO))
        val errores = Validaciones.restablecerPassword(destino, passwordNueva, passwordNueva)
        if (errores.isNotEmpty()) return invalido(errores)
        if (!local.modoLocal) return remoto.restablecerPassword(destino, passwordNueva)
        return local.ejecutar {
            val u = local.buscarUsuario(destino) ?: return@ejecutar noEncontrado
            if (u.rol == Rol.CONDUCTOR.name) return@ejecutar noEncontrado
            local.db.usuarioDao().guardar(u.copy(passwordSha256 = Hashes.password(passwordNueva)))
            Resultado.Exito(Unit)
        }
    }
    // Ordena las cuentas para revisión según el alfabeto chileno, sin separar por tildes.
    open suspend fun listarSolicitantesPendientes(): Resultado<List<Solicitante>> = if (!local.modoLocal) remoto.listarSolicitantesPendientes() else local.ejecutar {
        local.sesion(Rol.ADMINISTRADOR).obtener { return@ejecutar it }
        val orden = Collator.getInstance(Locale.forLanguageTag("es-CL"))
            .apply { strength = Collator.PRIMARY }
        Resultado.Exito(
            local.db.usuarioDao().listarSolicitantesPendientes().sortedWith { a, b ->
                orden.compare(a.nombre, b.nombre).takeIf { it != 0 } ?: a.correo.compareTo(b.correo)
            }.map(::aSolicitante),
        )
    }
    // Centraliza aprobación y rechazo; una cuenta ya revisada no se puede revisar otra vez.
    private suspend fun aprobar(correo: String, estado: EstadoSolicitante): Resultado<Solicitante> = local.ejecutar {
        local.sesion(Rol.ADMINISTRADOR).obtener { return@ejecutar it }
        val u = local.buscarUsuario(Validaciones.correo(correo)) ?: return@ejecutar noEncontrado
        if (u.rol != "SOLICITANTE") return@ejecutar noEncontrado
        if (u.estadoSolicitante != "PENDIENTE") return@ejecutar conflicto("La cuenta ya fue revisada.")
        val nueva = u.copy(estadoSolicitante = estado.name)
        local.db.usuarioDao().guardar(nueva)
        Resultado.Exito(aSolicitante(nueva))
    }
    // Marca la cuenta pendiente como aprobada en el origen de datos activo.
    open suspend fun aprobarSolicitante(correo: String) = if (!local.modoLocal) remoto.aprobarSolicitante(correo) else aprobar(correo, EstadoSolicitante.APROBADO)
    // Marca la cuenta pendiente como rechazada en el origen de datos activo.
    open suspend fun rechazarSolicitante(correo: String) = if (!local.modoLocal) remoto.rechazarSolicitante(correo) else aprobar(correo, EstadoSolicitante.RECHAZADO)
    // Crea la cuenta con la contraseña inicial que define quien la registra.
    open suspend fun registrarAdministrador(cuenta: NuevaCuenta): Resultado<Cuenta> = if (!local.modoLocal) remoto.registrarAdministrador(cuenta) else local.ejecutar {
        local.sesion(Rol.ADMINISTRADOR).obtener { return@ejecutar it }
        val errores = Validaciones.administrador(cuenta)
        if (errores.isNotEmpty()) return@ejecutar invalido(errores)
        val correo = Validaciones.correo(cuenta.correo)
        if (local.db.usuarioDao().obtener(correo) != null) return@ejecutar conflicto("El correo ya está registrado.")
        val u = UsuarioEntity(correo, cuenta.nombre.trim(), Validaciones.telefono(cuenta.telefono),
            "ADMINISTRADOR", true, null, null, null, null, FechaIso.texto(local.ahora()),
            Hashes.password(cuenta.password))
        local.db.usuarioDao().insertar(u)
        Resultado.Exito(aCuenta(u))
    }
}
