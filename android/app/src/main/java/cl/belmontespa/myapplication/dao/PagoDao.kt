// Accede a los pagos locales usados por la demo; cada pago está ligado a un folio.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import cl.belmontespa.myapplication.model.PagoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PagoDao {
    @Insert
    // Crea el pago; las restricciones de la tabla impiden duplicar su identidad o folio.
    suspend fun insertar(pago: PagoEntity)

    @Upsert
    // Guarda el nuevo estado del pago conservando su identificador.
    suspend fun guardar(pago: PagoEntity)

    @Query("SELECT * FROM pagos WHERE hash = :hash")
    // Busca un pago por su código único.
    suspend fun obtener(hash: String): PagoEntity?

    @Query("SELECT * FROM pagos WHERE folio = :folio")
    // Localiza el pago asociado a un folio si lo tiene.
    suspend fun obtenerDelViaje(folio: String): PagoEntity?

    @Query("SELECT * FROM pagos ORDER BY CAST(substr(folio, 4) AS INTEGER) DESC")
    // Ordena por el número del folio, no por su texto, para dejar primero los viajes más recientes.
    fun observarTodos(): Flow<List<PagoEntity>>
}
