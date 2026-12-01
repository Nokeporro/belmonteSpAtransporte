// Ayuda a que los iconos de las barras del sistema se distingan dentro de un diálogo de pantalla completa.
package cl.belmontespa.myapplication.view.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

// Un diálogo de pantalla completa es otra ventana: no hereda el color de los iconos de la barra de estado
// y de la de navegación que fija la actividad, y con el tema claro salen blancos sobre fondo blanco.
// Debe llamarse dentro del contenido del diálogo; el color sigue al de la superficie del tema.
@Composable
internal fun IconosDeBarrasSegunElTema() {
    val vista = LocalView.current
    val superficieClara = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    SideEffect {
        val ventana = (vista.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(ventana, vista).apply {
            isAppearanceLightStatusBars = superficieClara
            isAppearanceLightNavigationBars = superficieClara
        }
    }
}
