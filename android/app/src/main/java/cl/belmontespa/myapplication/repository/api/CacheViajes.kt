// Mantiene en Room una copia de las respuestas de viajes para que las pantallas puedan observarlas.
package cl.belmontespa.myapplication.repository.api

import androidx.room.withTransaction
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.dto.ViajeResponse
import cl.belmontespa.myapplication.repository.dto.aGuardable
import retrofit2.HttpException

internal class CacheViajes(private val local: SoporteLocal) {
    private val api get() = ApiClient.de(local.sesiones)

    // Guarda cada viaje con sus pasajeros dentro de una transacción y recuerda cuándo se descargó.
    suspend fun guardar(viajes: List<ViajeResponse>) {
        val descargadoEn = local.clock.millis()
        local.db.withTransaction {
            for (viaje in viajes) {
                // Si una respuesta omite el nombre, aprovecha el nombre que ya se había descargado.
                val conocidos = viaje.pasajeros
                    .filter { it.nombre == null }
                    .mapNotNull { pasajero -> local.db.pasajeroDao().obtener(pasajero.dniHash)?.let { pasajero.dniHash to it.nombre } }
                    .toMap()
                val guardable = viaje.aGuardable(descargadoEn, conocidos)
                local.db.viajeDao().guardarConPasajeros(guardable.viaje, guardable.pasajeros, guardable.detalles)
            }
        }
    }

    // Vuelve a consultar un detalle; si ya no existe o no está permitido, elimina también su copia local.
    suspend fun refrescar(folio: String): Resultado<Unit> = intentar {
        try {
            guardar(listOf(api.viaje(folio)))
        } catch (e: HttpException) {
            if (e.code() == 403 || e.code() == 404) {
                local.db.withTransaction {
                    // También descarta los cambios que ya no pueden aplicarse a este viaje.
                    local.db.operacionPendienteDao().borrarDelViaje(folio)
                    local.db.viajeDao().borrar(folio)
                }
            }
            throw e
        }
        Resultado.Exito(Unit)
    }
}
