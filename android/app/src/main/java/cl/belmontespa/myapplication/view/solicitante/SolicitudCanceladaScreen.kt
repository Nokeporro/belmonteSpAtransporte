package cl.belmontespa.myapplication.view.solicitante

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.view.components.Accion
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.ContenedorPantalla
import cl.belmontespa.myapplication.view.components.Dato
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.viewmodel.solicitante.SolicitudCanceladaViewModel

// Muestra la confirmación de cancelación y su efecto en el pago, con un acceso de vuelta a las solicitudes.
@Composable
fun SolicitudCanceladaScreen(
    folio: String,
    onNavegar: (PantallaDemo, String) -> Unit,
    onVolver: () -> Unit,
    viewModel: SolicitudCanceladaViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(folio) { viewModel.cargar(folio) }
    ContenedorPantalla(
        titulo = stringResource(PantallaDemo.SOLICITUD_CANCELADA.titulo),
        cargando = estado.cargando,
        modificado = false,
        onVolver = onVolver,
        error = estado.error,
        onReintentar = viewModel::reintentar,
    ) {
        val viaje = estado.viaje
        if (viaje?.estado == EstadoViaje.CANCELADO) {
            Aviso(stringResource(R.string.aviso_solicitud_cancelada), TonoAviso.INFORMACION)
            PagoDeCancelacion(viaje, estado.pago, confirmando = false)
        } else {
            Aviso(stringResource(R.string.error_no_encontrado), TonoAviso.AVISO)
        }
        Dato(R.string.campo_folio, viaje?.folio)
        Accion(R.string.accion_volver_solicitudes, { onNavegar(PantallaDemo.MIS_SOLICITUDES, "") }, TipoBoton.SECUNDARIO)
    }
}
