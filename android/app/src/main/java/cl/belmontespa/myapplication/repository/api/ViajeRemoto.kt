// Realiza las operaciones de viajes contra el servidor y actualiza la copia local.
// Solo los cambios Iniciar y Finalizar del conductor admiten una cola cuando se pierde la conexión.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoEnvio
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.NuevaSolicitud
import cl.belmontespa.myapplication.model.NuevoPasajero
import cl.belmontespa.myapplication.model.OperacionPendienteEntity
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.dto.AsignarRequest
import cl.belmontespa.myapplication.repository.dto.CancelarRequest
import cl.belmontespa.myapplication.repository.dto.EstadoViajeRequest
import cl.belmontespa.myapplication.repository.dto.PasajeroViajeRequest
import cl.belmontespa.myapplication.repository.dto.RechazarRequest
import cl.belmontespa.myapplication.repository.dto.ViajeRequest
import cl.belmontespa.myapplication.repository.dto.aDto
import cl.belmontespa.myapplication.repository.dto.aRequest
import cl.belmontespa.myapplication.repository.obtener
import cl.belmontespa.myapplication.util.Validaciones
import java.io.IOException
import java.io.InterruptedIOException
import java.util.UUID
import kotlinx.coroutines.CancellationException

internal class ViajeRemoto(private val local: SoporteLocal) {
    private val api get() = ApiClient.de(local.sesiones)
    private val cache = CacheViajes(local)

    // Consulta la lista con sus filtros y guarda las respuestas para los observadores de Room.
    suspend fun refrescarViajes(filtro: FiltroViajes): Resultado<Unit> = llamar {
        cache.guardar(api.viajes(filtro.estado?.name, filtro.fecha?.toString()))
    }

    // Delega la actualización del detalle a la caché, que también gestiona pérdida de acceso.
    suspend fun refrescarViaje(folio: String): Resultado<Unit> = cache.refrescar(folio)

    // Registra las personas, crea el viaje y luego las vincula usando las huellas de sus documentos.
    suspend fun crearSolicitud(solicitud: NuevaSolicitud): Resultado<String> = intentar {
        val dniHashes = solicitud.pasajeros.map { api.registrarPasajero(it.aRequest()).dniHash }
        val viaje = try {
            api.crearViaje(
                ViajeRequest(solicitud.fhAgenda, solicitud.origen.aDto(), solicitud.destino.aDto(), solicitud.numeroVuelo),
            )
        // Solo en este paso un tiempo agotado es ambiguo: el viaje pudo crearse, así que no se invita a reenviar.
        // InterruptedIOException incluye SocketTimeoutException.
        } catch (_: InterruptedIOException) {
            return@intentar Resultado.Fallo(ErrorApp.SolicitudSinConfirmar)
        }
        try {
            dniHashes.forEach { api.agregarPasajero(PasajeroViajeRequest(viaje.folio, it)) }
        } catch (e: CancellationException) {
            throw e
        // Si falla alguna asociación, conserva el folio creado para poder abrir y revisar el viaje.
        } catch (_: Exception) {
        }
        cache.guardar(listOf(viaje))
        cache.refrescar(viaje.folio)
        Resultado.Exito(viaje.folio)
    }

    // Registra primero a la persona y después su relación con el viaje.
    suspend fun agregarPasajero(folio: String, pasajero: NuevoPasajero): Resultado<Unit> = intentar {
        val dniHash = api.registrarPasajero(pasajero.aRequest()).dniHash
        api.agregarPasajero(PasajeroViajeRequest(folio, dniHash))
        cache.refrescar(folio)
        Resultado.Exito(Unit)
    }

    // Normaliza los identificadores y guarda el viaje confirmado por el servidor.
    suspend fun asignar(folio: String, correoConductor: String, patente: String): Resultado<Unit> = llamar {
        val viaje = api.asignar(folio, AsignarRequest(Validaciones.correo(correoConductor), Validaciones.patente(patente)))
        cache.guardar(listOf(viaje))
    }

    // El rol decide si se envía solo la cancelación propia o también el motivo y reembolso del administrador.
    suspend fun cancelar(folio: String, motivo: String?, montoReembolso: Int?): Resultado<Unit> = intentar {
        val sesion = local.sesion().obtener { return@intentar it }
        val viaje = if (sesion.rol == Rol.ADMINISTRADOR) {
            api.cancelarComoAdministrador(folio, CancelarRequest(motivo.orEmpty().trim(), montoReembolso))
        } else {
            api.cancelarComoSolicitante(folio)
        }
        cache.guardar(listOf(viaje))
        Resultado.Exito(Unit)
    }

    // Envía el motivo del conductor y actualiza el viaje que vuelve a pendiente.
    suspend fun rechazar(folio: String, motivo: String): Resultado<Unit> = llamar {
        cache.guardar(listOf(api.rechazar(folio, RechazarRequest(motivo.trim()))))
    }

    // Mantiene el orden si el viaje ya tenía envíos pendientes; solo encola ante fallo de conexión.
    suspend fun cambiarEstado(folio: String, estado: EstadoViaje): Resultado<Unit> = intentar {
        val sesion = local.sesion().obtener { return@intentar it }
        // No se encolan asignaciones, cancelaciones ni cambios de otros roles.
        val encolable = sesion.rol == Rol.CONDUCTOR && estado in ESTADOS_ENCOLABLES
        if (encolable && local.db.operacionPendienteDao().contarDelViaje(folio) > 0) {
            return@intentar encolar(sesion.correo, folio, estado)
        }
        val viaje = try {
            api.cambiarEstadoViaje(folio, EstadoViajeRequest(estado.name))
        } catch (e: IOException) {
            if (encolable) return@intentar encolar(sesion.correo, folio, estado) else throw e
        }
        cache.guardar(listOf(viaje))
        Resultado.Exito(Unit)
    }

    // Guarda una operación identificable con cuenta y hora, y programa su envío al recuperar la red.
    private suspend fun encolar(cuenta: String, folio: String, estado: EstadoViaje): Resultado<Nothing> {
        local.db.operacionPendienteDao().insertar(
            OperacionPendienteEntity(
                id = UUID.randomUUID().toString(),
                cuenta = cuenta,
                folio = folio,
                estadoDestino = estado.name,
                creadoEn = local.clock.millis(),
                estadoEnvio = EstadoEnvio.PENDIENTE.name,
                mensajeError = null,
            ),
        )
        local.programador.programar()
        return Resultado.Encolado
    }

    private companion object {
        // Estos dos cambios tienen un flujo de reintento controlado por la sincronización.
        val ESTADOS_ENCOLABLES = setOf(EstadoViaje.EN_CURSO, EstadoViaje.FINALIZADO)
    }
}
