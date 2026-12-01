package cl.belmontespa.myapplication.view.administrador

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.ui.theme.EstilosMono
import cl.belmontespa.myapplication.ui.theme.conMono
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.AvisoFormularioReiniciado
import cl.belmontespa.myapplication.view.components.BarraSuperior
import cl.belmontespa.myapplication.view.components.BotonAncho
import cl.belmontespa.myapplication.view.components.EstadoChip
import cl.belmontespa.myapplication.view.components.PantallaCargando
import cl.belmontespa.myapplication.view.components.PantallaError
import cl.belmontespa.myapplication.view.components.SubirAlAvisar
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.view.components.estiloChip
import cl.belmontespa.myapplication.view.components.etiqueta
import cl.belmontespa.myapplication.view.components.formularioReiniciado
import cl.belmontespa.myapplication.view.components.texto
import cl.belmontespa.myapplication.viewmodel.administrador.AsignarUiState
import cl.belmontespa.myapplication.viewmodel.administrador.AsignarViewModel
import cl.belmontespa.myapplication.viewmodel.administrador.ConductorOpcion
import cl.belmontespa.myapplication.viewmodel.administrador.NoAsignable
import cl.belmontespa.myapplication.viewmodel.administrador.VehiculoOpcion

// Conecta la asignación y confirma antes de salir si ya se eligió un conductor.
@Composable
fun AsignarScreen(
    folio: String,
    onNavegar: (PantallaDemo, String) -> Unit,
    onVolver: () -> Unit,
    onSinAcceso: (ErrorApp) -> Unit,
    viewModel: AsignarViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var confirmarSalida by remember { mutableStateOf(false) }
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(folio) { viewModel.cargar(folio) }
    // Si el viaje ya no es de esta cuenta o ya no existe, no hay nada que mostrar: se vuelve a la lista.
    LaunchedEffect(estado.sinAcceso) { estado.sinAcceso?.let(onSinAcceso) }
    // Atiende el resultado como una acción de navegación, fuera del dibujo de los componentes.
    LaunchedEffect(estado.asignado) { if (estado.asignado) onNavegar(PantallaDemo.DETALLE_ADMIN, folio) }
    // El botón Atrás también respeta la confirmación de cambios sin guardar.
    BackHandler(enabled = estado.modificado) { confirmarSalida = true }
    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            text = { Text(stringResource(R.string.aviso_descartar)) },
            confirmButton = {
                TextButton(onClick = { confirmarSalida = false; onVolver() }) { Text(stringResource(R.string.accion_descartar)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) { Text(stringResource(R.string.accion_seguir_editando)) }
            },
        )
    }
    AsignarContenido(
        estado = estado,
        onConductor = viewModel::elegirConductor,
        onVehiculo = viewModel::elegirVehiculo,
        onConfirmar = viewModel::confirmar,
        onReintentar = viewModel::reintentar,
        onVolver = { if (estado.modificado) confirmarSalida = true else onVolver() },
    )
}

// Distingue carga, error y viaje no asignable antes de mostrar las opciones disponibles.
@Composable
fun AsignarContenido(
    estado: AsignarUiState,
    onConductor: (String) -> Unit,
    onVehiculo: (String) -> Unit,
    onConfirmar: () -> Unit,
    onReintentar: () -> Unit,
    onVolver: () -> Unit,
) {
    val viaje = estado.viaje
    val error = estado.error
    val reiniciado = formularioReiniciado(estado.modificado)
    val desplazamiento = rememberScrollState()
    SubirAlAvisar(desplazamiento, error, reiniciado.takeIf { it })
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        BarraSuperior(
            titulo = stringResource(R.string.t06_asignar),
            subtitulo = viaje?.let {
                "${it.folio} · " + pluralStringResource(R.plurals.solicitud_cantidad_pasajeros, it.cantidadPasajeros, it.cantidadPasajeros)
            },
            onVolver = onVolver,
        )
        when {
            estado.cargando -> PantallaCargando()
            viaje == null -> Box(Modifier.testTag("pantalla_error")) {
                PantallaError(texto = (error ?: ErrorApp.NoEncontrado).texto(), onReintentar = onReintentar)
            }
            else -> Column(
                modifier = Modifier
                    .testTag("pantalla_contenido")
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(desplazamiento)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (reiniciado) AvisoFormularioReiniciado()
                if (error != null) {
                    Aviso(error.texto(), TonoAviso.PELIGRO, Modifier.testTag("pantalla_error"))
                    if (error !is ErrorApp.Conflicto) {
                        BotonAncho(stringResource(R.string.accion_reintentar), onReintentar, tipo = TipoBoton.SECUNDARIO)
                    }
                }
                if (estado.noAsignable != null) {
                    val texto = if (estado.noAsignable == NoAsignable.SIN_PASAJEROS) R.string.aviso_sin_pasajeros_asignar else R.string.aviso_viaje_no_asignable
                    Aviso(stringResource(texto), TonoAviso.AVISO)
                } else {
                    Formulario(estado, onConductor, onVehiculo, onConfirmar)
                }
            }
        }
    }
}

// Muestra conductores y luego sus vehículos, y arma un resumen de la elección antes de confirmar.
@Composable
private fun Formulario(
    estado: AsignarUiState,
    onConductor: (String) -> Unit,
    onVehiculo: (String) -> Unit,
    onConfirmar: () -> Unit,
) {
    Seccion(stringResource(R.string.campo_conductor)) {
        if (estado.conductores.none { it.habilitado }) {
            Text(stringResource(R.string.vacio_conductores_disponibles), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        estado.conductores.forEach { conductor ->
            FilaConductor(conductor, seleccionado = conductor.correo == estado.conductorElegido, onElegir = { onConductor(conductor.correo) })
        }
    }
    val conductor = estado.conductor
    if (conductor != null) {
        Seccion(stringResource(R.string.asignar_vehiculo_habilitado_para, conductor.nombre)) {
            when {
                estado.cargandoVehiculos -> CircularProgressIndicator(Modifier.padding(8.dp))
                estado.vehiculos.isEmpty() -> Text(stringResource(R.string.asignar_sin_vehiculos), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> estado.vehiculos.forEach { vehiculo ->
                    FilaVehiculo(vehiculo, seleccionado = vehiculo.patente == estado.vehiculoElegido, onElegir = { onVehiculo(vehiculo.patente) })
                }
            }
        }
    }
    val vehiculo = estado.vehiculo
    if (conductor != null && vehiculo != null) {
        Seccion(stringResource(R.string.asignar_resumen)) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Dato(stringResource(R.string.campo_conductor), conductor.nombre)
                    Dato(stringResource(R.string.campo_vehiculo), vehiculo.patente, mono = true)
                }
            }
        }
    }
    BotonAncho(
        texto = stringResource(R.string.accion_confirmar_asignacion),
        onClick = onConfirmar,
        habilitado = estado.puedeConfirmar,
    )
    Text(stringResource(R.string.asignar_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// Agrupa una parte de la selección bajo un título reconocido por los lectores de pantalla.
@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        contenido()
    }
}

// Dibuja un dato del resumen con una etiqueta y un valor.
@Composable
private fun Dato(etiqueta: String, valor: String, mono: Boolean = false) {
    Column {
        Text(etiqueta, style = EstilosMono.etiqueta)
        Text(valor, style = if (mono) EstilosMono.dato else MaterialTheme.typography.bodyLarge)
    }
}

// Muestra disponibilidad y agenda del conductor y deshabilita opciones que no se pueden elegir.
@Composable
private fun FilaConductor(conductor: ConductorOpcion, seleccionado: Boolean, onElegir: () -> Unit) {
    OpcionSeleccionable(seleccionado, conductor.habilitado, onElegir) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(conductor.nombre, style = MaterialTheme.typography.titleMedium)
            val detalle = when {
                conductor.folioEnCurso != null -> stringResource(R.string.asignar_en_curso, conductor.folioEnCurso)
                conductor.viajesAsignados > 0 ->
                    pluralStringResource(R.plurals.asignar_viajes_asignados, conductor.viajesAsignados, conductor.viajesAsignados)
                else -> stringResource(R.string.asignar_sin_viajes)
            }
            Text(detalle.conMono(conductor.folioEnCurso), color = MaterialTheme.colorScheme.onSurfaceVariant)
            EstadoChip(stringResource(conductor.estado.etiqueta), conductor.estado.estiloChip)
        }
    }
}

// Muestra patente, capacidad y estado del vehículo como una opción seleccionable.
@Composable
private fun FilaVehiculo(vehiculo: VehiculoOpcion, seleccionado: Boolean, onElegir: () -> Unit) {
    OpcionSeleccionable(seleccionado, habilitada = true, onElegir) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(vehiculo.patente, style = EstilosMono.dato)
            Text(
                pluralStringResource(R.plurals.solicitud_cantidad_pasajeros, vehiculo.capacidad, vehiculo.capacidad),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            EstadoChip(stringResource(vehiculo.estado.etiqueta), vehiculo.estado.estiloChip)
        }
    }
}

// Hace que toda la tarjeta actúe como una opción única, además del círculo de selección.
@Composable
private fun OpcionSeleccionable(
    seleccionada: Boolean,
    habilitada: Boolean,
    onElegir: () -> Unit,
    contenido: @Composable RowScope.() -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth().alpha(if (habilitada) 1f else 0.6f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(selected = seleccionada, enabled = habilitada, role = Role.RadioButton, onClick = onElegir)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = seleccionada, onClick = null, enabled = habilitada)
            contenido()
        }
    }
}
