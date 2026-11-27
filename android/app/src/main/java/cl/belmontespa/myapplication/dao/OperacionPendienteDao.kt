// Guarda los cambios de estado del conductor que aún no confirmó el servidor.
// Las consultas conservan el orden de creación y distinguen a la cuenta dueña de cada cambio.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.belmontespa.myapplication.model.OperacionPendienteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OperacionPendienteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    // Guarda la operación por su identificador; reemplaza solo si ese mismo identificador ya existe.
    suspend fun insertar(operacion: OperacionPendienteEntity)

    @Query("SELECT * FROM operaciones_pendientes WHERE cuenta = :cuenta ORDER BY creado_en")
    // Permite que las pantallas muestren todos los avisos pendientes de su usuario.
    fun observarDeCuenta(cuenta: String): Flow<List<OperacionPendienteEntity>>

    @Query("SELECT * FROM operaciones_pendientes WHERE folio = :folio ORDER BY creado_en")
    // Permite combinar el detalle del viaje con los cambios que espera enviar.
    fun observarDelViaje(folio: String): Flow<List<OperacionPendienteEntity>>

    @Query("SELECT * FROM operaciones_pendientes WHERE cuenta = :cuenta AND estado_envio = 'PENDIENTE' ORDER BY creado_en")
    // Lee solo los cambios listos para envío; excluye los que ya quedaron en conflicto.
    suspend fun pendientesDeLaCuenta(cuenta: String): List<OperacionPendienteEntity>

    @Query("SELECT DISTINCT folio FROM operaciones_pendientes WHERE cuenta = :cuenta AND estado_envio = 'CONFLICTO'")
    // Obtiene los viajes detenidos para no enviar cambios posteriores fuera de orden.
    suspend fun foliosEnConflicto(cuenta: String): List<String>

    @Query("SELECT COUNT(*) FROM operaciones_pendientes WHERE folio = :folio")
    // Indica si un viaje ya tiene una cola que se debe respetar antes de mandar otro cambio.
    suspend fun contarDelViaje(folio: String): Int

    @Query("SELECT COUNT(*) FROM operaciones_pendientes WHERE cuenta = :cuenta COLLATE NOCASE")
    // Cuenta sin distinguir mayúsculas del correo, para identificar siempre a la misma cuenta.
    suspend fun contarDeLaCuenta(cuenta: String): Int

    @Query("SELECT COUNT(*) FROM operaciones_pendientes WHERE cuenta <> :cuenta COLLATE NOCASE")
    // Detecta cambios ajenos antes de iniciar sesión con otro usuario.
    suspend fun contarDeOtraCuenta(cuenta: String): Int

    @Query("UPDATE operaciones_pendientes SET estado_envio = 'CONFLICTO', mensaje_error = :mensaje WHERE id = :id")
    // Conserva la operación y el motivo para que la persona decida qué hacer.
    suspend fun marcarConflicto(id: String, mensaje: String?)

    @Query("DELETE FROM operaciones_pendientes WHERE id = :id")
    // Retira una operación después de recibir confirmación del servidor.
    suspend fun borrar(id: String)

    @Query("DELETE FROM operaciones_pendientes WHERE folio = :folio")
    // Descarta toda la cola de un viaje, por decisión del usuario o pérdida de acceso.
    suspend fun borrarDelViaje(folio: String)
}
