// Gestiona la relación entre un viaje y sus pasajeros, incluida la confirmación de abordaje.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.belmontespa.myapplication.model.ViajePasajeroEntity

@Dao
interface ViajePasajeroDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    // Evita duplicar una persona dentro del mismo viaje.
    suspend fun insertar(detalle: ViajePasajeroEntity): Long

    @Query("SELECT * FROM viaje_pasajeros WHERE folio = :folio")
    // Obtiene las asociaciones para comprobar capacidad y documentos ya registrados.
    suspend fun obtenerDelViaje(folio: String): List<ViajePasajeroEntity>

    @Query(
        "UPDATE viaje_pasajeros SET fh_abordaje = :fhAbordaje " +
            "WHERE folio = :folio AND dni_hash = :dniHash AND fh_abordaje IS NULL",
    )
    // Solo escribe si no había una hora; repetir la confirmación conserva la primera marca.
    suspend fun marcarAbordaje(folio: String, dniHash: String, fhAbordaje: String): Int

    @Query("UPDATE viaje_pasajeros SET fh_abordaje = NULL WHERE folio = :folio")
    // Al cambiar de vehículo o rechazarse la asignación, todos deben volver a registrar su abordaje.
    suspend fun limpiarAbordaje(folio: String)
}
