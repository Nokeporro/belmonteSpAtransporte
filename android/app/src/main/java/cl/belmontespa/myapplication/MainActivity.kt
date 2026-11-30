package cl.belmontespa.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.belmontespa.myapplication.navigation.BelmonteApp
import cl.belmontespa.myapplication.notificaciones.AvisoPush
import cl.belmontespa.myapplication.notificaciones.AvisosAndroid
import cl.belmontespa.myapplication.notificaciones.AvisosEntrantes
import cl.belmontespa.myapplication.notificaciones.PermisoNotificaciones
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.SesionViewModel

// Punto de entrada de Android: prepara la sesión, recibe avisos y monta las pantallas de Compose.
class MainActivity : ComponentActivity() {

    // La actividad conserva su ViewModel de sesión incluso si Android la recrea por un cambio de pantalla.
    private val sesionViewModel: SesionViewModel by viewModels()
    // Guarda en memoria el aviso que la navegación todavía debe atender.
    private var avisoPendiente by mutableStateOf<AvisoPush?>(null)

    // Recupera un aviso pendiente al recrear la actividad y conecta el tema y la navegación con la sesión.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Si Android recreó la actividad, recupera el aviso guardado; en la primera apertura lo lee del Intent.
        avisoPendiente = if (savedInstanceState != null) AvisoPush.deDatos(mapOf(
            "tipo" to savedInstanceState.getString("aviso_tipo").orEmpty(),
            "folio" to savedInstanceState.getString("aviso_folio").orEmpty(),
        )) else AvisosAndroid.leer(intent)
        limpiarAvisoDelIntent()
        enableEdgeToEdge()
        // Aquí comienza la interfaz de Compose: el tema envuelve la app y la sesión decide qué pantallas abrir.
        setContent {
            BelmonteTheme {
                val estadoSesion by sesionViewModel.estado.collectAsStateWithLifecycle()
                // El permiso de avisos se gestiona conociendo la sesión que acaba de recuperarse.
                PermisoNotificaciones(estadoSesion)
                BelmonteApp(estadoSesion = estadoSesion, onCerrarSesion = sesionViewModel::cerrarSesion,
                    aviso = avisoPendiente, onAvisoAtendido = { avisoPendiente = null })
            }
        }
    }

    // Recibe un aviso cuando la actividad ya está abierta y lo publica para actualizar las pantallas interesadas.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        AvisosAndroid.leer(intent)?.let {
            avisoPendiente = it
            AvisosEntrantes.publicar(it)
        }
    }

    // Guarda solo tipo y folio del aviso pendiente para recuperarlo si Android recrea la actividad.
    override fun onSaveInstanceState(outState: Bundle) {
        avisoPendiente?.let {
            outState.putString("aviso_tipo", it.tipo?.name)
            outState.putString("aviso_folio", it.folio)
        }
        super.onSaveInstanceState(outState)
    }

    // Retira el aviso del mensaje de apertura para evitar procesarlo de nuevo por accidente.
    private fun limpiarAvisoDelIntent() {
        intent.removeExtra("tipo")
        intent.removeExtra("folio")
    }
}
