// Inicializa Firebase y recupera el token necesario para que el servidor envíe avisos a este teléfono.
package cl.belmontespa.myapplication.notificaciones

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging

object NotificacionesFirebase {
    const val CANAL_AVISOS = "avisos"

    @Suppress("DEPRECATION") // Mantiene el contrato tokenFcm del backend y de onNewToken.
    // Solo actúa con Firebase configurado y fuera de la demo; al obtener token lo guarda y programa su envío.
    fun preparar(contexto: Context) {
        if (!notificacionesRemotasHabilitadas()) return
        val aplicacion = contexto.applicationContext
        if (FirebaseApp.getApps(aplicacion).isEmpty() && FirebaseApp.initializeApp(aplicacion) == null) return
        crearCanal(aplicacion)
        FirebaseMessaging.getInstance().apply {
            isAutoInitEnabled = true
            // La obtención del token es asíncrona: el bloque se ejecuta cuando Firebase lo entrega.
            token.addOnSuccessListener { actual ->
                PreferenciasNotificaciones(aplicacion).guardarToken(actual)
                TokenFcmWorker.programar(aplicacion)
            }
        }
    }

    // Reutiliza la creación del canal de Android desde un único lugar.
    fun crearCanal(contexto: Context) = AvisosAndroid.crearCanal(contexto)
}
