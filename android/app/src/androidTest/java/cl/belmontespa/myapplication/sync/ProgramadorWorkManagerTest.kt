/*
 * Comprueba la programación de un envío cuando el teléfono recupera conexión.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgramadorWorkManagerTest {

    private val contexto: Context = ApplicationProvider.getApplicationContext()

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before
    fun iniciar() = WorkManagerTestInitHelper.initializeTestWorkManager(contexto)

    private fun trabajos() = WorkManager.getInstance(contexto).getWorkInfosForUniqueWork(ProgramadorWorkManager.TRABAJO_UNICO).get()

    @Test
    fun programarDejaUnTrabajoUnicoQueExigeRed() {
        ProgramadorWorkManager(contexto).programar()

        val trabajo = trabajos().single()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(WorkInfo.State.ENQUEUED, trabajo.state)
        assertEquals(NetworkType.CONNECTED, trabajo.constraints.requiredNetworkType)
    }

    @Test
    fun unSegundoPedidoSeEncadenaSinPerderElPrimero() {
        val programador = ProgramadorWorkManager(contexto)

        programador.programar()
        programador.programar()

        assertEquals(setOf(WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED), trabajos().map { it.state }.toSet())
    }
}
