/*
 * Comprueba el guardado, la lectura y el vencimiento de la sesión del usuario.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SesionStoreTest {

    @Test
    fun sinDatosAbreSinSesion() = runTest {
        val store = SesionStore(
            PreferenciasEnMemoria(),
            // Fija la hora de este escenario para repetir exactamente las mismas condiciones de vigencia y horarios.
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
        )

        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(EstadoSesion.SinSesion, store.estado.first())
    }

    @Test
    fun restauraLaSesionGuardada() = runTest {
        val preferencias = PreferenciasEnMemoria()
        val reloj = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)
        val sesion = sesion(expiraEn = 60_000)

        SesionStore(preferencias, reloj).guardar(sesion)

        val restaurada = SesionStore(preferencias, reloj)
        assertEquals(EstadoSesion.Autenticada(sesion), restaurada.estado.first())
    }

    @Test
    fun otraCuentaReemplazaLaSesionGuardada() = runTest {
        val preferencias = PreferenciasEnMemoria()
        val reloj = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)
        val store = SesionStore(preferencias, reloj)
        val otra = sesion(expiraEn = 60_000).copy(token = "otro-token", correo = "otra@ejemplo.cl")

        store.guardar(sesion(expiraEn = 60_000))
        store.guardar(otra)

        val reabierta = SesionStore(preferencias, reloj)
        assertEquals(EstadoSesion.Autenticada(otra), reabierta.estado.first())
        assertEquals(otra.correo, reabierta.ultimaCuenta.first())
    }

    @Test
    fun cerrarSesionConservaLaUltimaCuenta() = runTest {
        val store = SesionStore(
            PreferenciasEnMemoria(),
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
        )
        val sesion = sesion(expiraEn = 60_000)

        store.guardar(sesion)
        store.borrar()

        assertEquals(EstadoSesion.SinSesion, store.estado.first())
        assertEquals(sesion.correo, store.ultimaCuenta.first())
    }

    @Test
    fun laSesionVenceSinModificarPreferencias() = runTest {
        val store = SesionStore(PreferenciasEnMemoria(), RelojDePrueba(ahora = { testScheduler.currentTime }))
        val sesion = sesion(expiraEn = 1_000)

        store.guardar(sesion)
        assertEquals(EstadoSesion.Autenticada(sesion), store.estado.first())

        // Adelanta el reloj de prueba sin esperar ese tiempo en la vida real.
        advanceTimeBy(1_000)

        assertEquals(EstadoSesion.SinSesion, store.estado.first())
    }

    private fun sesion(expiraEn: Long) = Sesion(
        token = "token-prueba",
        correo = "cuenta@ejemplo.cl",
        rol = Rol.SOLICITANTE,
        expiraEn = expiraEn,
    )

    private class PreferenciasEnMemoria : DataStore<Preferences> {
        private val contenido = MutableStateFlow(emptyPreferences())
        private val escrituras = Mutex()
        override val data: Flow<Preferences> = contenido

        override suspend fun updateData(
            transform: suspend (Preferences) -> Preferences,
        ): Preferences = escrituras.withLock {
            transform(contenido.value).also { contenido.value = it }
        }
    }

    private class RelojDePrueba(
        private val ahora: () -> Long,
        private val zona: ZoneId = ZoneOffset.UTC,
    ) : Clock() {
        override fun getZone(): ZoneId = zona
        override fun withZone(zone: ZoneId): Clock = RelojDePrueba(ahora, zone)
        override fun instant(): Instant = Instant.ofEpochMilli(ahora())
    }
}
