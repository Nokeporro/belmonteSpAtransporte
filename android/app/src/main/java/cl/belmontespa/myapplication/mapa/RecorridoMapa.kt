package cl.belmontespa.myapplication.mapa

import cl.belmontespa.myapplication.model.Ubicacion
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

// El mapa consulta los lugares del viaje; no crea otra ubicación ni modifica la solicitud.
internal data class RecorridoMapa(val origen: Ubicacion, val destino: Ubicacion) {
    fun ubicacion(tipo: PuntoMapa): Ubicacion = when (tipo) {
        PuntoMapa.ORIGEN -> origen
        PuntoMapa.DESTINO -> destino
    }

    // GeoJSON exige longitud antes de latitud. Solo incluye el tipo del punto, sin datos de personas.
    fun geoJsonPunto(tipo: PuntoMapa): String = buildJsonObject {
        put("type", "Feature")
        putJsonObject("geometry") {
            put("type", "Point")
            put("coordinates", ubicacion(tipo).coordenadasJson())
        }
        putJsonObject("properties") { put("tipo", tipo.name) }
    }.toString()

    // Esta línea es una referencia directa entre puntos; no representa una ruta por calles.
    fun geoJsonLinea(): String = buildJsonObject {
        put("type", "Feature")
        putJsonObject("geometry") {
            put("type", "LineString")
            put("coordinates", buildJsonArray {
                add(origen.coordenadasJson())
                add(destino.coordenadasJson())
            })
        }
        putJsonObject("properties") { }
    }.toString()
}

internal enum class PuntoMapa { ORIGEN, DESTINO }

// Rechaza valores que no se pueden representar antes de llamar al motor nativo del mapa.
internal fun recorridoParaMapa(origen: Ubicacion, destino: Ubicacion): RecorridoMapa? =
    if (origen.coordenadasValidas() && destino.coordenadasValidas()) RecorridoMapa(origen, destino) else null

private fun Ubicacion.coordenadasValidas(): Boolean =
    latitud.isFinite() && longitud.isFinite() && latitud in -90.0..90.0 && longitud in -180.0..180.0

private fun Ubicacion.coordenadasJson() = buildJsonArray {
    add(longitud)
    add(latitud)
}
