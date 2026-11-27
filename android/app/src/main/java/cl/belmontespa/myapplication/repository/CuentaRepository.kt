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

open class CuentaRepository(private val local: SoporteLocal) {
    constructor(application: Application) : this(SoporteLocal.de(application))

    private val remoto by lazy { CuentaRemoto(local) }

    // Permite leer el perfil incluso durante el cambio obligatorio de contraseña.
    open suspend fun obtenerPerfil(): Resultado<Cuenta> = if (!local.modoLocal) remoto.obtenerPerfil() else local.ejecutar {
        val sesion = local.sesion(permitirTemporal = true).obtener { return@ejecutar it }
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
    // Acepta la clave habitual o una temporal vigente; al cambiarla elimina la temporal y habilita la sesión.
    open suspend fun cambiarPassword(passwordActual: String, passwordNueva: String): Resultado<Unit> {
        if (!local.modoLocal) return remoto.cambiarPassword(passwordActual, passwordNueva)
        val s = local.sesion(permitirTemporal = true).obtener { return it }
        val resultado = local.ejecutar {
            if (s.rol == Rol.CONDUCTOR) return@ejecutar sinPermiso()
            val errores = Validaciones.cambioPassword(passwordActual, passwordNueva, passwordNueva)
            if (errores.isNotEmpty()) return@ejecutar invalido(errores)
            val u = local.buscarUsuario(s.correo) ?: return@ejecutar noEncontrado
            val normal = u.passwordSha256 == Hashes.password(passwordActual)
            val temporal = u.passwordTemporalSha256 == Hashes.password(passwordActual) &&
                (u.passwordTemporalExpira ?: Long.MIN_VALUE) > local.clock.millis()
            if (!normal && !temporal) return@ejecutar invalido(mapOf("passwordActual" to "No coincide."))
            local.db.usuarioDao().guardar(u.copy(passwordSha256 = Hashes.password(passwordNueva),
                passwordTemporalSha256 = null, passwordTemporalExpira = null))
            Resultado.Exito(Unit)
        }
        if (resultado is Resultado.Exito) local.sesiones.guardar(s)
        return resultado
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
    // Crea la cuenta con una contraseña inicial temporal que deberá reemplazarse al entrar.
    open suspend fun registrarAdministrador(cuenta: NuevaCuenta): Resultado<Cuenta> = if (!local.modoLocal) remoto.registrarAdministrador(cuenta) else local.ejecutar {
        local.sesion(Rol.ADMINISTRADOR).obtener { return@ejecutar it }
        val errores = Validaciones.administrador(cuenta)
        if (errores.isNotEmpty()) return@ejecutar invalido(errores)
        val correo = Validaciones.correo(cuenta.correo)
        if (local.db.usuarioDao().obtener(correo) != null) return@ejecutar conflicto("El correo ya está registrado.")
        val u = UsuarioEntity(correo, cuenta.nombre.trim(), Validaciones.telefono(cuenta.telefono),
            "ADMINISTRADOR", true, null, null, null, null, FechaIso.texto(local.ahora()), null,
            Hashes.password(cuenta.password), local.clock.millis() + VIGENCIA_TEMPORAL.toMillis())
        local.db.usuarioDao().insertar(u)
        Resultado.Exito(aCuenta(u))
    }
}
