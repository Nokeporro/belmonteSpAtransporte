/*
 * Comprueba, en la app completa y en modo remoto, que un 403 o un 404 al pedir un viaje devuelva a la
 * lista de cada rol con un aviso, en vez de dejar la pantalla con el error.
 * El servidor es simulado; la lista lo incluye hasta que se le pide el detalle.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.navigation

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.MainActivity
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.api.ApiClient
import cl.belmontespa.myapplication.util.Reloj
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SinAccesoAlViajeTest {

    @get:Rule(order = 0)
    val entorno = EntornoPruebas()

    // La actividad se abre dentro de cada prueba, cuando ya están la sesión y el servidor.
    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val servidor = MockWebServer()
    private var escenario: ActivityScenario<MainActivity>? = null

    // Mientras sea verdadero, la lista incluye el viaje; al pedirse su detalle se retira, como haría el servidor.
    private var enLaLista = true
    private var rechazo = 404

    // Prueba que la pantalla del viaje sí se abrió y pidió su detalle: esperar que desaparezca no lo asegura.
    @Volatile
    private var detallePedido = false
    private var viajeJson = ""

    private fun viaje(estado: String, fechaAgenda: LocalDate, hora: String, conductor: String?) = """
        {"folio":"TR-1042","estado":"$estado","correoSolicitante":"crios@andesconsult.cl","nombreSolicitante":"Constanza Ríos",
        "telefonoSolicitante":null,"razonSocial":"Andes Consultores SpA",
        "origen":{"direccion":"Av. Providencia 1234","comuna":"Providencia","region":"Metropolitana de Santiago","latitud":-33.42,"longitud":-70.61},
        "destino":{"direccion":"Aeropuerto de prueba","comuna":"Pudahuel","region":"Metropolitana de Santiago","latitud":-33.39,"longitud":-70.79},
        "fhCreacion":"2026-11-30T09:00:00","fhAgenda":"${fechaAgenda}T$hora","fhAsignacion":null,"fhInicio":null,"fhFin":null,
        "numeroVuelo":null,"cantidadPasajeros":1,"correoConductor":${conductor?.let { "\"$it\"" }},"nombreConductor":null,
        "patenteMovil":null,"hashPago":null,"estadoPago":null,"motivo":null,"pasajeros":[]}
    """.trimIndent()

    @Before
    fun abrirServidor() {
        servidor.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.requestUrl?.encodedPath) {
                "/api/v1/viajes" -> MockResponse().setBody(if (enLaLista) "[$viajeJson]" else "[]")
                "/api/v1/viajes/TR-1042" -> {
                    detallePedido = true
                    enLaLista = false
                    MockResponse().setResponseCode(rechazo).setBody("""{"message":"fuera de alcance"}""")
                }
                "/api/v1/solicitantes" -> MockResponse().setBody("[]")
                else -> MockResponse().setResponseCode(500)
            }
        }
        servidor.start()
        SoporteLocal.modoLocalPorDefecto = false
        ApiClient.reemplazarParaPruebas(entorno.sesiones, ApiClient.crear(entorno.sesiones, servidor.url("/").toString()))
    }

    @After
    fun cerrarServidor() {
        escenario?.close()
        ApiClient.reemplazarParaPruebas(entorno.sesiones, null)
        servidor.shutdown()
    }

    private fun entrarComo(correo: String, rol: Rol) {
        runBlocking {
            // La base de prueba trae viajes de demostración: solo debe verse el del servidor simulado.
            entorno.db.viajeDao().borrarCache()
            entorno.sesiones.guardar(Sesion("jwt", correo, rol, System.currentTimeMillis() + 3_600_000))
        }
        escenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun esperar(texto: String) = compose.waitUntil(15_000) {
        compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun esperarQueDesaparezca(texto: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isEmpty()
    }

    private fun texto(id: Int) = textos.getString(id)

    // La app terminó en su lista con el aviso, y la pantalla del viaje ya no está.
    private fun assertVolvioALa(lista: String, pantallaDelViaje: String, aviso: Int) {
        compose.waitUntil(15_000) { detallePedido }
        esperarQueDesaparezca(pantallaDelViaje)
        esperar(texto(aviso))
        esperar(lista)
    }

    @Test
    fun unaSolicitudQueYaNoExisteVuelveAMisSolicitudesConSuAviso() {
        rechazo = 404
        viajeJson = viaje("PENDIENTE", LocalDate.now(Reloj.santiago).plusDays(1), "10:00:00", null)
        entrarComo("crios@andesconsult.cl", Rol.SOLICITANTE)
        esperar("TR-1042")

        compose.onAllNodesWithText(texto(R.string.accion_ver_detalle)).onFirst().performClick()

        assertVolvioALa(texto(R.string.accion_nueva_solicitud), texto(PantallaDemo.DETALLE_SOLICITUD.titulo), R.string.error_no_encontrado)
    }

    @Test
    fun unViajeAjenoVuelveASolicitudesDelAdministradorConSuAviso() {
        rechazo = 403
        viajeJson = viaje("PENDIENTE", LocalDate.now(Reloj.santiago).plusDays(1), "10:00:00", null)
        entrarComo("recepcion@belmontespa.cl", Rol.ADMINISTRADOR)
        esperar("TR-1042")

        compose.onNodeWithText("TR-1042").performClick()

        assertVolvioALa(textos.getString(R.string.cuentas_pendientes_cantidad, 0), texto(PantallaDemo.DETALLE_ADMIN.titulo), R.string.error_sin_permiso)
    }

    @Test
    fun unViajeQueSeReasignoVuelveAMisViajesDelConductorConSuAviso() {
        rechazo = 403
        viajeJson = viaje("ASIGNADO", LocalDate.now(Reloj.santiago), "23:00:00", "ireyes@belmontespa.cl")
        entrarComo("ireyes@belmontespa.cl", Rol.CONDUCTOR)
        esperar("Av. Providencia 1234")

        compose.onNodeWithText("Av. Providencia 1234", substring = true).performClick()

        assertVolvioALa(texto(R.string.t06_mis_viajes), textos.getString(R.string.detalle_viaje_titulo, "TR-1042"), R.string.error_sin_permiso)
    }

    @Test
    fun alAbrirAsignarUnViajeQueYaNoExisteVuelveALaListaConSuAviso() {
        rechazo = 404
        viajeJson = viaje("PENDIENTE", LocalDate.now(Reloj.santiago).plusDays(1), "10:00:00", null)
        entrarComo("recepcion@belmontespa.cl", Rol.ADMINISTRADOR)
        esperar("TR-1042")

        // El texto está en el botón y también en la tarjeta que lo contiene: el botón queda al final.
        compose.onAllNodesWithText(texto(R.string.accion_asignar)).onLast().performClick()

        assertVolvioALa(texto(R.string.t06_solicitudes), texto(R.string.t06_asignar), R.string.error_no_encontrado)
    }
}
