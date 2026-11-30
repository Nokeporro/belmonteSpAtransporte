package cl.belmontespa.myapplication.view.solicitante

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.cancelablePorSolicitante
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.util.Formatos
import cl.belmontespa.myapplication.view.components.Accion
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.ContenedorPantalla
import cl.belmontespa.myapplication.view.components.Dato
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.view.components.rememberAhora
import cl.belmontespa.myapplication.viewmodel.solicitante.ConfirmarCancelacionViewModel

// Presenta el efecto de cancelar sobre el pago y habilita la confirmación mientras el viaje siga siendo cancelable.
@Composable
fun ConfirmarCancelacionScreen(
    folio: String,
    onNavegar: (PantallaDemo, String) -> Unit,
    onVolver: () -> Unit,
    viewModel: ConfirmarCancelacionViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(folio) { viewModel.cargar(folio) }
    // Atiende el resultado como una acción de navegación, fuera del dibujo de los componentes.
    LaunchedEffect(estado.cancelada) { if (estado.cancelada) onNavegar(PantallaDemo.SOLICITUD_CANCELADA, folio) }
    // El reloj se actualiza mientras se ve la pantalla para no dejar habilitada una acción vencida.
    val ahora = rememberAhora(viewModel::ahora)
    ContenedorPantalla(
        titulo = stringResource(PantallaDemo.CONFIRMAR_CANCELACION.titulo),
        cargando = estado.cargando,
        modificado = false,
        onVolver = onVolver,
        error = estado.error,
        onReintentar = viewModel::reintentar,
    ) {
        val viaje = estado.viaje
        viaje?.let {
            Dato(R.string.campo_folio, it.folio)
            Dato(R.string.campo_fecha_agenda, Formatos.fechaHoraDetalle(it.fhAgenda))
        }
        val cancelable = viaje?.cancelablePorSolicitante(ahora) == true
        if (viaje != null && !cancelable) Aviso(stringResource(R.string.cancelacion_no_disponible), TonoAviso.AVISO)
        else Aviso(stringResource(R.string.aviso_cancelar_solicitud), TonoAviso.AVISO)
        // Muestra el efecto previsto en el pago antes de que el usuario confirme la cancelación.
        if (viaje != null) PagoDeCancelacion(viaje, estado.pago, confirmando = true)
        Accion(
            R.string.accion_confirmar, viewModel::confirmar, TipoBoton.PELIGRO,
            habilitada = cancelable && estado.error == null && (viaje?.hashPago == null || estado.pago != null),
            enviando = estado.enviando,
        )
        Accion(R.string.accion_cancelar, onVolver, TipoBoton.SECUNDARIO)
    }
}
