/*
 * Comprueba cómo se explica que no se pudieran cargar los catálogos que llenan los formularios.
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
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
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

    private suspend fun errorAlPedirlos(): ErrorApp =
        (CatalogoRepository(local).obtenerCatalogos() as Resultado.Fallo).error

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
