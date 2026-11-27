/*
 * Prepara una base Room en memoria, una sesión de prueba y datos ficticios. Al terminar, cierra la
 * base y devuelve la configuración compartida a sus valores normales.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 */
package cl.belmontespa.myapplication

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.database.AppDatabase
import cl.belmontespa.myapplication.database.SemillaDemo
import cl.belmontespa.myapplication.lugares.LugaresPlaces
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.session.SesionStore
import cl.belmontespa.myapplication.util.Reloj
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.rules.ExternalResource

class EntornoPruebas(private val reloj: Clock = Reloj.santiago) : ExternalResource() {
    lateinit var db: AppDatabase
        private set
    lateinit var sesiones: SesionStore
        private set
    lateinit var local: SoporteLocal
        private set

    // Prepara recursos nuevos antes de cada caso que use esta regla de JUnit.
    override fun before() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        // La base vive en memoria y se inicia con datos ficticios; no abre la base guardada del usuario.
        db = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).addCallback(SemillaDemo(reloj)).build()
        sesiones = SesionStore(PreferenciasEnMemoria(), reloj)
        // Las pantallas obtendrán esta base y esta sesión al pedir las instancias compartidas.
        AppDatabase.reemplazarParaPruebas(db)
        SesionStore.reemplazarParaPruebas(sesiones)
        // Fuerza el camino local y evita que las pruebas de interfaz dependan del backend o de Google Places.
        SoporteLocal.modoLocalPorDefecto = true
        LugaresPlaces.habilitadoPorDefecto = false
        local = SoporteLocal(db, sesiones, reloj)
    }

    // Devuelve las instancias y opciones compartidas a su estado normal y libera la base en memoria.
    override fun after() {
        AppDatabase.reemplazarParaPruebas(null)
        SesionStore.reemplazarParaPruebas(null)
        SoporteLocal.modoLocalPorDefecto = BuildConfig.MODO_LOCAL
        LugaresPlaces.habilitadoPorDefecto = BuildConfig.PLACES_CONFIGURADO
        db.close()
    }
}

// Guarda la sesión de este caso en memoria para que no quede persistida entre pruebas.
private class PreferenciasEnMemoria : DataStore<Preferences> {
    private val contenido = MutableStateFlow(emptyPreferences())
    // Protege la actualización de preferencias cuando coinciden varias corrutinas.
    private val mutex = Mutex()
    override val data: Flow<Preferences> = contenido
    // Transforma el valor actual y publica el nuevo sin permitir una escritura intercalada.
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = mutex.withLock {
        transform(contenido.value).also { contenido.value = it }
    }
}
