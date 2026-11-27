// Reúne las herramientas compartidas: base del teléfono, sesión, reloj y trabajos pendientes.
// También concentra las comprobaciones de permisos y las transacciones de la demo.
package cl.belmontespa.myapplication.repository

import android.app.Application
import androidx.annotation.VisibleForTesting
import androidx.room.withTransaction
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.database.AppDatabase
import cl.belmontespa.myapplication.model.Conductor
import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoConductor
import cl.belmontespa.myapplication.model.EstadoMovil
import cl.belmontespa.myapplication.model.EstadoPago
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.EstadoSolicitante
import cl.belmontespa.myapplication.model.MedioPago
import cl.belmontespa.myapplication.model.Movil
import cl.belmontespa.myapplication.model.MovilEntity
import cl.belmontespa.myapplication.model.Pago
import cl.belmontespa.myapplication.model.PagoEntity
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.model.TipoRecibo
import cl.belmontespa.myapplication.model.UsuarioEntity
import cl.belmontespa.myapplication.model.ViajeEntity
import cl.belmontespa.myapplication.session.SesionStore
import cl.belmontespa.myapplication.notificaciones.PreferenciasNotificaciones
import cl.belmontespa.myapplication.notificaciones.TokenDispositivo
import cl.belmontespa.myapplication.sync.ProgramadorSincronizacion
import cl.belmontespa.myapplication.sync.ProgramadorWorkManager
import cl.belmontespa.myapplication.util.FechaIso
import cl.belmontespa.myapplication.util.Reloj
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

open class SoporteLocal(
    val db: AppDatabase,
    val sesiones: SesionStore,
    val clock: Clock,
    val modoLocal: Boolean = modoLocalPorDefecto,
    val programador: ProgramadorSincronizacion = ProgramadorSincronizacion.Ninguno,
    val tokenDispositivo: TokenDispositivo = TokenDispositivo.Ninguno,
) {
    // Usa el reloj recibido para que la app y las pruebas puedan calcular las mismas reglas horarias.
    fun ahora(): LocalDateTime = LocalDateTime.now(clock)

    companion object {
        @VisibleForTesting
        var modoLocalPorDefecto: Boolean = BuildConfig.MODO_LOCAL

        // Construye las dependencias de uso normal y activa Firebase solo cuando la variante lo permite.
        fun de(application: Application): SoporteLocal =
            SoporteLocal(
                AppDatabase.getDatabase(application), SesionStore.getInstance(application), Reloj.santiago,
                programador = ProgramadorWorkManager(application),
                tokenDispositivo = if (BuildConfig.FIREBASE_CONFIGURADO && !modoLocalPorDefecto)
                    PreferenciasNotificaciones(application) else TokenDispositivo.Ninguno,
            )
    }

    // Exige una sesión vigente y, si se indica un rol, comprueba que la cuenta tenga ese permiso.
    suspend fun sesion(rol: Rol? = null, permitirTemporal: Boolean = false): Resultado<Sesion> {
        val sesion = when (val estado = sesiones.estado.first()) {
            is EstadoSesion.Autenticada -> estado.sesion
            is EstadoSesion.Temporal -> if (permitirTemporal) estado.sesion else return sinPermiso()
            else -> return Resultado.Fallo(ErrorApp.SesionExpirada)
        }
        if (rol != null && sesion.rol != rol) return sinPermiso()
        return Resultado.Exito(sesion)
    }

    // Si el bloque devuelve un fallo, lanza una señal interna para deshacer también las escrituras anteriores.
    // La cancelación de una tarea se propaga para respetar el cierre de la pantalla o del trabajo.
    suspend fun <T> ejecutar(bloque: suspend () -> Resultado<T>): Resultado<T> = try {
        db.withTransaction {
            when (val resultado = bloque()) {
                is Resultado.Exito -> resultado
                is Resultado.Fallo -> throw Deshacer(resultado)
                is Resultado.Encolado -> throw Deshacer(resultado)
            }
        }
    } catch (e: CancellationException) { throw e
    } catch (e: Deshacer) { e.resultado
    } catch (e: android.database.sqlite.SQLiteConstraintException) {
        Resultado.Fallo(ErrorApp.Conflicto("El registro ya existe o está relacionado con otros datos."))
    } catch (e: IllegalArgumentException) {
        Resultado.Fallo(ErrorApp.Validacion(mapOf("datos" to "Revisa los datos ingresados.")))
    } catch (e: Exception) { Resultado.Fallo(ErrorApp.Inesperado) }

    // Lee una fotografía completa de los viajes locales para evaluar reglas de agenda.
    suspend fun viajes(): List<ViajeEntity> = db.viajeDao().observarLista(null, null, null, null, false).first().map { it.viaje }
    // Busca por folio; null significa que no existe en la copia local.
    suspend fun buscarViaje(folio: String): ViajeEntity? = db.viajeDao().obtener(folio)
    // Busca la cuenta por su correo, que actúa como identificador.
    suspend fun buscarUsuario(correo: String): UsuarioEntity? = db.usuarioDao().obtener(correo)

    // Descarta cuentas de otros roles antes de construir los datos del conductor.
    suspend fun conductor(correo: String): Conductor? =
        buscarUsuario(correo)?.takeIf { it.rol == Rol.CONDUCTOR.name }?.let { conductorDe(it) }

    // Añade a los datos de la cuenta el número de asignaciones y el viaje que está realizando.
    suspend fun conductorDe(usuario: UsuarioEntity): Conductor {
        val agenda = viajes().filter { it.correoConductor == usuario.correo }
        return Conductor(usuario.nombre, usuario.correo, usuario.telefono, FechaIso.leer(usuario.fechaRegistro), usuario.activo,
            EstadoConductor.valueOf(usuario.estadoConductor!!), agenda.count { it.estado == "ASIGNADO" },
            agenda.firstOrNull { it.estado == "EN_CURSO" }?.folio)
    }

    // Impide que un solicitante o conductor actúe sobre un viaje de otra persona.
    suspend fun alcance(folio: String): Resultado<ViajeEntity> {
        val sesion = sesion().obtener { return it }
        val viaje = buscarViaje(folio) ?: return noEncontrado
        val ajeno = sesion.rol == Rol.SOLICITANTE && viaje.correoSolicitante != sesion.correo ||
            sesion.rol == Rol.CONDUCTOR && viaje.correoConductor != sesion.correo
        return if (ajeno) sinPermiso() else Resultado.Exito(viaje)
    }
}

// Esta excepción solo sirve para obligar a Room a revertir una transacción que terminó con fallo.
private class Deshacer(val resultado: Resultado<Nothing>) : RuntimeException()

// La misma duración se usa al recuperar una clave y al crear administradores.
internal val VIGENCIA_TEMPORAL: Duration = Duration.ofHours(24)

// Representa una operación válida en forma, pero incompatible con el estado actual.
internal fun conflicto(mensaje: String) = Resultado.Fallo(ErrorApp.Conflicto(mensaje))
// Entrega los errores por campo para mostrarlos junto a las entradas del formulario.
internal fun invalido(errores: Map<String, String>) = Resultado.Fallo(ErrorApp.Validacion(errores))
// Devuelve la misma respuesta de falta de autorización para todas las reglas locales.
internal fun sinPermiso() = Resultado.Fallo(ErrorApp.SinPermiso())
internal val noEncontrado = Resultado.Fallo(ErrorApp.NoEncontrado)

// Extrae un éxito; si hubo fallo o quedó en cola, permite salir inmediatamente del bloque llamador.
internal inline fun <T> Resultado<T>.obtener(salir: (Resultado<Nothing>) -> Nothing): T = when (this) {
    is Resultado.Exito -> valor
    is Resultado.Fallo -> salir(this)
    is Resultado.Encolado -> salir(this)
}
// Convierte los códigos guardados en los tipos que usan las pantallas.
internal fun aCuenta(u: UsuarioEntity) = Cuenta(u.nombre, u.correo, u.telefono, Rol.valueOf(u.rol),
    FechaIso.leer(u.fechaRegistro), u.razonSocial, u.rutEmpresa, u.estadoSolicitante?.let(EstadoSolicitante::valueOf))
// Recupera la información de empresa y aprobación de una cuenta solicitante.
internal fun aSolicitante(u: UsuarioEntity) = Solicitante(u.nombre, u.correo, u.telefono, FechaIso.leer(u.fechaRegistro),
    u.razonSocial!!, u.rutEmpresa!!, EstadoSolicitante.valueOf(u.estadoSolicitante!!))
// Convierte la fila del vehículo en el modelo que consume la interfaz.
internal fun aMovil(m: MovilEntity) = Movil(m.patente, m.capacidad, m.gpsSerial, m.activo, EstadoMovil.valueOf(m.estadoMovil), m.codigoAbordaje)
// Convierte los códigos y la fecha guardados en el modelo de pago.
internal fun aPago(p: PagoEntity) = Pago(p.hash, p.folio, p.monto, EstadoPago.valueOf(p.estadoPago), p.banco, p.codSbif,
    p.rutEmpresa, MedioPago.valueOf(p.medioPago), TipoRecibo.valueOf(p.tipoRecibo), p.fechaPago?.let(FechaIso::leer), p.montoReembolsado)
