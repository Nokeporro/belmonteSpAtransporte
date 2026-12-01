/*
 * Comprueba la búsqueda de direcciones en Nominatim: qué se pide, cómo se leen las respuestas y el
 * límite de una consulta por segundo.
 * Se ejecuta en la JVM con un servidor simulado; no consulta el servicio real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Ubicacion
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BusquedaLugaresTest {

    private val servidor = MockWebServer()
    private lateinit var nominatim: Nominatim

    @Before
    fun abrir() {
        servidor.start()
        nominatim = Nominatim(servidor.url("/").toString())
    }

    @After
    fun cerrar() = servidor.shutdown()

    private fun responder(cuerpo: String) = servidor.enqueue(MockResponse().setBody(cuerpo))

    private fun lugar(
        nombre: String = "", categoria: String = "place", direccion: String = "",
        lat: String = "-33.4", lon: String = "-70.6",
    ) = """{"name":"$nombre","category":"$categoria","lat":"$lat","lon":"$lon","address":{$direccion},"otro":"se ignora"}"""

    private fun buscar(vararg respuestas: String): List<Ubicacion> {
        responder(respuestas.joinToString(prefix = "[", postfix = "]"))
        return (runBlocking { nominatim.buscar("texto") } as Resultado.Exito).valor
    }

    @Test
    fun pideCincoResultadosDeChileEnEspanolYSeIdentificaSinDatosPersonales() {
        responder("[]")

        runBlocking { nominatim.buscar("  Av. Apoquindo 5400 ") }

        val pedido = servidor.takeRequest()
        val direccion = pedido.requestUrl!!
        assertEquals("/search", direccion.encodedPath)
        assertEquals("Av. Apoquindo 5400", direccion.queryParameter("q"))
        assertEquals("cl", direccion.queryParameter("countrycodes"))
        assertEquals("es", direccion.queryParameter("accept-language"))
        assertEquals("1", direccion.queryParameter("addressdetails"))
        assertEquals("5", direccion.queryParameter("limit"))
        assertEquals("jsonv2", direccion.queryParameter("format"))
        assertEquals(Nominatim.AGENTE, pedido.getHeader("User-Agent"))
        assertTrue(Regex("""BelmonteTraslados/[\d.]+ \(Android\)""").matches(Nominatim.AGENTE))
    }

    @Test
    fun unEstablecimientoUsaSuNombreYLasCoordenadasQuedanConSeisDecimales() {
        val resultado = buscar(
            lugar(
                "Aeropuerto Arturo Merino Benítez", "aeroway",
                """"road":"Camino Aeropuerto","city":"Pudahuel","state":"Región Metropolitana de Santiago"""",
                lat = "-33.39297512", lon = "-70.78580349",
            ),
        )

        assertEquals(
            Ubicacion("Aeropuerto Arturo Merino Benítez", "Pudahuel", "Región Metropolitana de Santiago", -33.392975, -70.785803),
            resultado.single(),
        )
    }

    @Test
    fun unaDireccionUsaCalleYNumero() {
        val resultado = buscar(lugar(direccion = """"road":"Avenida Apoquindo","house_number":"5400","city":"Las Condes""""))

        assertEquals("Avenida Apoquindo 5400", resultado.single().direccion)
    }

    @Test
    fun unaCalleOUnaLocalidadNoSeTratanComoEstablecimiento() {
        val resultado = buscar(
            lugar("Avenida Apoquindo", "highway", """"road":"Avenida Apoquindo","house_number":"100""""),
            lugar("Caleta sin calle", "place", """"state":"Región de Aysén""""),
        )

        assertEquals(listOf("Avenida Apoquindo 100", "Caleta sin calle"), resultado.map { it.direccion })
    }

    @Test
    fun laComunaTomaLaPrimeraDivisionDisponible() {
        val resultado = buscar(
            lugar("A", "amenity", """"city":"Ciudad","town":"Pueblo""""),
            lugar("B", "amenity", """"town":"Pueblo","village":"Aldea""""),
            lugar("C", "amenity", """"village":"Aldea","municipality":"Municipio""""),
            lugar("D", "amenity", """"municipality":"Municipio""""),
            lugar("E", "amenity", """"state":"Región de Valparaíso""""),
        )

        assertEquals(listOf("Ciudad", "Pueblo", "Aldea", "Municipio", ""), resultado.map { it.comuna })
        assertEquals("Región de Valparaíso", resultado.last().region)
    }

    @Test
    fun enElGranSantiagoLaComunaSaleDeSuburbSoloCuandoCityDiceSantiago() {
        // Casos observados en el servicio real: con city = «Santiago», la comuna verdadera llega en suburb.
        val resultado = buscar(
            lugar("A", "amenity", """"suburb":"Las Condes","city":"Santiago""""),
            lugar("B", "amenity", """"city":"Santiago""""),
            lugar("C", "amenity", """"suburb":"Reñaca","city":"Viña del Mar""""),
            lugar("D", "amenity", """"suburb":"Providencia","city":"Providencia""""),
        )

        assertEquals(listOf("Las Condes", "Santiago", "Viña del Mar", "Providencia"), resultado.map { it.comuna })
    }

    @Test
    fun laDireccionSeLimitaADoscientosCaracteres() {
        assertEquals(200, buscar(lugar("x".repeat(250), "amenity")).single().direccion.length)
    }

    @Test
    fun seDescartanResultadosSinTextoConCoordenadasInvalidasORepetidos() {
        val resultado = buscar(
            lugar(),
            lugar("Sin latitud", "amenity", lat = "no"),
            lugar("Fuera del mapa", "amenity", lon = "-270.0"),
            lugar("Plaza", "amenity"),
            lugar("Plaza", "amenity"),
        )

        assertEquals(listOf("Plaza"), resultado.map { it.direccion })
    }

    @Test
    fun sinCoincidenciasLaListaLlegaVacia() {
        assertTrue(buscar().isEmpty())
    }

    @Test
    fun sinConexionOConUnRechazoDelServicioDevuelveUnFallo() {
        servidor.enqueue(MockResponse().setResponseCode(429))
        assertTrue(runBlocking { nominatim.buscar("texto") } is Resultado.Fallo)

        servidor.shutdown()
        assertEquals(Resultado.Fallo(ErrorApp.SinConexion), runBlocking { Nominatim("http://localhost:1/").buscar("texto") })
    }

    @Test
    fun unTextoVacioNoConsultaElServicio() {
        assertEquals(Resultado.Exito(emptyList<Ubicacion>()), runBlocking { nominatim.buscar("   ") })
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun noEmpiezaMasDeUnaConsultaPorSegundoAunqueSePidanALaVez() {
        repeat(3) { responder("[]") }

        val inicio = System.nanoTime()
        runBlocking { List(3) { async { nominatim.buscar("texto $it") } }.awaitAll() }
        val transcurrido = (System.nanoTime() - inicio) / 1_000_000

        assertEquals(3, servidor.requestCount)
        assertTrue("tres consultas en $transcurrido ms", transcurrido >= 2_000)
    }
}
