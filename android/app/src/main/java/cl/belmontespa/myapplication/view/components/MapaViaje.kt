package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.mapa.PuntoMapa
import cl.belmontespa.myapplication.mapa.RecorridoMapa
import cl.belmontespa.myapplication.mapa.recorridoParaMapa
import cl.belmontespa.myapplication.model.Ubicacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.map.RenderOptions
import org.maplibre.compose.map.RenderStats
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.createMapRuntime
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.Position

// El motor se crea solo al abrir el mapa. Cerrar vuelve al mismo detalle, sin navegar ni guardar datos.
@Composable
internal fun VerMapaViaje(
    folio: String,
    origen: Ubicacion,
    destino: Ubicacion,
    // El detalle del Conductor pide botones de 56 dp de alto; los demás usan el mínimo de 48 dp.
    alto56: Boolean = false,
    mapa: @Composable (RecorridoMapa, Modifier) -> Unit = { recorrido, modifier -> MapaInteractivo(recorrido, modifier) },
) {
    val recorrido = remember(origen, destino) { recorridoParaMapa(origen, destino) }
    var abierto by rememberSaveable(folio, origen, destino) { mutableStateOf(false) }
    BotonAncho(
        texto = stringResource(R.string.accion_ver_mapa),
        onClick = { abierto = true },
        tipo = TipoBoton.SECUNDARIO,
        habilitado = recorrido != null,
        modifier = Modifier.testTag("ver_mapa_viaje"),
        alto56 = alto56,
    )
    if (recorrido == null) {
        Text(stringResource(R.string.mapa_coordenadas_invalidas), color = MaterialTheme.colorScheme.error)
    } else if (abierto) {
        Dialog(
            onDismissRequest = { abierto = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            IconosDeBarrasSegunElTema()
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).testTag("mapa_viaje")) {
                    BarraSuperior(
                        titulo = stringResource(R.string.mapa_viaje_titulo, folio),
                        datoEnTitulo = folio,
                        onVolver = { abierto = false },
                    )
                    mapa(recorrido, Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

// Adapta los marcadores y la línea de AppOpenMap a las coordenadas reales de un viaje autorizado.
@Composable
private fun MapaInteractivo(recorrido: RecorridoMapa, modifier: Modifier) {
    var intento by remember { mutableIntStateOf(0) }
    var seleccion by rememberSaveable(recorrido) { mutableStateOf<String?>(null) }
    BoxWithConstraints(modifier) {
        val altoDirecciones = minOf(220.dp, maxHeight * 0.4f)
        Column(Modifier.fillMaxSize()) {
            // Las direcciones también se pueden leer y seleccionar sin depender de los gestos del mapa.
            Column(
                Modifier.fillMaxWidth().heightIn(max = altoDirecciones).verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.mapa_referencia), style = MaterialTheme.typography.bodySmall)
                PuntoMapa.entries.forEach { tipo ->
                    TextButton(onClick = { seleccion = tipo.name }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.mapa_direccion, stringResource(tipo.etiqueta), recorrido.ubicacion(tipo).direccion))
                    }
                }
            }
            // Cambiar la clave destruye el mapa anterior y permite reintentar con un estado limpio.
            key(intento, recorrido) {
                MotorMapa(recorrido, { seleccion = it.name }, { intento++ }, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
    seleccion?.let { nombre ->
        val tipo = PuntoMapa.entries.firstOrNull { it.name == nombre } ?: return@let
        val lugar = recorrido.ubicacion(tipo)
        AlertDialog(
            onDismissRequest = { seleccion = null },
            title = { Text(stringResource(tipo.etiqueta)) },
            text = { Text(stringResource(R.string.mapa_punto_detalle, lugar.direccion, lugar.comuna, lugar.region)) },
            confirmButton = {
                TextButton(onClick = { seleccion = null }) { Text(stringResource(R.string.accion_cerrar_mapa_punto)) }
            },
        )
    }
}

@Composable
private fun MotorMapa(
    recorrido: RecorridoMapa,
    onPunto: (PuntoMapa) -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier,
) {
    val marcadorOrigen = painterResource(R.drawable.ic_marcador_origen)
    val marcadorDestino = painterResource(R.drawable.ic_marcador_destino)
    val colorLinea = MaterialTheme.colorScheme.primary
    var encuadre by remember { mutableIntStateOf(0) }
    var encuadreInicialAplicado by rememberSaveable { mutableStateOf(false) }
    var esperaAgotada by remember { mutableStateOf(false) }
    var falloEncuadre by remember { mutableStateOf(false) }
    var fondoListo by remember { mutableStateOf(false) }
    val densidad = LocalDensity.current
    var tamano by remember { mutableStateOf(DpSize.Zero) }
    // Este diálogo es dueño de su motor: al salir libera también hilos, cachés y recursos nativos.
    // El motor global seguiría vivo después de cerrar el mapa y retendría recursos innecesarios.
    val runtime = remember { createMapRuntime() }
    DisposableEffect(runtime) { onDispose { runtime.close() } }
    val renderizado = remember { RenderOptions { maximumFps = 30 } }
    val state = rememberMapState(
        runtime = runtime,
        baseStyle = BaseStyle.Uri(BuildConfig.ESTILO_MAPA_URL),
        initialCameraPosition = CameraPosition(center = recorrido.origen.posicion(), zoom = 12.0),
    ) {
        val linea = rememberGeoJsonSource(GeoJsonData.JsonString(recorrido.geoJsonLinea()))
        LineLayer(id = "referencia-viaje", source = linea, color = const(colorLinea), width = const(4.dp))
        PuntoMapa.entries.forEach { tipo ->
            val punto = rememberGeoJsonSource(GeoJsonData.JsonString(recorrido.geoJsonPunto(tipo)))
            SymbolLayer(
                id = "punto-${tipo.name}",
                source = punto,
                iconImage = image(
                    if (tipo == PuntoMapa.ORIGEN) marcadorOrigen else marcadorDestino,
                    size = DpSize(30.dp, 40.dp),
                ),
                iconAllowOverlap = const(true),
                iconIgnorePlacement = const(true),
                iconAnchor = const(SymbolAnchor.Bottom),
                onClick = { onPunto(tipo); ClickResult.Consume },
                hitPadding = 12.dp,
            )
        }
    }
    LaunchedEffect(state) {
        delay(30_000)
        esperaAgotada = true
    }
    // Un estilo cargado todavía puede tener el fondo vacío; espera un fotograma completo del recorrido.
    LaunchedEffect(state) {
        state.events.collect { evento ->
            if (evento is MapEvent.FrameRendered && evento.stats?.mode == RenderStats.Mode.Full && encuadreInicialAplicado) {
                fondoListo = true
            }
        }
    }
    // Encuadra ambos puntos aunque estén lejos; limita el acercamiento cuando coinciden.
    LaunchedEffect(state, encuadre, tamano) {
        if (tamano.width <= 0.dp || tamano.height <= 0.dp) return@LaunchedEffect
        // El propio MapState restaura la cámara al girar el teléfono: conserva el encuadre del usuario.
        if (encuadreInicialAplicado && encuadre == 0) return@LaunchedEffect
        falloEncuadre = false
        try {
            val camara = state.cameraForCoordinates(
                listOf(recorrido.origen.posicion(), recorrido.destino.posicion()),
                CameraFit(
                    fitPadding = DpPadding(
                        left = minOf(48.dp, tamano.width / 4), top = minOf(64.dp, tamano.height / 4),
                        right = minOf(48.dp, tamano.width / 4), bottom = minOf(64.dp, tamano.height / 4),
                    ),
                ),
            )
            state.setCameraPosition(camara.copy(zoom = minOf(camara.zoom, 16.0)))
            encuadreInicialAplicado = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            falloEncuadre = true
        }
    }
    val carga = state.style.loadState
    val fallo = falloEncuadre || carga is StyleLoadState.Failed || (esperaAgotada && !fondoListo)
    val descripcion = stringResource(R.string.mapa_descripcion)
    Box(modifier.onSizeChanged { pixels ->
        tamano = with(densidad) { DpSize(pixels.width.toDp(), pixels.height.toDp()) }
    }) {
        // Los controles y la atribución predeterminados de MapLibre permanecen disponibles.
        MaplibreMap(
            Modifier.fillMaxSize().testTag(if (fondoListo && !fallo) "mapa_listo" else "mapa_superficie")
                .semantics { contentDescription = descripcion },
            state = state,
            renderOptions = renderizado,
        )
        Surface(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp), shape = MaterialTheme.shapes.small) {
            TextButton(onClick = { encuadre++ }) { Text(stringResource(R.string.mapa_centrar)) }
        }
        when {
            fallo -> Surface(Modifier.align(Alignment.Center).padding(16.dp).testTag("mapa_error"), shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.mapa_error))
                    BotonAncho(stringResource(R.string.accion_reintentar), onReintentar, tipo = TipoBoton.SECUNDARIO)
                }
            }
            !fondoListo -> Surface(
                Modifier.align(Alignment.Center).padding(16.dp), shape = MaterialTheme.shapes.medium,
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Text(stringResource(R.string.mapa_cargando))
                }
            }
        }
    }
}

private val PuntoMapa.etiqueta: Int get() = when (this) {
    PuntoMapa.ORIGEN -> R.string.campo_origen
    PuntoMapa.DESTINO -> R.string.campo_destino
}

private fun Ubicacion.posicion() = Position(latitude = latitud, longitude = longitud)
