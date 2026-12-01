/*
 * Comprueba cómo se explica un fallo de la base del teléfono, al guardar y al leer.
 * Se ejecuta en un teléfono o emulador: los errores los produce SQLite de verdad.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.repository

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.repository.api.ErrorMapper
import cl.belmontespa.myapplication.view.components.mensajeRes
import cl.belmontespa.myapplication.viewmodel.administrador.SolicitudesViewModel
import cl.belmontespa.myapplication.viewmodel.capturar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ErroresDeBaseLocalTest {

    @get:Rule
    val entorno = EntornoPruebas()

    private fun ejecutarSql(sql: String) = entorno.local.db.openHelper.writableDatabase.execSQL(sql)

    @Test
    fun unFalloDeSqliteDentroDeUnaOperacionSeExplicaComoDatosLocales(): Unit = runBlocking {
        val resultado = entorno.local.ejecutar {
            ejecutarSql("INSERT INTO tabla_inexistente VALUES (1)")
            Resultado.Exito(Unit)
        }

        assertEquals(R.string.error_datos_locales, (resultado as Resultado.Fallo).error.mensajeRes())
    }

    // Un registro repetido no es un daño de la base: se sigue explicando como conflicto.
    @Test
    fun unRegistroRepetidoSigueSiendoUnConflicto(): Unit = runBlocking {
        val resultado = entorno.local.ejecutar {
            ejecutarSql("INSERT INTO usuarios SELECT * FROM usuarios LIMIT 1")
            Resultado.Exito(Unit)
        }

        assertTrue((resultado as Resultado.Fallo).error is ErrorApp.Conflicto)
    }

    @Test
    fun unFalloDeSqliteFueraDeUnaTransaccionTambienSeExplica(): Unit = runBlocking {
        val fallo = SQLiteException("disk I/O error")

        assertEquals(R.string.error_datos_locales, ErrorMapper.aErrorApp(fallo).mensajeRes())
        assertEquals(R.string.error_datos_locales, capturar(ErrorApp.Inesperado) { throw fallo }?.mensajeRes())
    }

    @Test
    fun siNoSePuedeLeerLaListaGuardadaSeExplica(): Unit = runBlocking {
        val viajes = object : ViajeRepository(entorno.local) {
            override fun observarViajes(filtro: FiltroViajes): Flow<List<Viaje>> = flow { throw SQLiteException("disk I/O error") }
            override suspend fun refrescarViajes(filtro: FiltroViajes): Resultado<Unit> = Resultado.Exito(Unit)
        }
        val cuentas = object : CuentaRepository(entorno.local) {
            override suspend fun listarSolicitantesPendientes(): Resultado<List<Solicitante>> = Resultado.Exito(emptyList())
        }
        lateinit var viewModel: SolicitudesViewModel

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel = SolicitudesViewModel(
                ApplicationProvider.getApplicationContext<Application>(), SavedStateHandle(), viajes, cuentas,
            )
        }

        val error = withTimeout(5_000) { viewModel.estado.first { it.error != null }.error }
        assertEquals(R.string.error_datos_locales, error?.mensajeRes())
    }
}
