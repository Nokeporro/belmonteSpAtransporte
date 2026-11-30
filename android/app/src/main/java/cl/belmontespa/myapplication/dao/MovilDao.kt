// Consultas y escrituras de vehículos en Room, la base local de Android.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import cl.belmontespa.myapplication.model.MovilEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovilDao {
    @Insert
    // Crea un vehículo nuevo y falla si su patente ya está registrada.
    suspend fun insertar(movil: MovilEntity)

    @Upsert
    // Inserta si falta el vehículo o actualiza su fila si ya existe: eso significa Upsert.
    suspend fun guardar(movil: MovilEntity)

    @Query("SELECT * FROM moviles WHERE patente = :patente")
    // Busca una patente una sola vez; null indica que no está guardada.
    suspend fun obtener(patente: String): MovilEntity?

    @Query("SELECT * FROM moviles ORDER BY patente")
    // Mantiene un listado actualizado automáticamente y ordenado por patente.
    fun observarTodos(): Flow<List<MovilEntity>>
}
