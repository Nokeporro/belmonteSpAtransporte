/*
 * Crea preferencias y sesiones en memoria con una hora fija. Permite probar las llamadas HTTP sin
 * guardar la sesión real del teléfono.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 */
package cl.belmontespa.myapplication.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.session.SesionStore
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Sustituye el archivo de DataStore por una fuente de preferencias que vive solo durante la prueba.
class PreferenciasEnMemoria : DataStore<Preferences> {
    private val contenido = MutableStateFlow(emptyPreferences())
    // El candado evita que dos cambios de preferencias lean y reemplacen el mismo valor al mismo tiempo.
    private val mutex = Mutex()
    override val data: Flow<Preferences> = contenido
    // Aplica el cambio y publica las preferencias nuevas dentro de la misma sección protegida.
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = mutex.withLock {
        transform(contenido.value).also { contenido.value = it }
    }
}

// La hora fija permite controlar la vigencia de la sesión sin usar la fecha real del equipo.
// Fija la hora de este escenario para repetir exactamente las mismas condiciones de vigencia y horarios.
fun sesionesEnMemoria() = SesionStore(PreferenciasEnMemoria(), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC))

// Prepara un administrador ficticio con el token elegido y vencimiento relativo al reloj fijo anterior.
fun sesionDePrueba(token: String = "jwt-de-prueba") = Sesion(token, "ana@belmontespa.cl", Rol.ADMINISTRADOR, expiraEn = 3_600_000)
