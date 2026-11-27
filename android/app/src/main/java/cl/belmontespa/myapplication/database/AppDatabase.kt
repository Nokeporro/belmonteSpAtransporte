// Define la base Room del teléfono y entrega los accesos a sus tablas.
// La misma instancia se comparte entre pantallas, repositorios y trabajos en segundo plano.
package cl.belmontespa.myapplication.database

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.dao.HabilitacionDao
import cl.belmontespa.myapplication.dao.MovilDao
import cl.belmontespa.myapplication.dao.OperacionPendienteDao
import cl.belmontespa.myapplication.dao.PagoDao
import cl.belmontespa.myapplication.dao.PasajeroDao
import cl.belmontespa.myapplication.dao.UsuarioDao
import cl.belmontespa.myapplication.dao.ViajeDao
import cl.belmontespa.myapplication.dao.ViajePasajeroDao
import cl.belmontespa.myapplication.model.HabilitacionEntity
import cl.belmontespa.myapplication.model.MovilEntity
import cl.belmontespa.myapplication.model.OperacionPendienteEntity
import cl.belmontespa.myapplication.model.PagoEntity
import cl.belmontespa.myapplication.model.PasajeroEntity
import cl.belmontespa.myapplication.model.UsuarioEntity
import cl.belmontespa.myapplication.model.ViajeEntity
import cl.belmontespa.myapplication.model.ViajePasajeroEntity

@Database(
    entities = [
        UsuarioEntity::class,
        MovilEntity::class,
        HabilitacionEntity::class,
        ViajeEntity::class,
        PasajeroEntity::class,
        ViajePasajeroEntity::class,
        PagoEntity::class,
        OperacionPendienteEntity::class,
    ],
    version = 2,
)
abstract class AppDatabase : RoomDatabase() {
    // Entrega las operaciones de cuentas locales.
    abstract fun usuarioDao(): UsuarioDao
    // Entrega las operaciones de vehículos locales.
    abstract fun movilDao(): MovilDao
    // Entrega las autorizaciones conductor/vehículo.
    abstract fun habilitacionDao(): HabilitacionDao
    // Entrega los viajes y las consultas con sus pasajeros.
    abstract fun viajeDao(): ViajeDao
    // Entrega las personas identificadas por su huella de documento.
    abstract fun pasajeroDao(): PasajeroDao
    // Entrega las asociaciones y marcas de abordaje.
    abstract fun viajePasajeroDao(): ViajePasajeroDao
    // Entrega los registros de pago de la demo.
    abstract fun pagoDao(): PagoDao
    // Entrega la cola de cambios aún sin confirmar por el servidor.
    abstract fun operacionPendienteDao(): OperacionPendienteDao

    companion object {
        const val NOMBRE = "belmonte_local.db"

        @Volatile
        private var instancia: AppDatabase? = null

        // Crea la base una sola vez; la sincronización evita dos instancias al iniciar tareas al mismo tiempo.
        fun getDatabase(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: crear(context.applicationContext).also { instancia = it }
            }

        // Registra las migraciones y carga datos ficticios únicamente si la variante activa la semilla.
        private fun crear(context: Context): AppDatabase {
            val constructor = Room.databaseBuilder(context, AppDatabase::class.java, NOMBRE)
                .addMigrations(MIGRACION_1_2)
            if (BuildConfig.CON_SEMILLA) constructor.addCallback(SemillaDemo())
            return constructor.build()
        }

        @VisibleForTesting
        // Permite sustituir la base compartida por una base temporal de prueba.
        fun reemplazarParaPruebas(db: AppDatabase?) {
            instancia = db
        }

        // Cambio de estructura desde la versión 1 a la 2; no elimina ni recrea las tablas.
        val MIGRACION_1_2 = object : Migration(1, 2) {
            // Agrega las columnas de clave temporal conservando los usuarios existentes.
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN password_temporal_sha256 TEXT")
                db.execSQL("ALTER TABLE usuarios ADD COLUMN password_temporal_expira INTEGER")
            }
        }
    }
}
