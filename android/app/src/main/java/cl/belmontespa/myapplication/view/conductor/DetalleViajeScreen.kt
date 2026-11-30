package cl.belmontespa.myapplication.view.conductor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.AppNavegacion
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.Inicio
import cl.belmontespa.myapplication.model.arqueo
import cl.belmontespa.myapplication.model.disponibleDesde
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.ui.theme.EstilosMono
import cl.belmontespa.myapplication.util.Formatos
import cl.belmontespa.myapplication.view.components.ArqueoDeAbordaje
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.BannerSinConexion
import cl.belmontespa.myapplication.view.components.BarraSuperior
import cl.belmontespa.myapplication.view.components.BotonAncho
import cl.belmontespa.myapplication.view.components.CampoTexto
import cl.belmontespa.myapplication.view.components.EstadoChip
import cl.belmontespa.myapplication.view.components.EstiloChip
import cl.belmontespa.myapplication.view.components.PantallaCargando
import cl.belmontespa.myapplication.view.components.PantallaError
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.view.components.VerMapaViaje
import cl.belmontespa.myapplication.view.components.estiloChip
import cl.belmontespa.myapplication.view.components.etiqueta
import cl.belmontespa.myapplication.view.components.etiquetaCalculada
import cl.belmontespa.myapplication.view.components.texto
import cl.belmontespa.myapplication.viewmodel.administrador.CAMPO_MOTIVO
import cl.belmontespa.myapplication.viewmodel.conductor.DetalleViajeUiState
import cl.belmontespa.myapplication.viewmodel.conductor.DetalleViajeViewModel

// Conecta el detalle con las acciones del conductor y con la navegación entre pantallas.
@Composable
fun DetalleViajeScreen(
    folio: String,
    onNavegar: (PantallaDemo, String) -> Unit,
    onVolver: () -> Unit,
    abrirNavegacion: Boolean = false,
    escenario: EscenarioDemo? = null,
    viewModel: DetalleViajeViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(folio) { viewModel.cargar(folio) }
    val cargado = estado.viaje != null
    LaunchedEffect(abrirNavegacion, cargado) { if (abrirNavegacion && cargado) viewModel.mostrarOpciones() }
    // Atiende el resultado como una acción de navegación, fuera del dibujo de los componentes.
    LaunchedEffect(estado.rechazado) { if (estado.rechazado) onNavegar(PantallaDemo.MIS_VIAJES, "") }
    // Al volver a la app recalcula datos que dependen de la hora o que pudieron cambiar afuera.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.alVolverAPrimerPlano() }
    DetalleViajeContenido(
        folio = folio,
        estado = estado,
        onActualizar = viewModel::actualizar,
        onVolver = onVolver,
        onNavegar = viewModel::navegar,
        onIniciar = { onNavegar(PantallaDemo.CONFIRMAR_INICIO, folio) },
        onFinalizar = viewModel::pedirFinalizar,
        onConfirmarFinalizar = viewModel::confirmarFinalizar,
        onDescartarFinalizar = viewModel::descartarFinalizar,
        onRechazar = viewModel::pedirRechazo,
        onMotivo = viewModel::escribirMotivo,
        onConfirmarRechazo = viewModel::confirmarRechazo,
        onDescartarRechazo = viewModel::descartarRechazo,
        onElegirApp = viewModel::elegir,
        onCerrarOpciones = viewModel::cerrarOpciones,
        escenario = escenario,
        onDescartarCambio = { onNavegar(PantallaDemo.DETALLE_VIAJE, folio) },
        onDescartarCambioPendiente = viewModel::descartarCambio,
    )
}

// Escenarios visuales de demostración; permiten enseñar falta de conexión y conflictos.
enum class EscenarioDemo { SIN_CONEXION, CONFLICTO }

// Dibuja datos y controles y abre los diálogos de finalización, rechazo o elección de app de rutas.
@Composable
fun DetalleViajeContenido(
    folio: String,
    estado: DetalleViajeUiState,
    onActualizar: () -> Unit,
    onVolver: () -> Unit,
    onNavegar: () -> Unit,
    onIniciar: () -> Unit,
    onFinalizar: () -> Unit,
    onConfirmarFinalizar: () -> Unit,
    onDescartarFinalizar: () -> Unit,
    onRechazar: () -> Unit,
    onMotivo: (String) -> Unit,
    onConfirmarRechazo: () -> Unit,
    onDescartarRechazo: () -> Unit,
    onElegirApp: (AppNavegacion) -> Unit,
    onCerrarOpciones: () -> Unit,
    escenario: EscenarioDemo? = null,
    onDescartarCambio: () -> Unit = {},
    onDescartarCambioPendiente: () -> Unit = {},
) {
    val viaje = estado.viaje
    val error = estado.error
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        BarraSuperior(titulo = stringResource(R.string.detalle_viaje_titulo, folio), onVolver = onVolver)
        when {
            estado.cargando || estado.rechazado -> PantallaCargando()
            viaje == null -> Box(Modifier.testTag("pantalla_error")) {
                PantallaError(texto = (error ?: ErrorApp.NoEncontrado).texto(), onReintentar = onActualizar)
            }
            else -> Column(
                modifier = Modifier
                    .testTag("pantalla_contenido")
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (error != null) {
                    if (!(error is ErrorApp.SinConexion && estado.bannerSinConexion)) {
                        Aviso(error.texto(), TonoAviso.PELIGRO, Modifier.testTag("pantalla_error"))
                    }
                    if (error !is ErrorApp.Conflicto) {
                        BotonAncho(stringResource(R.string.accion_reintentar), onActualizar, tipo = TipoBoton.SECUNDARIO)
                    }
                }
                if (estado.bannerSinConexion) BannerSinConexion()
                Escenario(escenario, onActualizar, onDescartarCambio)
                CambioEnConflicto(estado, onDescartarCambio = onDescartarCambioPendiente)
                Datos(estado)
                estado.arqueo?.let { ArqueoDeAbordaje(it, viaje.pasajeros) }
                if (estado.conControles) {
                    Controles(estado, onNavegar, onIniciar, onFinalizar, onRechazar)
                }
                BotonAncho(stringResource(R.string.accion_actualizar), onActualizar, tipo = TipoBoton.SECUNDARIO)
            }
        }
    }
    if (estado.confirmandoFin) {
        AlertDialog(
            onDismissRequest = onDescartarFinalizar,
            text = { Text(stringResource(R.string.aviso_finalizar)) },
            confirmButton = { TextButton(onClick = onConfirmarFinalizar) { Text(stringResource(R.string.accion_confirmar)) } },
            dismissButton = { TextButton(onClick = onDescartarFinalizar) { Text(stringResource(R.string.accion_cancelar)) } },
        )
    }
    estado.opcionesDeNavegacion?.let { HojaAbrirCon(it, onElegirApp, onCerrarOpciones) }
    if (estado.rechazando) {
        AlertDialog(
            onDismissRequest = onDescartarRechazo,
            title = { Text(stringResource(R.string.accion_rechazar)) },
            text = {
                CampoTexto(
                    valor = estado.motivo,
                    onCambio = onMotivo,
                    etiqueta = stringResource(R.string.campo_motivo),
                    error = estado.errores[CAMPO_MOTIVO],
                    habilitado = !estado.enviando,
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmarRechazo, enabled = estado.puedeConfirmarRechazo) {
                    Text(stringResource(R.string.accion_rechazar))
                }
            },
            dismissButton = { TextButton(onClick = onDescartarRechazo) { Text(stringResource(R.string.accion_cancelar)) } },
        )
    }
}

// Dibuja los avisos ilustrativos del modo demo sin cambiar el viaje real.
@Composable
private fun Escenario(escenario: EscenarioDemo?, onActualizar: () -> Unit, onDescartarCambio: () -> Unit) {
    when (escenario) {
        EscenarioDemo.SIN_CONEXION -> {
            BannerSinConexion()
            EstadoChip(stringResource(R.string.etiqueta_pendiente_sincronizar), EstiloChip.AVISO)
            Aviso(stringResource(R.string.aviso_sincronizacion_demo), TonoAviso.INFORMACION)
        }
        EscenarioDemo.CONFLICTO -> {
            Aviso(stringResource(R.string.aviso_escenario_conflicto), TonoAviso.INFORMACION)
            BotonAncho(stringResource(R.string.accion_descartar_cambio), onDescartarCambio, tipo = TipoBoton.SECUNDARIO)
            Aviso(stringResource(R.string.aviso_cambio_conflicto), TonoAviso.PELIGRO)
            BotonAncho(stringResource(R.string.accion_actualizar), onActualizar, tipo = TipoBoton.SECUNDARIO)
        }
        null -> Unit
    }
}

// Muestra el cambio local que no pudo aceptarse y permite descartarlo.
@Composable
private fun CambioEnConflicto(estado: DetalleViajeUiState, onDescartarCambio: () -> Unit) {
    val cambio = estado.viaje?.cambioPendiente?.takeIf { it.enConflicto } ?: return
    Aviso(
        cambio.mensajeError ?: stringResource(R.string.error_sincronizacion),
        TonoAviso.PELIGRO,
        Modifier.testTag("pantalla_conflicto"),
    )
    BotonAncho(
        stringResource(R.string.accion_descartar_cambio), onDescartarCambio,
        tipo = TipoBoton.SECUNDARIO, habilitado = !estado.enviando,
    )
}

// Muestra estados, ruta, contacto y vehículo; los datos opcionales se omiten si no existen.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Datos(estado: DetalleViajeUiState) {
    val viaje = estado.viaje ?: return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EstadoChip(stringResource(viaje.estado.etiqueta), viaje.estado.estiloChip, grande = true)
        estado.retraso?.etiquetaCalculada?.let { EstadoChip(stringResource(it.etiqueta), it.estiloChip, grande = true) }
        viaje.cambioPendiente?.etiquetaCalculada?.let { EstadoChip(stringResource(it.etiqueta), it.estiloChip, grande = true) }
    }
    Dato(stringResource(R.string.detalle_viaje_horario), Formatos.fechaHoraDetalle(viaje.fhAgenda), mono = true)
    viaje.numeroVuelo?.let { Dato(stringResource(R.string.detalle_viaje_vuelo), it, mono = true) }
    Dato(stringResource(R.string.detalle_viaje_solicitante), viaje.nombreSolicitante)
    viaje.telefonoSolicitante?.let { Dato(stringResource(R.string.campo_telefono), Formatos.telefono(it), mono = true) }
    Dato(stringResource(R.string.campo_origen), viaje.origen.direccion)
    Dato(stringResource(R.string.campo_destino), viaje.destino.direccion)
    VerMapaViaje(viaje.folio, viaje.origen, viaje.destino)
    viaje.patenteMovil?.let { Dato(stringResource(R.string.campo_vehiculo), it, mono = true) }
    viaje.motivo?.let { Dato(stringResource(R.string.campo_motivo), it) }
}

// Dibuja una etiqueta y un valor y permite destacar identificadores con letra monoespaciada.
@Composable
private fun Dato(etiqueta: String, valor: String, mono: Boolean = false) {
    Column {
        Text(etiqueta, style = EstilosMono.etiqueta)
        Text(valor, style = if (mono) EstilosMono.dato else MaterialTheme.typography.bodyLarge)
    }
}

// Ofrece iniciar, finalizar, navegar o rechazar según las condiciones calculadas por el ViewModel.
@Composable
private fun Controles(
    estado: DetalleViajeUiState,
    onNavegar: () -> Unit,
    onIniciar: () -> Unit,
    onFinalizar: () -> Unit,
    onRechazar: () -> Unit,
) {
    val viaje = estado.viaje ?: return
    BotonAncho(stringResource(R.string.accion_iniciar), onIniciar, habilitado = estado.puedeIniciar, alto56 = true)
    BotonAncho(
        stringResource(R.string.accion_finalizar), onFinalizar,
        tipo = TipoBoton.SECUNDARIO, habilitado = estado.puedeFinalizar, alto56 = true,
    )
    estado.disponibleDesde?.let {
        Text(
            stringResource(R.string.iniciar_disponible_desde, Formatos.hora(it)),
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (estado.inicio == Inicio.VENCIDO) {
        Aviso(stringResource(R.string.iniciar_vencido), TonoAviso.AVISO)
    }
    val navegar = if (estado.vigente?.estado == EstadoViaje.EN_CURSO) R.string.accion_navegar_destino else R.string.accion_navegar_origen
    BotonAncho(stringResource(navegar), onNavegar, tipo = TipoBoton.SECUNDARIO, alto56 = true)
    if (estado.sinAppDeNavegacion) {
        Aviso(stringResource(R.string.error_sin_app_navegacion), TonoAviso.AVISO, Modifier.testTag("pantalla_aviso_navegacion"))
    }
    if (viaje.estado == EstadoViaje.ASIGNADO && viaje.cambioPendiente == null) {
        BotonAncho(
            stringResource(R.string.accion_rechazar), onRechazar,
            tipo = TipoBoton.PELIGRO, habilitado = estado.puedeRechazar, alto56 = true,
        )
    }
}

// Abre un panel inferior con las apps de navegación disponibles y devuelve la elección del usuario.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaAbrirCon(apps: List<AppNavegacion>, onElegir: (AppNavegacion) -> Unit, onCerrar: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onCerrar, modifier = Modifier.testTag("pantalla_hoja_navegacion")) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.navegacion_abrir_con),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
            )
            apps.forEach { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.Button) { onElegir(app) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(app.nombre, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
