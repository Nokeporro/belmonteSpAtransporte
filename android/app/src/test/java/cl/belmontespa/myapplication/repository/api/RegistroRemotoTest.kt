/*
 * Comprueba qué ocurre cuando el servidor no responde a tiempo al registrar una cuenta solicitante.
 * Se ejecuta en la JVM con el cliente HTTP real de la app y un servidor simulado; el plazo es corto
 * para provocar un tiempo agotado verdadero sin esperar.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.database.AppDatabase
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.RegistroSolicitante
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.sesionesEnMemoria
import cl.belmontespa.myapplication.view.components.mensajeRes
import cl.belmontespa.myapplication.viewmodel.instanciarSinConstructor
import java.time.Clock
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class RegistroRemotoTest {

    private val servidor = MockWebServer()
    private val sesiones = sesionesEnMemoria()

    // El registro no guarda nada en el teléfono: la base solo hace falta para construir el soporte.
    private val local = SoporteLocal(
        instanciarSinConstructor(Class.forName("${AppDatabase::class.java.name}_Impl")) as AppDatabase,
        sesiones, Clock.systemUTC(), modoLocal = false,
    )

    private val registro = RegistroSolicitante(
        "Persona de Prueba", "nueva@ejemplo.cl", null, "Clave12345", "Empresa de Prueba SpA", "76.543.210-3",
    )

    @Before
    fun abrir() {
        servidor.start()
        ApiClient.reemplazarParaPruebas(sesiones, ApiClient.crear(sesiones, servidor.url("/").toString(), plazoMilis = 500))
    }

    @After
    fun cerrar() {
        ApiClient.reemplazarParaPruebas(sesiones, null)
        servidor.shutdown()
    }

    @Test
    fun siElRegistroNoRespondeSeAvisaQueLaCuentaPuedeExistirYNoSeReintenta() = runBlocking {
        servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))

        val resultado = AuthRemoto(local).registrarSolicitante(registro)

        assertEquals(R.string.error_registro_sin_respuesta, (resultado as Resultado.Fallo).error.mensajeRes())
        assertNotNull(servidor.takeRequest(1, TimeUnit.SECONDS))
        // Da tiempo a que aparezca un reintento tardío antes de confirmar que no hubo otro envío.
        assertNull(servidor.takeRequest(700, TimeUnit.MILLISECONDS))
    }

    // Si la petición no alcanzó a salir, la cuenta no pudo crearse: se sigue diciendo que no hay conexión.
    @Test
    fun sinServidorAlQueLlegarSeInformaSinConexion() = runBlocking {
        servidor.shutdown()

        val resultado = AuthRemoto(local).registrarSolicitante(registro)

        assertEquals(Resultado.Fallo(ErrorApp.SinConexion), resultado)
    }

    @Test
    fun unRechazoDelServidorConservaSuMensaje() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(409).setBody("""{"message":"El correo ya está registrado."}"""))

        val resultado = AuthRemoto(local).registrarSolicitante(registro)

        assertEquals(Resultado.Fallo(ErrorApp.Conflicto("El correo ya está registrado.")), resultado)
    }
}
