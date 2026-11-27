// Acceso a la copia local de viajes y sus pasajeros.
// Transaction mantiene coherentes las lecturas y escrituras que necesitan varias tablas.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import cl.belmontespa.myapplication.model.PasajeroEntity
import cl.belmontespa.myapplication.model.ViajeConPasajeros
import cl.belmontespa.myapplication.model.ViajeEntity
import cl.belmontespa.myapplication.model.ViajePasajeroEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ViajeDao {
    @Upsert
    // Inserta o actualiza los datos principales del viaje por folio.
    abstract suspend fun guardar(viaje: ViajeEntity)

    @Upsert
    // Actualiza los nombres recibidos sin duplicar la identidad del pasajero.
    abstract suspend fun guardarPasajeros(pasajeros: List<PasajeroEntity>)

    @Upsert
    // Guarda la relación con cada pasajero y su posible hora de abordaje.
    abstract suspend fun guardarDetalles(detalles: List<ViajePasajeroEntity>)

    @Query("DELETE FROM viaje_pasajeros WHERE folio = :folio")
    // Retira las relaciones anteriores antes de reemplazar el detalle descargado.
    abstract suspend fun borrarDetalles(folio: String)

    @Query("DELETE FROM viajes WHERE folio = :folio")
    // Borra un viaje de la caché; no envía una eliminación al servidor.
    abstract suspend fun borrar(folio: String)

    @Query("DELETE FROM operaciones_pendientes")
    // Elimina la cola local como parte de la limpieza completa de caché.
    abstract suspend fun borrarOperaciones()

    @Query("DELETE FROM viajes")
    // Retira los viajes locales y sus relaciones de pasajeros por la regla de la tabla.
    abstract suspend fun borrarViajes()

    @Query("DELETE FROM pasajeros")
    // Limpia los nombres de pasajeros después de retirar los viajes relacionados.
    abstract suspend fun borrarPasajeros()

    @Transaction
    // Respeta el orden de dependencias y deshace todo si falla alguna eliminación.
    open suspend fun borrarCache() {
        borrarOperaciones()
        borrarViajes()
        borrarPasajeros()
    }

    @Transaction
    // Reemplaza el detalle completo de una vez para que la pantalla no vea datos mezclados.
    open suspend fun guardarConPasajeros(
        viaje: ViajeEntity,
        pasajeros: List<PasajeroEntity>,
        detalles: List<ViajePasajeroEntity>,
    ) {
        guardar(viaje)
        borrarDetalles(viaje.folio)
        guardarPasajeros(pasajeros)
        guardarDetalles(detalles)
    }

    @Query("SELECT * FROM viajes WHERE folio = :folio")
    // Lee solo la fila principal del viaje, sin cargar sus relaciones.
    abstract suspend fun obtener(folio: String): ViajeEntity?

    @Transaction
    @Query("SELECT * FROM viajes WHERE folio = :folio")
    // Emite el viaje con sus pasajeros cada vez que la base cambia.
    abstract fun observar(folio: String): Flow<ViajeConPasajeros?>

    @Transaction
    @Query(
        """
        SELECT * FROM viajes
        WHERE (:correoSolicitante IS NULL OR correo_solicitante = :correoSolicitante)
          AND (:correoConductor IS NULL OR correo_conductor = :correoConductor)
          AND (:estado IS NULL OR estado = :estado)
          AND (:fecha IS NULL OR substr(fh_agenda, 1, 10) = :fecha)
        ORDER BY
          CASE WHEN :ascendente THEN fh_agenda END ASC,
          CASE WHEN :ascendente THEN folio_correlativo END ASC,
          fh_agenda DESC,
          folio_correlativo DESC
        """,
    )
    // Cada filtro null se ignora; ordena agenda activa hacia adelante e historial hacia atrás.
    abstract fun observarLista(
        correoSolicitante: String?,
        correoConductor: String?,
        estado: String?,
        fecha: String?,
        ascendente: Boolean,
    ): Flow<List<ViajeConPasajeros>>

    @Transaction
    @Query(
        """
        SELECT * FROM viajes
        WHERE correo_conductor = :correo
          AND ((estado IN ('ASIGNADO', 'EN_CURSO', 'FINALIZADO') AND substr(fh_agenda, 1, 10) = :fecha)
               OR (:incluirEnCursoAnterior AND estado = 'EN_CURSO' AND substr(fh_agenda, 1, 10) < :fecha))
        ORDER BY fh_agenda ASC, folio_correlativo ASC
        """,
    )
    // Incluye los viajes del día y, cuando se pide, uno de días anteriores que todavía sigue en curso.
    abstract fun observarAgendaConductor(
        correo: String,
        fecha: String,
        incluirEnCursoAnterior: Boolean,
    ): Flow<List<ViajeConPasajeros>>
}
