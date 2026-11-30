package cl.belmontespa.myapplication.view.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.util.Formatos
import cl.belmontespa.myapplication.view.components.Accion
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.Bloque
import cl.belmontespa.myapplication.view.components.ContenedorPantalla
import cl.belmontespa.myapplication.view.components.Dato
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.viewmodel.auth.NotificacionViewModel

// Muestra avisos y enlaces al detalle apropiado para el rol; en demo ofrece escenarios del conductor.
@Composable
fun NotificacionScreen(
    onNavegar: (PantallaDemo, String) -> Unit,
    onVolver: () -> Unit,
    viewModel: NotificacionViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(Unit) { viewModel.cargar() }
    val detalle = when (estado.cuenta?.rol) {
        Rol.ADMINISTRADOR -> PantallaDemo.DETALLE_ADMIN
        Rol.CONDUCTOR -> PantallaDemo.DETALLE_VIAJE
        else -> PantallaDemo.DETALLE_SOLICITUD
    }
    ContenedorPantalla(
        titulo = stringResource(PantallaDemo.NOTIFICACION.titulo),
        cargando = estado.cargando,
        modificado = false,
        onVolver = onVolver,
        error = estado.error,
        onReintentar = viewModel::reintentar,
    ) {
        Aviso(stringResource(R.string.aviso_notificacion), TonoAviso.INFORMACION)
        estado.viajes.forEach { viaje ->
            Bloque(stringResource(R.string.notificacion_nuevo_viaje)) {
                Dato(R.string.campo_folio, viaje.folio)
                Dato(R.string.campo_fecha_agenda, Formatos.fechaHoraDetalle(viaje.fhAgenda))
                Accion(R.string.accion_ver_viaje, { onNavegar(detalle, viaje.folio) }, TipoBoton.SECUNDARIO)
            }
        }
        val primero = estado.viajes.firstOrNull()
        if (BuildConfig.MODO_LOCAL && estado.cuenta?.rol == Rol.CONDUCTOR && primero != null) {
            Accion(R.string.t06_sin_conexion, { onNavegar(PantallaDemo.SIN_CONEXION, primero.folio) }, TipoBoton.SECUNDARIO)
            Accion(R.string.t06_conflicto, { onNavegar(PantallaDemo.CONFLICTO, primero.folio) }, TipoBoton.SECUNDARIO)
        }
    }
}
