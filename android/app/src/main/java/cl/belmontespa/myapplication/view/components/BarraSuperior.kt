package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.ui.theme.EstilosMono
import cl.belmontespa.myapplication.ui.theme.conMono

// Dibuja título, subtítulo y acciones; el botón Atrás aparece solo si se recibió una acción para volver.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    // La parte del título que es un folio y va en IBM Plex Mono.
    datoEnTitulo: String? = null,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier) {
        TopAppBar(
            expandedHeight = 64.dp * LocalDensity.current.fontScale.coerceAtLeast(1f),
            title = {
                Column {
                    Text(titulo.conMono(datoEnTitulo), modifier = Modifier.semantics { heading() })
                    if (subtitulo != null) {
                        Text(
                            subtitulo,
                            style = EstilosMono.subtitulo,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            navigationIcon = {
                if (onVolver != null) {
                    IconButton(
                        onClick = onVolver,
                        modifier = Modifier.sizeIn(
                            minWidth = 48.dp,
                            minHeight = 48.dp,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_atras),
                            contentDescription = stringResource(R.string.accion_volver),
                        )
                    }
                }
            },
            actions = acciones,
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
