package cl.belmontespa.myapplication.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.view.components.etiqueta

// Datos de un botón inferior: ruta de destino, texto e icono.
data class ItemBarra(
    val ruta: String,
    @param:StringRes val etiqueta: Int,
    @param:DrawableRes val icono: Int,
)

// Define las secciones principales que verá cada rol en la barra inferior.
fun itemsBarra(rol: Rol): List<ItemBarra> = when (rol) {
    Rol.SOLICITANTE -> listOf(
        ItemBarra(PantallaDemo.MIS_SOLICITUDES.ruta, R.string.nav_mis_solicitudes, R.drawable.ic_lista),
        ItemBarra(PantallaDemo.PERFIL_SOLICITANTE.ruta, R.string.nav_perfil, R.drawable.ic_usuario),
    )
    Rol.ADMINISTRADOR -> listOf(
        ItemBarra(PantallaDemo.SOLICITUDES.ruta, R.string.nav_solicitudes, R.drawable.ic_lista),
        ItemBarra(PantallaDemo.CONDUCTORES.ruta, R.string.nav_conductores, R.drawable.ic_usuarios),
        ItemBarra(PantallaDemo.VEHICULOS.ruta, R.string.nav_vehiculos, R.drawable.ic_auto),
        ItemBarra(PantallaDemo.PERFIL_ADMIN.ruta, R.string.nav_perfil, R.drawable.ic_usuario),
    )
    Rol.CONDUCTOR -> listOf(
        ItemBarra(PantallaDemo.MIS_VIAJES.ruta, R.string.nav_mis_viajes, R.drawable.ic_calendario),
        ItemBarra(PantallaDemo.PERFIL_CONDUCTOR.ruta, R.string.nav_perfil, R.drawable.ic_usuario),
    )
}

// Comprueba también los grupos superiores de la ruta para marcar correctamente la sección activa.
fun NavDestination.esRuta(ruta: String): Boolean = hierarchy.any { it.route == ruta }

// Cada etiqueta es una sola palabra y la barra no se desplaza como las pantallas: con la letra al 200 %,
// «Conductores» no cabe en un cuarto de un teléfono de 360 dp y se parte a mitad de palabra. Más allá de
// esta escala el texto de la barra deja de crecer; el resto de la app sigue creciendo.
private const val ESCALA_MAXIMA_DE_LAS_ETIQUETAS = 1.05f

// Dibuja las secciones del rol y avisa al navegador cuando el usuario elige una.
@Composable
fun BarraInferiorRol(
    items: List<ItemBarra>,
    destinoActual: NavDestination?,
    onElegir: (ItemBarra) -> Unit,
) {
    val densidad = LocalDensity.current
    val escala = densidad.fontScale.coerceAtMost(ESCALA_MAXIMA_DE_LAS_ETIQUETAS)
    CompositionLocalProvider(LocalDensity provides Density(densidad.density, escala)) {
        NavigationBar(modifier = Modifier.heightIn(min = 80.dp * escala.coerceAtLeast(1f)), containerColor = MaterialTheme.colorScheme.surface) {
            items.forEach { item ->
                NavigationBarItem(
                    selected = destinoActual?.esRuta(item.ruta) == true,
                    onClick = { onElegir(item) },
                    icon = { Icon(painterResource(item.icono), contentDescription = null) },
                    label = { Text(stringResource(item.etiqueta)) },
                )
            }
        }
    }
}
