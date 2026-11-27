// Encarga a Android el envío futuro de los cambios guardados sin conexión.
package cl.belmontespa.myapplication.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

interface ProgramadorSincronizacion {
    // La implementación de Android espera conexión y aumenta la espera entre reintentos; Ninguno no programa trabajo.
    fun programar()

    // Se usa en demo y en pruebas que no necesitan un trabajo real en segundo plano.
    object Ninguno : ProgramadorSincronizacion {
        // La implementación de Android espera conexión y aumenta la espera entre reintentos; Ninguno no programa trabajo.
        override fun programar() = Unit
    }
}

class ProgramadorWorkManager(private val contexto: Context) : ProgramadorSincronizacion {
    // La implementación de Android espera conexión y aumenta la espera entre reintentos; Ninguno no programa trabajo.
    override fun programar() {
        val pedido = OneTimeWorkRequestBuilder<SincronizacionWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // Agrupa los pedidos bajo un nombre para que los envíos se ejecuten en una cadena ordenada.
        WorkManager.getInstance(contexto).enqueueUniqueWork(TRABAJO_UNICO, ExistingWorkPolicy.APPEND_OR_REPLACE, pedido)
    }

    companion object {
        const val TRABAJO_UNICO = "sincronizacion"
    }
}
