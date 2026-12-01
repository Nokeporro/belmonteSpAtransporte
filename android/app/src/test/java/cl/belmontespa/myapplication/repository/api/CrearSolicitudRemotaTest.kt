/*
 * Comprueba qué ocurre cuando el servidor no responde a tiempo al enviar una solicitud nueva.
 * Se ejecuta en la JVM con el cliente HTTP real de la app y un servidor simulado; el plazo es corto
 * para provocar un tiempo agotado verdadero sin esperar.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.database.AppDatabase
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.NuevaSolicitud
import cl.belmontespa.myapplication.model.NuevoPasajero
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.TipoDocumento
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.sesionDePrueba
import cl.belmontespa.myapplication.repository.sesionesEnMemoria
import cl.belmontespa.myapplication.view.components.mensajeRes
import cl.belmontespa.myapplication.viewmodel.instanciarSinConstructor
import java.time.Clock
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class CrearSolicitudRemotaTest {

    private val servidor = MockWebServer()
    private val sesiones = sesionesEnMemoria()

    // Estos casos terminan antes de guardar el viaje, así que la base solo hace falta para construir el soporte.
    private val local = SoporteLocal(
        instanciarSinConstructor(Class.forName("${AppDatabase::class.java.name}_Impl")) as AppDatabase,
        sesiones, Clock.systemUTC(), modoLocal = false,
    )

    private val lugar = Ubicacion("Origen", "Providencia", "Metropolitana", -33.42, -70.61)
    private val solicitud = NuevaSolicitud(
        LocalDateTime.of(2026, 12, 15, 10, 0), lugar, lugar.copy(direccion = "Destino"), null,
        listOf(NuevoPasajero(TipoDocumento.PASAPORTE, "DEMO123", "Invitado")),
    )

    @Before
    fun abrir() {
        servidor.start()
        runBlocking { sesiones.guardar(sesionDePrueba()) }
        ApiClient.reemplazarParaPruebas(sesiones, ApiClient.crear(sesiones, servidor.url("/").toString(), plazoMilis = 500))
    }

    @After
    fun cerrar() {
        ApiClient.reemplazarParaPruebas(sesiones, null)
        servidor.shutdown()
    }

    private fun sinRespuesta() = MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)

    // Entrega la ruta de cada petición que llegó al servidor, en orden.
    private fun rutasRecibidas(): List<String?> = List(servidor.requestCount) { servidor.takeRequest(1, TimeUnit.SECONDS)?.path }

    @Test
    fun siElViajeNoRespondeATiempoNoSeReintentaNiSeAsocianPasajeros() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(201).setBody("""{"dniHash":"huella-1"}"""))
        servidor.enqueue(sinRespuesta())

        val resultado = ViajeRemoto(local).crearSolicitud(solicitud)

        assertEquals(Resultado.Fallo(ErrorApp.SolicitudSinConfirmar), resultado)
        assertEquals(listOf("/api/v1/pasajeros", "/api/v1/viajes"), rutasRecibidas())
        // Da tiempo a que aparezca un reintento tardío antes de confirmar que no hubo otro envío.
        assertNull(servidor.takeRequest(700, TimeUnit.MILLISECONDS))
    }

    @Test
    fun siElPrimerPasoNoRespondeSeInformaElTiempoAgotadoPorqueNoHayViaje() = runBlocking {
        servidor.enqueue(sinRespuesta())

        val resultado = ViajeRemoto(local).crearSolicitud(solicitud)

        assertEquals(R.string.error_tiempo_agotado, (resultado as Resultado.Fallo).error.mensajeRes())
        assertEquals(listOf("/api/v1/pasajeros"), rutasRecibidas())
    }
}
