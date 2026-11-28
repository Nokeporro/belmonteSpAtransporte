package cl.belmontespa.myapplication.mapa

import cl.belmontespa.myapplication.model.Ubicacion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

// Verifica las coordenadas reales y los casos que podrían romper el mapa sin necesitar Android ni red.
class RecorridoMapaTest {
    private val origen = Ubicacion("Origen ficticio", "Pudahuel", "Metropolitana", -33.392975, -70.785803)
    private val destino = Ubicacion("Destino ficticio", "Las Condes", "Metropolitana", -33.41152, -70.575384)

    @Test fun cadaMarcadorUsaElLugarCorrespondienteYElOrdenLongitudLatitud() {
        val recorrido = requireNotNull(recorridoParaMapa(origen, destino))
        PuntoMapa.entries.forEach { tipo ->
            val punto = Json.parseToJsonElement(recorrido.geoJsonPunto(tipo)).jsonObject
            val geometry = punto.getValue("geometry").jsonObject
            val coordenadas = geometry.getValue("coordinates").jsonArray
            val lugar = if (tipo == PuntoMapa.ORIGEN) origen else destino
            assertEquals("Point", geometry.getValue("type").jsonPrimitive.content)
            assertEquals(lugar.longitud, coordenadas[0].jsonPrimitive.double, 0.0)
            assertEquals(lugar.latitud, coordenadas[1].jsonPrimitive.double, 0.0)
            assertEquals(tipo.name, punto.getValue("properties").jsonObject.getValue("tipo").jsonPrimitive.content)
        }
    }

    @Test fun laLineaEmpiezaEnOrigenYTerminaEnDestinoSinAgregarPuntosFicticios() {
        val recorrido = requireNotNull(recorridoParaMapa(origen, destino))
        val geometry = Json.parseToJsonElement(recorrido.geoJsonLinea()).jsonObject.getValue("geometry").jsonObject
        val coordenadas = geometry.getValue("coordinates").jsonArray
        assertEquals("LineString", geometry.getValue("type").jsonPrimitive.content)
        assertEquals(2, coordenadas.size)
        assertEquals(origen.longitud, coordenadas[0].jsonArray[0].jsonPrimitive.double, 0.0)
        assertEquals(destino.longitud, coordenadas[1].jsonArray[0].jsonPrimitive.double, 0.0)
        assertEquals(destino.latitud, coordenadas[1].jsonArray[1].jsonPrimitive.double, 0.0)
    }

    @Test fun coordenadasNoNumericasOFueraDeRangoImpidenAbrirElMapa() {
        val invalidos = listOf(
            origen.copy(latitud = Double.NaN), origen.copy(longitud = Double.NaN),
            origen.copy(latitud = Double.POSITIVE_INFINITY), origen.copy(longitud = Double.NEGATIVE_INFINITY),
            origen.copy(latitud = 90.0001), origen.copy(latitud = -90.0001),
            origen.copy(longitud = 180.0001), origen.copy(longitud = -180.0001),
        )
        invalidos.forEach { lugar ->
            assertNull(recorridoParaMapa(lugar, destino))
            assertNull(recorridoParaMapa(origen, lugar))
        }
    }

    @Test fun admiteCeroYLosLimitesGeograficosSinConfundirlosConDatosAusentes() {
        assertNotNull(recorridoParaMapa(origen.copy(latitud = 0.0, longitud = 0.0), destino))
        assertNotNull(recorridoParaMapa(origen.copy(latitud = -90.0, longitud = -180.0), destino.copy(latitud = 90.0, longitud = 180.0)))
    }

    @Test fun dosLugaresConLasMismasCoordenadasConservanSusDireccionesYLaLinea() {
        val otro = origen.copy(direccion = "Otra dirección ficticia")
        val recorrido = requireNotNull(recorridoParaMapa(origen, otro))
        assertEquals(origen, recorrido.ubicacion(PuntoMapa.ORIGEN))
        assertEquals(otro, recorrido.ubicacion(PuntoMapa.DESTINO))
        val geometry = Json.parseToJsonElement(recorrido.geoJsonLinea()).jsonObject.getValue("geometry").jsonObject
        assertEquals(2, geometry.getValue("coordinates").jsonArray.size)
    }

    @Test fun elGeoJsonSoloIncluyeGeometriaYElTipoDePunto() {
        val recorrido = requireNotNull(recorridoParaMapa(origen, destino))
        PuntoMapa.entries.forEach { tipo ->
            val json = recorrido.geoJsonPunto(tipo)
            val propiedades = Json.parseToJsonElement(json).jsonObject.getValue("properties").jsonObject
            assertEquals(setOf("tipo"), propiedades.keys)
            assertFalse(json.contains(origen.direccion))
            assertFalse(json.contains(destino.direccion))
        }
    }
}
