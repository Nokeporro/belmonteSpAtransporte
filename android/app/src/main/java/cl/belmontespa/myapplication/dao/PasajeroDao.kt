// Accede a personas por la huella de su documento, sin almacenar el documento original.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.belmontespa.myapplication.model.PasajeroEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PasajeroDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    // Reutiliza la persona existente cuando la misma huella ya estaba registrada.
    suspend fun insertar(pasajero: PasajeroEntity): Long

    @Query("SELECT * FROM pasajeros WHERE dni_hash = :dniHash")
    // Busca una persona por su huella de documento.
    suspend fun obtener(dniHash: String): PasajeroEntity?

    @Query("SELECT * FROM pasajeros ORDER BY nombre")
    // Emite la lista de personas por nombre y la actualiza cuando cambian los datos.
    fun observarTodos(): Flow<List<PasajeroEntity>>
}
