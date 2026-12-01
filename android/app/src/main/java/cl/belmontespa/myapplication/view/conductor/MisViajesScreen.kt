package cl.belmontespa.myapplication.view.conductor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.esDeRed
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.ui.theme.EstilosMono
import cl.belmontespa.myapplication.util.Formatos
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.BannerSinConexion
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
import cl.belmontespa.myapplication.viewmodel.conductor.MisViajesUiState
import cl.belmontespa.myapplication.viewmodel.conductor.MisViajesViewModel
import cl.belmontespa.myapplication.viewmodel.conductor.ViajeFila
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Conecta la agenda del conductor y elige el detalle según si ya abrió la ventana de inicio.
@Composable
fun MisViajesScreen(
    onNavegar: (PantallaDemo, String) -> Unit,
    viewModel: MisViajesViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Al volver a la app recalcula datos que dependen de la hora o que pudieron cambiar afuera.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.alVolverAPrimerPlano() }
    MisViajesContenido(
        estado = estado,
        onFecha = viewModel::elegirFecha,
        onActualizar = viewModel::actualizar,
        onVerDetalle = { fila ->
            val destino = if (fila.antesDeLaVentana) PantallaDemo.ANTES_VENTANA else PantallaDemo.DETALLE_VIAJE
            onNavegar(destino, fila.viaje.folio)
        },
    )
}

// Dibuja la agenda por fecha con errores, filas y avisos de cambios pendientes.
@Composable
fun MisViajesContenido(
    estado: MisViajesUiState,
    onFecha: (LocalDate) -> Unit,
    onActualizar: () -> Unit,
    onVerDetalle: (ViajeFila) -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        BarraSuperior(titulo = stringResource(R.string.t06_mis_viajes), subtitulo = estado.conductor)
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
                    item { SelectorDeFecha(fecha = estado.fecha, esHoy = estado.esHoy, onFecha = onFecha) }
                    if (error != null) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!(error.esDeRed && estado.bannerSinConexion)) {
                                    Aviso(error.texto(), TonoAviso.PELIGRO, Modifier.testTag("pantalla_error"))
                                }
                                BotonAncho(stringResource(R.string.accion_reintentar), onActualizar, tipo = TipoBoton.SECUNDARIO)
                            }
                        }
                    }
                    if (estado.bannerSinConexion) item { BannerSinConexion() }
                    if (estado.filas.isEmpty()) {
                        item { Text(stringResource(R.string.vacio_mis_viajes), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(estado.filas, key = { it.viaje.folio }) { fila ->
                        FilaViaje(fila, dia = estado.fecha, onVerDetalle = { onVerDetalle(fila) })
                    }
                    item { BotonAncho(stringResource(R.string.accion_actualizar), onActualizar, tipo = TipoBoton.SECUNDARIO) }
                }
            }
        }
    }
}

// Abre un calendario y convierte su fecha en UTC para mantener el día elegido sin desplazarlo por zona horaria.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorDeFecha(fecha: LocalDate, esHoy: Boolean, onFecha: (LocalDate) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val texto = Formatos.fecha(fecha).let { if (esHoy) stringResource(R.string.mis_viajes_hoy, it) else it }
    OutlinedButton(
        onClick = { abierto = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Column {
            Text(stringResource(R.string.campo_fecha), style = EstilosMono.etiqueta)
            Text(texto, style = EstilosMono.dato)
        }
    }
    if (abierto) {
        val selector = rememberDatePickerState(
            initialSelectedDateMillis = fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        selector.selectedDateMillis?.let {
                            onFecha(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        abierto = false
                    },
                ) { Text(stringResource(R.string.accion_aceptar)) }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text(stringResource(R.string.accion_cancelar)) } },
        ) { DatePicker(state = selector) }
    }
}

// Dibuja un viaje tocable con horario, pasajeros, ruta y etiquetas de estado o sincronización.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilaViaje(fila: ViajeFila, dia: LocalDate, onVerDetalle: () -> Unit) {
    val viaje = fila.viaje
    OutlinedCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.accion_ver_detalle), onClick = onVerDetalle)
                .heightIn(min = 48.dp)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val hora = if (viaje.fhAgenda.toLocalDate() == dia) Formatos.hora(viaje.fhAgenda) else Formatos.fechaHoraLista(viaje.fhAgenda)
            Text(hora, style = EstilosMono.dato)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EstadoChip(stringResource(viaje.estado.etiqueta), viaje.estado.estiloChip)
                    fila.retraso?.etiquetaCalculada?.let { EstadoChip(stringResource(it.etiqueta), it.estiloChip) }
                    viaje.cambioPendiente?.etiquetaCalculada?.let { EstadoChip(stringResource(it.etiqueta), it.estiloChip) }
                }
                Text(pasajeros(viaje), style = MaterialTheme.typography.titleMedium)
                Text("${viaje.origen.direccion} → ${viaje.destino.direccion}")
            }
        }
    }
}

// Resume los pasajeros con el primero y la cantidad restante o, si no hay nombres, solo la cantidad.
@Composable
private fun pasajeros(viaje: Viaje): String {
    val primero = viaje.pasajeros.firstOrNull()?.nombre
        ?: return pluralStringResource(R.plurals.solicitud_cantidad_pasajeros, viaje.cantidadPasajeros, viaje.cantidadPasajeros)
    val otros = viaje.cantidadPasajeros - 1
    return if (otros > 0) stringResource(R.string.mis_viajes_pasajero_y_otros, primero, otros) else primero
}
