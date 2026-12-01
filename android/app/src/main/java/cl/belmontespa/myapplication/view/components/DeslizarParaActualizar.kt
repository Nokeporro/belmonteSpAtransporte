// Gesto «deslizar para actualizar» que comparten las listas y los detalles de viajes.
package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

// Tiempo mínimo que el indicador permanece visible después del gesto.
private const val MINIMO_VISIBLE_MILIS = 400L

/** Envuelve un contenido desplazable y llama a onActualizar al arrastrarlo hacia abajo desde arriba.
 * El indicador sigue visible mientras actualizando sea verdadero.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeslizarParaActualizar(
    actualizando: Boolean,
    onActualizar: () -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable BoxScope.() -> Unit,
) {
    // Material retira el indicador cuando lo ve pasar de activo a inactivo. Si la consulta termina al instante
    // (build demo), la pantalla no alcanza a verla activa y el indicador quedaría fijo.
    var gestoReciente by remember { mutableStateOf(false) }
    LaunchedEffect(gestoReciente) {
        if (gestoReciente) {
            delay(MINIMO_VISIBLE_MILIS)
            gestoReciente = false
        }
    }
    PullToRefreshBox(
        isRefreshing = actualizando || gestoReciente,
        onRefresh = {
            gestoReciente = true
            onActualizar()
        },
        modifier = modifier,
        content = contenido,
    )
}
