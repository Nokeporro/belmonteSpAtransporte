/*
 * Comprueba los datos y las acciones del viaje del conductor.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.conductor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.CambioPendiente
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.Inicio
import cl.belmontespa.myapplication.model.PasajeroViaje
import cl.belmontespa.myapplication.model.Retraso
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.arqueo
import cl.belmontespa.myapplication.model.disponibleDesde
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.conductor.DetalleViajeUiState
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DetalleViajeScreenTest {

    @get:Rule
    // Esta regla monta una interfaz Compose de prueba sin necesitar el recorrido completo de navegación.
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val agenda = LocalDateTime.of(2026, 10, 28, 14, 30)

    private fun viaje(
        estado: EstadoViaje = EstadoViaje.ASIGNADO,
        pasajeros: List<PasajeroViaje> = listOf(
            PasajeroViaje("h1", "Constanza Ríos", agenda.minusMinutes(25)),
            PasajeroViaje("h2", "Tomás Vidal", null),
        ),
        motivo: String? = null,
    ): Viaje {
        val origen = Ubicacion("Aeropuerto A. Merino Benítez", "Pudahuel", "Metropolitana de Santiago", -33.39, -70.79)
        val destino = Ubicacion("Av. Apoquindo 5400", "Las Condes", "Metropolitana de Santiago", -33.41, -70.57)
        return Viaje(
            folio = "TR-1042", estado = estado, correoSolicitante = "crios@ejemplo.cl",
            nombreSolicitante = "Constanza Ríos", telefonoSolicitante = "+56955550101", razonSocial = "Empresa",
            origen = origen, destino = destino, fhCreacion = agenda.minusDays(2), fhAgenda = agenda,
            fhAsignacion = null, fhInicio = null, fhFin = null, numeroVuelo = "LA1502",
            cantidadPasajeros = pasajeros.size, correoConductor = "ireyes@ejemplo.cl", nombreConductor = "Iván Reyes",
            patenteMovil = "KXJR42", hashPago = null, estadoPago = null, motivo = motivo, pasajeros = pasajeros,
        )
    }

    private fun estado(
        viaje: Viaje? = viaje(),
        inicio: Inicio = Inicio.HABILITADO,
        retraso: Retraso? = null,
        error: ErrorApp? = null,
        confirmandoFin: Boolean = false,
        rechazando: Boolean = false,
        motivo: String = "",
        sinConexion: Boolean = false,
    ) = DetalleViajeUiState(
        cargando = false, viaje = viaje, retraso = retraso, arqueo = viaje?.arqueo(), inicio = inicio,
        confirmandoFin = confirmandoFin, rechazando = rechazando, motivo = motivo, error = error,
        sinConexion = sinConexion,
    )

    private class Avisos {
        val llamadas = mutableListOf<String>()
        var motivo = ""
    }

    private fun mostrar(estado: DetalleViajeUiState, avisos: Avisos = Avisos()) {
        compose.setContent {
            BelmonteTheme {
                DetalleViajeContenido(
                    folio = "TR-1042", estado = estado,
                    onActualizar = { avisos.llamadas += "actualizar" },
                    onVolver = { avisos.llamadas += "volver" },
                    onIniciar = { avisos.llamadas += "iniciar" },
                    onFinalizar = { avisos.llamadas += "finalizar" },
                    onConfirmarFinalizar = { avisos.llamadas += "confirmarFinalizar" },
                    onDescartarFinalizar = { avisos.llamadas += "descartarFinalizar" },
                    onRechazar = { avisos.llamadas += "rechazar" },
                    onMotivo = { avisos.motivo = it },
                    onConfirmarRechazo = { avisos.llamadas += "confirmarRechazo" },
                    onDescartarRechazo = { avisos.llamadas += "descartarRechazo" },
                    onDescartarCambioPendiente = { avisos.llamadas += "descartarCambio" },
                )
            }
        }
    }

    private fun texto(id: Int) = textos.getString(id)

    private fun botonRechazarDelDialogo() =
        hasText(texto(R.string.accion_rechazar)) and hasClickAction() and hasAnyAncestor(isDialog())

    @Test
    fun muestraLosDatosDelViaje() {
        mostrar(estado())

        compose.onNodeWithText(textos.getString(R.string.detalle_viaje_titulo, "TR-1042")).assertExists()
        compose.onNodeWithText("28-10-2026 · 14:30").assertExists()
        compose.onNodeWithText("LA1502").assertExists()
        compose.onAllNodesWithText("Constanza Ríos").assertCountEquals(2)
        compose.onNodeWithText("+56 9 5555 0101").assertExists()
        compose.onNodeWithText("Aeropuerto A. Merino Benítez").assertExists()
        compose.onNodeWithText("Av. Apoquindo 5400").assertExists()
        compose.onNodeWithText("KXJR42").assertExists()
        compose.onAllNodesWithContentDescription(textos.getString(R.string.chip_descripcion, texto(R.string.estado_viaje_asignado)))
            .assertCountEquals(1)
    }

    @Test
    fun elArqueoDiceCuantosAbordaronYQuienesFaltan() {
        mostrar(estado())

        compose.onNodeWithText("Abordaron 1 de 2. Faltan: Tomás Vidal.").assertExists()
        compose.onNodeWithText(textos.getString(R.string.detalle_viaje_abordo_a_las, "14:05")).assertExists()
        compose.onAllNodesWithContentDescription(textos.getString(R.string.chip_descripcion, texto(R.string.etiqueta_abordado))).assertCountEquals(1)
        compose.onAllNodesWithContentDescription(textos.getString(R.string.chip_descripcion, texto(R.string.etiqueta_por_abordar))).assertCountEquals(1)
    }

    @Test
    fun conTodosABordoElArqueoLoDice() {
        val todos = listOf(PasajeroViaje("h1", "Constanza Ríos", agenda.minusMinutes(25)), PasajeroViaje("h2", "Tomás Vidal", agenda.minusMinutes(20)))
        mostrar(estado(viaje(pasajeros = todos)))

        compose.onNodeWithText(texto(R.string.arqueo_todos)).assertExists()
    }

    @Test
    fun dentroDeLaVentanaSoloIniciarYRechazarEstanHabilitados() {
        mostrar(estado())

        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertIsEnabled()
        compose.onNodeWithText(texto(R.string.accion_finalizar)).assertIsNotEnabled()
        compose.onNodeWithText(texto(R.string.accion_rechazar)).assertIsEnabled()
    }

    @Test
    fun antesDeLaVentanaIniciarEstaDeshabilitadoYDiceDesdeCuandoSePuede() {
        val v = viaje()
        mostrar(estado(v, inicio = Inicio.ANTES_DE_LA_VENTANA).copy(viaje = v))

        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertIsNotEnabled()
        compose.onNodeWithText(textos.getString(R.string.iniciar_disponible_desde, "13:30")).assertExists()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(agenda.minusHours(1), v.disponibleDesde())
    }

    @Test
    fun vencidoAvisaAlAdministradorYNoSePuedeIniciar() {
        mostrar(estado(inicio = Inicio.VENCIDO, retraso = Retraso.VENCIDO))

        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertIsNotEnabled()
        compose.onNodeWithText(texto(R.string.iniciar_vencido)).assertExists()
        compose.onAllNodesWithContentDescription(textos.getString(R.string.chip_descripcion, texto(R.string.etiqueta_vencido)))
            .assertCountEquals(1)
    }

    @Test
    fun enCursoSoloFinalizarEstaHabilitado() {
        mostrar(estado(viaje(EstadoViaje.EN_CURSO), inicio = Inicio.NO_APLICA))

        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertIsNotEnabled()
        compose.onNodeWithText(texto(R.string.accion_finalizar)).assertIsEnabled()
        compose.onNodeWithText(texto(R.string.accion_rechazar)).assertDoesNotExist()
    }

    @Test
    fun unViajeFinalizadoNoTieneBotonesDeEstado() {
        mostrar(estado(viaje(EstadoViaje.FINALIZADO), inicio = Inicio.NO_APLICA))

        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertDoesNotExist()
        compose.onNodeWithText(texto(R.string.accion_finalizar)).assertDoesNotExist()
        compose.onNodeWithText(texto(R.string.accion_rechazar)).assertDoesNotExist()
    }

    @Test
    fun unViajeFinalizadoConservaSuArqueo() {
        mostrar(estado(viaje(EstadoViaje.FINALIZADO), inicio = Inicio.NO_APLICA))

        compose.onNodeWithText("Abordaron 1 de 2. Faltan: Tomás Vidal.").assertExists()
        compose.onAllNodesWithContentDescription(textos.getString(R.string.chip_descripcion, texto(R.string.etiqueta_por_abordar))).assertCountEquals(1)
    }

    @Test
    fun unViajeCanceladoMuestraSuMotivoYNoTieneArqueo() {
        mostrar(estado(viaje(EstadoViaje.CANCELADO, motivo = "Cancelado por la empresa"), inicio = Inicio.NO_APLICA))

        compose.onNodeWithText("Cancelado por la empresa").assertExists()
        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertDoesNotExist()
        compose.onNodeWithText("Abordaron 1 de 2. Faltan: Tomás Vidal.").assertDoesNotExist()
        compose.onNodeWithText(texto(R.string.campo_abordaje)).assertDoesNotExist()
    }

    @Test
    fun lasCuatroAccionesDelConductorMiden56DpDeAltoYOcupanElAncho() {
        mostrar(estado())
        // El contenido deja 16 dp a cada lado: un botón a todo el ancho ocupa el resto.
        val ancho = compose.onRoot().getUnclippedBoundsInRoot().width - 32.dp

        listOf(R.string.accion_iniciar, R.string.accion_finalizar, R.string.accion_ver_mapa, R.string.accion_rechazar)
            .forEach { accion ->
                compose.onNode(hasText(texto(accion)) and hasClickAction())
                    .performScrollTo()
                    .assertHeightIsAtLeast(56.dp)
                    .assertWidthIsEqualTo(ancho)
            }
    }

    @Test
    fun cadaBotonAvisaSuAccion() {
        val avisos = Avisos()
        mostrar(estado(), avisos)

        compose.onNodeWithText(texto(R.string.accion_iniciar)).performScrollTo().performClick()
        compose.onNodeWithText(texto(R.string.accion_rechazar)).performScrollTo().performClick()
        compose.onNodeWithText(texto(R.string.accion_actualizar)).performScrollTo().performClick()

        assertEquals(listOf("iniciar", "rechazar", "actualizar"), avisos.llamadas)
    }

    @Test
    fun finalizarPideConfirmacion() {
        val avisos = Avisos()
        mostrar(estado(viaje(EstadoViaje.EN_CURSO), inicio = Inicio.NO_APLICA, confirmandoFin = true), avisos)

        compose.onNodeWithText(texto(R.string.aviso_finalizar)).assertExists()
        compose.onNodeWithText(texto(R.string.accion_confirmar)).performClick()

        assertEquals(listOf("confirmarFinalizar"), avisos.llamadas)
    }

    @Test
    fun rechazarPideElMotivoYLoValidaElViewModelAlConfirmar() {
        mostrar(estado(rechazando = true))

        compose.onNodeWithText(texto(R.string.campo_motivo)).assertExists()
        compose.onNode(botonRechazarDelDialogo()).assertIsEnabled()
    }

    @Test
    fun conMotivoSePuedeConfirmarElRechazo() {
        val avisos = Avisos()
        mostrar(estado(rechazando = true, motivo = "Vehículo con falla"), avisos)

        compose.onNode(botonRechazarDelDialogo()).assertIsEnabled().performClick()

        assertEquals(listOf("confirmarRechazo"), avisos.llamadas)
    }

    @Test
    fun unConflictoSeMuestraSobreElDetalleSinOfrecerReintentar() {
        mostrar(estado(error = ErrorApp.Conflicto("El viaje cambió de estado. Actualiza el detalle.")))

        compose.onNodeWithTag("pantalla_error").assertExists()
        compose.onNodeWithText("El viaje cambió de estado. Actualiza el detalle.").assertExists()
        compose.onNodeWithTag("pantalla_contenido").assertExists()
        compose.onNodeWithText(texto(R.string.accion_reintentar)).assertDoesNotExist()
    }

    private fun chip(id: Int) = textos.getString(R.string.chip_descripcion, texto(id))

    @Test
    fun unInicioPendienteMuestraElChipYDejaSoloFinalizar() {
        mostrar(estado(viaje = viaje().copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO)), inicio = Inicio.NO_APLICA))

        compose.onAllNodesWithContentDescription(chip(R.string.etiqueta_pendiente_sincronizar)).assertCountEquals(1)
        compose.onAllNodesWithContentDescription(chip(R.string.estado_viaje_asignado)).assertCountEquals(1)
        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertIsNotEnabled()
        compose.onNodeWithText(texto(R.string.accion_finalizar)).assertIsEnabled()
        compose.onNodeWithText(texto(R.string.accion_rechazar)).assertDoesNotExist()
    }

    @Test
    fun conUnCambioPendienteYSinConexionElBannerReemplazaAlAvisoRojo() {
        mostrar(
            estado(
                viaje = viaje().copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO)),
                inicio = Inicio.NO_APLICA, error = ErrorApp.SinConexion, sinConexion = true,
            ),
        )

        compose.onNodeWithText(texto(R.string.banner_sin_conexion_conductor)).assertExists()
        compose.onNodeWithTag("pantalla_error").assertDoesNotExist()
        compose.onNodeWithText(texto(R.string.accion_reintentar)).assertExists()
    }

    @Test
    fun sinCambiosPendientesElFalloDeConexionSigueSiendoElAvisoRojo() {
        mostrar(estado(error = ErrorApp.SinConexion, sinConexion = true))

        compose.onNodeWithTag("pantalla_error").assertExists()
        compose.onNodeWithText(texto(R.string.banner_sin_conexion_conductor)).assertDoesNotExist()
    }

    @Test
    fun unConflictoMuestraElMensajeDelServidorYOfreceDescartarElCambio() {
        val avisos = Avisos()
        val conflicto = CambioPendiente(EstadoViaje.EN_CURSO, enConflicto = true, mensajeError = "El viaje fue cancelado")
        mostrar(estado(viaje = viaje().copy(cambioPendiente = conflicto)), avisos)

        compose.onNodeWithTag("pantalla_conflicto").assertExists()
        compose.onNodeWithText("El viaje fue cancelado").assertExists()
        compose.onAllNodesWithContentDescription(chip(R.string.etiqueta_cambio_en_conflicto)).assertCountEquals(1)
        compose.onAllNodesWithContentDescription(chip(R.string.etiqueta_pendiente_sincronizar)).assertCountEquals(0)
        compose.onNodeWithText(texto(R.string.accion_iniciar)).assertDoesNotExist()
        compose.onNodeWithText(texto(R.string.accion_finalizar)).assertDoesNotExist()

        compose.onNodeWithText(texto(R.string.accion_descartar_cambio)).performClick()

        assertEquals(listOf("descartarCambio"), avisos.llamadas)
    }

    @Test
    fun unConflictoSinMensajeUsaElTextoGeneral() {
        mostrar(estado(viaje = viaje().copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO, enConflicto = true))))

        compose.onNodeWithText(texto(R.string.error_sincronizacion)).assertExists()
    }

    @Test
    fun unViajeQueNoSeEncuentraOfreceReintentar() {
        val avisos = Avisos()
        mostrar(estado(viaje = null, error = ErrorApp.NoEncontrado), avisos)

        compose.onNodeWithTag("pantalla_error").assertExists()
        compose.onNodeWithText(texto(R.string.error_no_encontrado)).assertExists()
        compose.onNodeWithText(texto(R.string.accion_reintentar)).performClick()

        assertEquals(listOf("actualizar"), avisos.llamadas)
    }

    @Test
    fun laFlechaAtrasVuelve() {
        val avisos = Avisos()
        mostrar(estado(), avisos)

        compose.onNodeWithContentDescription(texto(R.string.accion_volver)).performClick()

        assertEquals(listOf("volver"), avisos.llamadas)
    }

    // Una ventana baja obliga a desplazar, como en un teléfono chico o con letra grande.
    @Test
    fun elErrorDeUnaAccionSeVeSinDesplazar() {
        var actual by mutableStateOf(estado())
        compose.setContent {
            BelmonteTheme {
                Box(Modifier.size(360.dp, 380.dp)) {
                    DetalleViajeContenido(
                    folio = "TR-1042", estado = actual,
                    onActualizar = {}, onVolver = {}, onIniciar = {}, onFinalizar = {}, onConfirmarFinalizar = {},
                    onDescartarFinalizar = {}, onRechazar = {}, onMotivo = {}, onConfirmarRechazo = {}, onDescartarRechazo = {},
                )
                }
            }
        }
        compose.onNode(hasText(textos.getString(R.string.accion_actualizar))).performScrollTo().assertIsDisplayed()
        // La parte de arriba, donde aparece el aviso, quedó fuera de la vista.
        compose.onNodeWithText("LA1502").assertIsNotDisplayed()

        compose.runOnIdle { actual = actual.copy(error = ErrorApp.Inesperado) }

        compose.onNodeWithText(textos.getString(R.string.error_inesperado)).assertIsDisplayed()
    }
}
