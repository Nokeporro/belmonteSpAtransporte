package cl.belmontespa.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.belmontespa.myapplication.navigation.BelmonteApp
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.SesionViewModel

// Punto de entrada de Android: prepara la sesión y monta las pantallas de Compose.
class MainActivity : ComponentActivity() {

    // La actividad conserva su ViewModel de sesión incluso si Android la recrea por un cambio de pantalla.
    private val sesionViewModel: SesionViewModel by viewModels()

    // Conecta el tema y la navegación con la sesión.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Aquí comienza la interfaz de Compose: el tema envuelve la app y la sesión decide qué pantallas abrir.
        setContent {
            BelmonteTheme {
                val estadoSesion by sesionViewModel.estado.collectAsStateWithLifecycle()
                BelmonteApp(estadoSesion = estadoSesion, onCerrarSesion = sesionViewModel::cerrarSesion)
            }
        }
    }
}
