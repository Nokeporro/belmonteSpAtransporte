// Acceso a las autorizaciones conductor/vehículo guardadas en el teléfono.
// Room genera estas funciones a partir de las anotaciones; Flow avisa cuando cambian los registros.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.belmontespa.myapplication.model.HabilitacionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabilitacionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    // Ignora una pareja repetida en vez de crear una segunda autorización.
    suspend fun insertar(habilitacion: HabilitacionEntity): Long

    @Query("SELECT * FROM habilitaciones WHERE patente = :patente")
    // Emite los conductores autorizados para la patente indicada.
    fun observarDelMovil(patente: String): Flow<List<HabilitacionEntity>>

    @Query("SELECT * FROM habilitaciones WHERE correo_conductor = :correo ORDER BY patente")
    // Emite los vehículos permitidos para el conductor, ordenados por patente.
    fun observarDelConductor(correo: String): Flow<List<HabilitacionEntity>>
}
