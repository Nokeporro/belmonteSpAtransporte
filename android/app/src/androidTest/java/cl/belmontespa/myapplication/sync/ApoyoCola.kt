/*
 * Prepara sesiones, viajes y respuestas de red controladas para probar la cola de cambios sin depender
 * de servicios externos.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 */
package cl.belmontespa.myapplication.sync

import cl.belmontespa.myapplication.model.EstadoEnvio
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.OperacionPendienteEntity
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.repository.api.ApiClient
import cl.belmontespa.myapplication.session.SesionStore
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

internal const val CONDUCTOR = "ireyes@belmontespa.cl"

// Prepara una sesión ficticia válida durante una hora para que la cola pueda intentar el envío.
internal fun sesionDeConductor() = Sesion("jwt", CONDUCTOR, Rol.CONDUCTOR, System.currentTimeMillis() + 3_600_000)

// Cambia la conexión de pruebas para que las llamadas vayan al servidor HTTP simulado.
internal fun apuntarA(sesiones: SesionStore, url: String) =
    ApiClient.reemplazarParaPruebas(sesiones, ApiClient.crear(sesiones, url))

// Construye una fila de la cola con cuenta, folio, estado de destino y orden de creación elegidos.
internal fun operacion(
    id: String,
    folio: String,
    destino: EstadoViaje,
    creadoEn: Long,
    cuenta: String = CONDUCTOR,
    envio: EstadoEnvio = EstadoEnvio.PENDIENTE,
    mensaje: String? = null,
) = OperacionPendienteEntity(id, cuenta, folio, destino.name, creadoEn, envio.name, mensaje)

// Deja lista una respuesta HTTP para la siguiente petición, con el código y el cuerpo que exige el caso.
internal fun MockWebServer.responder(codigo: Int, cuerpo: String = "") {
    // Se deja preparada la respuesta que recibirá la próxima petición HTTP de la aplicación.
    enqueue(MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(cuerpo))
}

// Construye un detalle de viaje de ejemplo con el estado que devolverá el servidor simulado.
internal fun viajeJson(folio: String, estado: String) = """
    {"folio":"$folio","estado":"$estado","correoSolicitante":"crios@andesconsult.cl","nombreSolicitante":"Constanza Ríos",
     "telefonoSolicitante":null,"razonSocial":"Andes Consultores SpA",
     "origen":{"direccion":"Aeropuerto","comuna":"Pudahuel","region":"Metropolitana de Santiago","latitud":-33.392975,"longitud":-70.785803},
     "destino":{"direccion":"Av. Apoquindo 5400","comuna":"Las Condes","region":"Metropolitana de Santiago","latitud":-33.41152,"longitud":-70.575384},
     "fhCreacion":"2026-11-13T09:00:00","fhAgenda":"2026-11-14T10:00:00","fhAsignacion":"2026-11-13T09:30:00",
     "fhInicio":null,"fhFin":null,"numeroVuelo":null,"cantidadPasajeros":0,"correoConductor":"$CONDUCTOR",
     "nombreConductor":"Iván Reyes","patenteMovil":"KXJR42","hashPago":null,"estadoPago":null,"motivo":null,"pasajeros":[]}
""".trimIndent()
