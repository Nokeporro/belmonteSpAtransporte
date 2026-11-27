package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.ui.theme.BelmonteTema

// Distingue información, advertencias y errores para aplicarles colores consistentes.
enum class TonoAviso {
    INFORMACION,
    AVISO,
    PELIGRO,
}

// Dibuja un aviso de ancho completo usando el texto y el tono recibidos.
@Composable
fun Aviso(
    texto: String,
    tono: TonoAviso,
    modifier: Modifier = Modifier,
) {
    val (color, fondo) = coloresTono(tono)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = fondo,
        contentColor = color,
        border = BorderStroke(1.dp, color),
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

// Explica visualmente que el conductor está trabajando con cambios pendientes de conexión.
@Composable
fun BannerSinConexion(modifier: Modifier = Modifier) {
    val (color, fondo) = coloresTono(TonoAviso.AVISO)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = fondo,
        contentColor = color,
        border = BorderStroke(1.dp, color),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sin_red),
                contentDescription = null,
            )

            Text(
                text = stringResource(R.string.banner_sin_conexion_conductor),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

// Selecciona texto y fondo del aviso a partir del tema claro u oscuro actual.
@Composable
private fun coloresTono(tono: TonoAviso): Pair<Color, Color> {
    val esquema = MaterialTheme.colorScheme
    val extendidos = BelmonteTema.extendidos

    return when (tono) {
        TonoAviso.INFORMACION ->
            esquema.tertiary to esquema.tertiaryContainer

        TonoAviso.AVISO ->
            extendidos.aviso to extendidos.contenedorAviso

        TonoAviso.PELIGRO ->
            esquema.error to esquema.errorContainer
    }
}
