// Accede a las cuentas locales de la demo usando el correo como identificador.
package cl.belmontespa.myapplication.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import cl.belmontespa.myapplication.model.UsuarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Insert
    // Crea una cuenta y deja que Room rechace los correos duplicados.
    suspend fun insertar(usuario: UsuarioEntity)

    @Upsert
    // Inserta o actualiza el registro completo de la cuenta.
    suspend fun guardar(usuario: UsuarioEntity)

    @Query("SELECT * FROM usuarios WHERE correo = :correo")
    // Lee una cuenta una sola vez para comprobar credenciales o aplicar una operación.
    suspend fun obtener(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE correo = :correo")
    // Emite la cuenta cada vez que cambia su fila.
    fun observar(correo: String): Flow<UsuarioEntity?>

    @Query("SELECT * FROM usuarios WHERE rol = :rol ORDER BY nombre")
    // Separa conductores, administradores o solicitantes y ordena por nombre.
    fun observarPorRol(rol: String): Flow<List<UsuarioEntity>>

    @Query("SELECT * FROM usuarios WHERE rol = 'SOLICITANTE' AND estado_solicitante = 'PENDIENTE'")
    // Selecciona solo cuentas solicitantes que aún esperan aprobación.
    suspend fun listarSolicitantesPendientes(): List<UsuarioEntity>
}
