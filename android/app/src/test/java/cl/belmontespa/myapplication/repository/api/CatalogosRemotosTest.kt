/*
 * Comprueba que los catálogos que llenan los formularios se pidan una sola vez por sesión y cómo se
 * explica que no se pudieran cargar.
 * Se ejecuta en la JVM con el cliente HTTP real de la app y un servidor simulado; el plazo es corto
 * para provocar un tiempo agotado verdadero sin esperar.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.database.AppDatabase
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.MotivoSinPermiso
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.repository.CatalogoRepository
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.sesionDePrueba
import cl.belmontespa.myapplication.repository.sesionesEnMemoria
import cl.belmontespa.myapplication.view.components.mensajeRes
import cl.belmontespa.myapplication.viewmodel.instanciarSinConstructor
import java.time.Clock
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CatalogosRemotosTest {

    private val servidor = MockWebServer()
    private val sesiones = sesionesEnMemoria()

    // Los catálogos no se guardan en el teléfono: la base solo hace falta para construir el soporte.
    private val local = SoporteLocal(
        instanciarSinConstructor(Class.forName("${AppDatabase::class.java.name}_Impl")) as AppDatabase,
        sesiones, Clock.systemUTC(), modoLocal = false,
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

    // Cada formulario crea su propio repositorio, así que aquí también se crea uno por pedido.
    private suspend fun pedirlos() = CatalogoRepository(local).obtenerCatalogos()

    private suspend fun errorAlPedirlos(): ErrorApp = (pedirlos() as Resultado.Fallo).error

    private fun conCatalogos() = MockResponse().setBody(
        """{"bancos":[{"nombre":"Banco de prueba","codSbif":12}],"mediosPago":["EFECTIVO"],""" +
            """"tiposRecibo":["BOLETA"],"regiones":[{"nombre":"Metropolitana","comunas":["Providencia"]}]}""",
    )

    @Test
    fun unaVezCargadosNoSeVuelvenAPedir() = runBlocking {
        repeat(2) { servidor.enqueue(conCatalogos()) }

        val primero = pedirlos()
        val segundo = pedirlos()

        assertTrue(primero is Resultado.Exito)
        assertEquals(primero, segundo)
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun quienLosPideMientrasSeCarganEsperaLaMismaConsulta() = runBlocking {
        servidor.enqueue(conCatalogos().setHeadersDelay(200, TimeUnit.MILLISECONDS))
        servidor.enqueue(conCatalogos())

        val resultados = List(2) { async { pedirlos() } }.awaitAll()

        assertTrue(resultados.all { it is Resultado.Exito })
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun trasUnFalloSeVuelvenAPedir() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(500))
        servidor.enqueue(conCatalogos())
        errorAlPedirlos()

        assertTrue(pedirlos() is Resultado.Exito)
        assertEquals(2, servidor.requestCount)
    }

    @Test
    fun otraSesionLosPideDeNuevo() = runBlocking {
        repeat(2) { servidor.enqueue(conCatalogos()) }
        pedirlos()

        sesiones.guardar(sesionDePrueba("jwt-de-otra-sesion"))
        pedirlos()

        assertEquals(2, servidor.requestCount)
    }

    @Test
    fun unFalloDelServidorOUnaRespuestaIlegibleSeExplicanComoFalloDeCatalogos() = runBlocking {
        val respuestas = listOf(
            MockResponse().setResponseCode(500),
            MockResponse().setResponseCode(404),
            MockResponse().setBody("esto no es JSON"),
        )
        for (respuesta in respuestas) {
            servidor.enqueue(respuesta)

            assertEquals(R.string.error_catalogos, errorAlPedirlos().mensajeRes())
        }
    }

    @Test
    fun siNoRespondenATiempoSeExplicanComoFalloDeCatalogos() = runBlocking {
        servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))

        assertEquals(R.string.error_catalogos, errorAlPedirlos().mensajeRes())
    }

    @Test
    fun sinServidorAlQueLlegarSeExplicanComoFalloDeCatalogos() = runBlocking {
        servidor.shutdown()

        assertEquals(R.string.error_catalogos, errorAlPedirlos().mensajeRes())
    }

    // Quien debe volver a entrar o no tiene permiso necesita saberlo: «Reintentar» no lo resolvería.
    @Test
    fun laFaltaDePermisoSeSigueInformandoComoTal() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(403))

        assertEquals(ErrorApp.SinPermiso(MotivoSinPermiso.GENERAL), errorAlPedirlos())
    }

    @Test
    fun unaSesionRechazadaSeSigueInformandoComoTal() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(401))

        assertEquals(ErrorApp.SesionExpirada, errorAlPedirlos())
    }
}
