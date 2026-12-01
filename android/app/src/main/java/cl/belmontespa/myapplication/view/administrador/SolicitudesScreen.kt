package cl.belmontespa.myapplication.view.administrador

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.ui.theme.EstilosMono
import cl.belmontespa.myapplication.util.Formatos
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.BarraSuperior
import cl.belmontespa.myapplication.view.components.BotonAncho
import cl.belmontespa.myapplication.view.components.DeslizarParaActualizar
import cl.belmontespa.myapplication.view.components.EstadoChip
import cl.belmontespa.myapplication.view.components.PantallaCargando
import cl.belmontespa.myapplication.view.components.PantallaError
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.view.components.estiloChip
import cl.belmontespa.myapplication.view.components.etiqueta
import cl.belmontespa.myapplication.view.components.etiquetaCalculada
import cl.belmontespa.myapplication.view.components.sinNadaGuardado
import cl.belmontespa.myapplication.view.components.texto
import cl.belmontespa.myapplication.viewmodel.administrador.FiltroSolicitudes
import cl.belmontespa.myapplication.viewmodel.administrador.SolicitudFila
import cl.belmontespa.myapplication.viewmodel.administrador.SolicitudesUiState
import cl.belmontespa.myapplication.viewmodel.administrador.SolicitudesViewModel

// Conecta filtros y acciones de las solicitudes administrativas con sus destinos de navegación.
@Composable
fun SolicitudesScreen(
    onNavegar: (PantallaDemo, String) -> Unit,
    viewModel: SolicitudesViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Al volver a la app recalcula datos que dependen de la hora o que pudieron cambiar afuera.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.alVolverAPrimerPlano() }
    SolicitudesContenido(
        estado = estado,
        onFiltro = viewModel::elegirFiltro,
        onActualizar = viewModel::actualizar,
        onCuentasPorAprobar = { onNavegar(PantallaDemo.CUENTAS_PENDIENTES, "") },
        onVerDetalle = { viaje ->
            val destino = if (viaje.cantidadPasajeros == 0) PantallaDemo.SIN_PASAJEROS_ADMIN else PantallaDemo.DETALLE_ADMIN
            onNavegar(destino, viaje.folio)
        },
        onAsignar = { viaje -> onNavegar(PantallaDemo.ASIGNAR, viaje.folio) },
    )
}

// Dibuja contador de cuentas, filtros y lista; permite seguir viendo las filas si solo falló la actualización.
@Composable
fun SolicitudesContenido(
    estado: SolicitudesUiState,
    onFiltro: (FiltroSolicitudes) -> Unit,
    onActualizar: () -> Unit,
    onCuentasPorAprobar: () -> Unit,
    onVerDetalle: (Viaje) -> Unit,
    onAsignar: (Viaje) -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        BarraSuperior(titulo = stringResource(R.string.t06_solicitudes))
        val error = estado.error
        when {
            estado.cargando -> PantallaCargando()
            error != null && estado.filas.isEmpty() -> Box(Modifier.testTag("pantalla_error")) {
                PantallaError(texto = error.sinNadaGuardado().texto(), onReintentar = onActualizar)
            }
            else -> DeslizarParaActualizar(estado.actualizando, onActualizar, Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.testTag("pantalla_contenido").fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        BotonAncho(
                            texto = stringResource(R.string.cuentas_pendientes_cantidad, estado.cuentasPorAprobar),
                            onClick = onCuentasPorAprobar,
                            tipo = TipoBoton.SECUNDARIO,
                        )
                    }
                    item { Filtros(seleccionado = estado.filtro, onFiltro = onFiltro) }
                    if (error != null) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Aviso(error.texto(), TonoAviso.PELIGRO, Modifier.testTag("pantalla_error"))
                                BotonAncho(stringResource(R.string.accion_reintentar), onActualizar, tipo = TipoBoton.SECUNDARIO)
                            }
                        }
                    }
                    if (estado.filas.isEmpty()) {
                        item { Text(stringResource(textoVacio(estado.filtro)), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(estado.filas, key = { it.viaje.folio }) { fila ->
                        FilaSolicitud(fila, onVerDetalle = { onVerDetalle(fila.viaje) }, onAsignar = { onAsignar(fila.viaje) })
                    }
                    item { BotonAncho(stringResource(R.string.accion_actualizar), onActualizar, tipo = TipoBoton.SECUNDARIO) }
                }
            }
        }
    }
}

// Ofrece los estados del viaje como botones de filtro y avisa al ViewModel al elegir otro.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filtros(seleccionado: FiltroSolicitudes, onFiltro: (FiltroSolicitudes) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FiltroSolicitudes.entries.forEach { filtro ->
            FilterChip(
                selected = filtro == seleccionado,
                onClick = { onFiltro(filtro) },
                label = { Text(stringResource(filtro.etiqueta)) },
            )
        }
    }
}

// Dibuja la solicitud y añade el acceso directo a Asignar únicamente cuando la fila lo permite.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilaSolicitud(fila: SolicitudFila, onVerDetalle: () -> Unit, onAsignar: () -> Unit) {
    val viaje = fila.viaje
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.accion_ver_detalle), onClick = onVerDetalle)
                .heightIn(min = 48.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(viaje.folio, style = EstilosMono.dato)
            Text(Formatos.fechaHoraLista(viaje.fhAgenda), style = EstilosMono.dato)
            Text(viaje.nombreSolicitante, style = MaterialTheme.typography.titleMedium)
            Text("${viaje.origen.direccion} → ${viaje.destino.direccion}")
            Text(
                pluralStringResource(R.plurals.solicitud_cantidad_pasajeros, viaje.cantidadPasajeros, viaje.cantidadPasajeros),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EstadoChip(stringResource(viaje.estado.etiqueta), viaje.estado.estiloChip)
                fila.retraso?.etiquetaCalculada?.let { EstadoChip(stringResource(it.etiqueta), it.estiloChip) }
            }
        }
        if (fila.puedeAsignar) {
            BotonAncho(
                texto = stringResource(R.string.accion_asignar),
                onClick = onAsignar,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                tipo = TipoBoton.SECUNDARIO,
            )
        }
    }
}

@get:StringRes
private val FiltroSolicitudes.etiqueta: Int
    get() = when (this) {
        FiltroSolicitudes.PENDIENTES -> R.string.filtro_pendientes
        FiltroSolicitudes.ASIGNADO -> EstadoViaje.ASIGNADO.etiqueta
        FiltroSolicitudes.EN_CURSO -> EstadoViaje.EN_CURSO.etiqueta
        FiltroSolicitudes.FINALIZADO -> EstadoViaje.FINALIZADO.etiqueta
        FiltroSolicitudes.CANCELADO -> EstadoViaje.CANCELADO.etiqueta
        FiltroSolicitudes.TODAS -> R.string.filtro_todas
    }

// Elige un texto específico para Pendientes y uno general para los demás filtros vacíos.
@StringRes
private fun textoVacio(filtro: FiltroSolicitudes): Int =
    if (filtro == FiltroSolicitudes.PENDIENTES) R.string.vacio_solicitudes_pendientes else R.string.aviso_sin_resultados
