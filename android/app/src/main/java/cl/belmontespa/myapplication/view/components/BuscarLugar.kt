// «Buscar lugar»: busca una dirección en OpenStreetMap y devuelve la que se elija.
package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.ui.theme.EstilosMono
import cl.belmontespa.myapplication.viewmodel.solicitante.BusquedaDeLugar

// Se abre a pantalla completa sobre «Nueva solicitud», que conserva lo escrito mientras tanto.
@Composable
fun BuscarLugar(
    busqueda: BusquedaDeLugar,
    onTexto: (String) -> Unit,
    onBuscar: () -> Unit,
    onElegir: (Ubicacion) -> Unit,
    onCerrar: () -> Unit,
) {
    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        IconosDeBarrasSegunElTema()
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).testTag("buscar_lugar")) {
                BarraSuperior(titulo = stringResource(R.string.buscar_lugar_titulo), onVolver = onCerrar)
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CampoTexto(
                        valor = busqueda.texto,
                        onCambio = onTexto,
                        etiqueta = stringResource(R.string.buscar_lugar_campo),
                        onBuscarTeclado = onBuscar,
                    )
                    BotonAncho(stringResource(R.string.accion_buscar), onBuscar, habilitado = busqueda.puedeBuscar)
                    if (busqueda.buscando) {
                        val buscando = stringResource(R.string.buscar_lugar_buscando)
                        CircularProgressIndicator(
                            Modifier.align(Alignment.CenterHorizontally).semantics { contentDescription = buscando },
                        )
                    }
                    if (busqueda.fallo) Aviso(stringResource(R.string.error_busqueda_lugares), TonoAviso.PELIGRO)
                    if (busqueda.sinResultados) {
                        Aviso(stringResource(R.string.buscar_lugar_sin_resultados), TonoAviso.INFORMACION)
                    }
                    busqueda.resultados.forEach { lugar -> OpcionDeLugar(lugar) { onElegir(lugar) } }
                    // La licencia de los datos de OpenStreetMap exige indicar su origen.
                    Text(stringResource(R.string.buscar_lugar_atribucion), style = EstilosMono.etiqueta)
                }
            }
        }
    }
}

// Una alternativa: la dirección y, debajo, la comuna y la región si el buscador las informa.
@Composable
private fun OpcionDeLugar(lugar: Ubicacion, onElegir: () -> Unit) {
    OutlinedButton(onClick = onElegir, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Text(lugar.direccion)
            val zona = listOf(lugar.comuna, lugar.region).filter { it.isNotBlank() }.joinToString(", ")
            if (zona.isNotEmpty()) Text(zona, style = MaterialTheme.typography.bodySmall)
        }
    }
}
