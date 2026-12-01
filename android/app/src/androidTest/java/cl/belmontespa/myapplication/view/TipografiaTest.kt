/*
 * Comprueba que folios, patentes y horas se dibujen en IBM Plex Mono. Lee de cada texto ya dibujado
 * la fuente que usó. Cuando el dato va dentro de un título, solo él debe cambiar de letra.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoConductor
import cl.belmontespa.myapplication.model.EstadoMovil
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.Habilitacion
import cl.belmontespa.myapplication.model.Inicio
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.navigation.DestinoPantalla
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.ui.theme.IbmPlexMono
import cl.belmontespa.myapplication.view.administrador.AsignarContenido
import cl.belmontespa.myapplication.view.administrador.ResumenHabilitaciones
import cl.belmontespa.myapplication.view.components.Bloque
import cl.belmontespa.myapplication.view.components.Dato
import cl.belmontespa.myapplication.view.components.VerMapaViaje
import cl.belmontespa.myapplication.view.conductor.ConfirmarInicioContenido
import cl.belmontespa.myapplication.view.conductor.DetalleViajeContenido
import cl.belmontespa.myapplication.view.solicitante.MisSolicitudesScreen
import cl.belmontespa.myapplication.viewmodel.administrador.AsignarUiState
import cl.belmontespa.myapplication.viewmodel.administrador.ConductorOpcion
import cl.belmontespa.myapplication.viewmodel.conductor.ConfirmarInicioUiState
import cl.belmontespa.myapplication.viewmodel.conductor.DetalleViajeUiState
import cl.belmontespa.myapplication.viewmodel.solicitante.MisSolicitudesViewModel
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

class TipografiaTest {

    @get:Rule(order = 0)
    val entorno = EntornoPruebas()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val agenda = LocalDateTime.of(2026, 12, 15, 10, 0)
    private val lugar = Ubicacion("Av. Providencia 1234", "Providencia", "Metropolitana de Santiago", -33.4261, -70.611)

    private fun viaje(folio: String) = Viaje(
        folio = folio, estado = EstadoViaje.ASIGNADO, correoSolicitante = "solicitante@ejemplo.cl",
        nombreSolicitante = "Marcela Soto", telefonoSolicitante = null, razonSocial = "Empresa",
        origen = lugar, destino = lugar, fhCreacion = agenda.minusDays(1), fhAgenda = agenda,
        fhAsignacion = null, fhInicio = null, fhFin = null, numeroVuelo = null, cantidadPasajeros = 1,
        correoConductor = null, nombreConductor = null, patenteMovil = "KXJR42", hashPago = null,
        estadoPago = null, motivo = null, pasajeros = emptyList(),
    )

    private fun SemanticsNodeInteraction.dibujo(): TextLayoutResult {
        val resultados = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { pedir -> pedir(resultados) }
        return resultados.single()
    }

    private fun texto(contenido: String) = compose.onNodeWithText(contenido, useUnmergedTree = true)

    // Todo el texto usa IBM Plex Mono.
    private fun assertEnMono(contenido: String) =
        assertEquals(contenido, IbmPlexMono, texto(contenido).dibujo().layoutInput.style.fontFamily)

    // Solo el fragmento usa IBM Plex Mono; el resto conserva la letra del tema.
    private fun assertEnMonoSolo(contenido: String, fragmento: String) {
        val entrada = texto(contenido).dibujo().layoutInput
        assertNotEquals(contenido, IbmPlexMono, entrada.style.fontFamily)
        val enMono = entrada.text.spanStyles.filter { it.item.fontFamily == IbmPlexMono }
            .map { entrada.text.text.substring(it.start, it.end) }
        assertEquals(contenido, listOf(fragmento), enMono)
    }

    @Test
    fun elFolioDeCadaSolicitudVaEnMono() {
        val viajes = object : ViajeRepository(entorno.local) {
            override fun observarViajes(filtro: FiltroViajes): Flow<List<Viaje>> = MutableStateFlow(listOf(viaje("TR-1038")))
            override suspend fun refrescarViajes(filtro: FiltroViajes): Resultado<Unit> = Resultado.Exito(Unit)
        }
        val viewModel = MisSolicitudesViewModel(ApplicationProvider.getApplicationContext<Application>(), viajes)
        compose.setContent { BelmonteTheme { MisSolicitudesScreen(onNavegar = { _, _ -> }, viewModel = viewModel) } }
        compose.waitUntil(5_000) { viewModel.estado.value.viajes.isNotEmpty() }

        assertEnMono("TR-1038")
    }

    @Test
    fun laPatenteDeCadaVehiculoDeLaListaVaEnMono() {
        runBlocking {
            entorno.sesiones.guardar(
                Sesion("prueba", "recepcion@belmontespa.cl", Rol.ADMINISTRADOR, System.currentTimeMillis() + 3_600_000),
            )
        }
        compose.setContent {
            BelmonteTheme {
                DestinoPantalla(PantallaDemo.VEHICULOS, onNavegar = { _, _ -> }, onVolver = {}, onCerrarSesion = {})
            }
        }
        compose.waitUntil(15_000) { compose.onAllNodesWithText("KXJR42").fetchSemanticsNodes().isNotEmpty() }

        assertEnMono("KXJR42")
    }

    @Test
    fun laPatenteDeCadaHabilitacionVaEnMono() {
        val habilitacion = Habilitacion(
            "LPHT17", 6, EstadoMovil.DISPONIBLE, true, "ireyes@ejemplo.cl", "Iván Reyes", EstadoConductor.DISPONIBLE, true,
        )
        compose.setContent { BelmonteTheme { Column { ResumenHabilitaciones(listOf(habilitacion)) } } }

        assertEnMono("LPHT17")
    }

    // Un título que no es un folio ni una patente sigue en la letra del tema.
    @Test
    fun losDemasTitulosDeTarjetaNoCambianDeLetra() {
        compose.setContent { BelmonteTheme { Bloque("Pasajeros") { Text("Invitado") } } }

        assertNotEquals(IbmPlexMono, texto("Pasajeros").dibujo().layoutInput.style.fontFamily)
    }

    @Test
    fun enElTituloDelViajeDelConductorSoloElFolioVaEnMono() {
        compose.setContent {
            BelmonteTheme {
                DetalleViajeContenido(
                    folio = "TR-1042", estado = DetalleViajeUiState(cargando = false, error = ErrorApp.NoEncontrado),
                    onActualizar = {}, onVolver = {}, onIniciar = {}, onFinalizar = {}, onConfirmarFinalizar = {},
                    onDescartarFinalizar = {}, onRechazar = {}, onMotivo = {}, onConfirmarRechazo = {}, onDescartarRechazo = {},
                )
            }
        }

        assertEnMonoSolo(textos.getString(R.string.detalle_viaje_titulo, "TR-1042"), "TR-1042")
    }

    @Test
    fun alConfirmarElInicioElFolioVaEnMonoEnElTituloYEnLaPregunta() {
        val estado = ConfirmarInicioUiState(cargando = false, viaje = viaje("TR-1042"), inicio = Inicio.HABILITADO)
        compose.setContent {
            BelmonteTheme {
                ConfirmarInicioContenido(folio = "TR-1042", estado = estado, onActualizar = {}, onVolver = {}, onIniciar = {})
            }
        }

        assertEnMonoSolo(textos.getString(R.string.detalle_viaje_titulo, "TR-1042"), "TR-1042")
        assertEnMonoSolo(textos.getString(R.string.confirmar_inicio_titulo, "TR-1042"), "TR-1042")
    }

    @Test
    fun enElTituloDelMapaSoloElFolioVaEnMono() {
        compose.setContent {
            BelmonteTheme { VerMapaViaje("TR-1005", lugar, lugar, mapa = { _, modifier -> Text("Mapa de prueba", modifier) }) }
        }
        compose.onNodeWithTag("ver_mapa_viaje").performClick()

        assertEnMonoSolo(textos.getString(R.string.mapa_viaje_titulo, "TR-1005"), "TR-1005")
    }

    @Test
    fun alAsignarElFolioEnCursoDeUnConductorVaEnMono() {
        val ocupado = ConductorOpcion("jorge@ejemplo.cl", "Jorge Lara", EstadoConductor.OCUPADO, 1, "TR-1045", habilitado = false)
        compose.setContent {
            BelmonteTheme {
                AsignarContenido(
                    estado = AsignarUiState(cargando = false, viaje = viaje("TR-1051"), conductores = listOf(ocupado)),
                    onConductor = {}, onVehiculo = {}, onConfirmar = {}, onReintentar = {}, onVolver = {},
                )
            }
        }

        assertEnMonoSolo(textos.getString(R.string.asignar_en_curso, "TR-1045"), "TR-1045")
    }

    @Test
    fun lasFechasConHoraDeRegistroYDePagoVanEnMono() {
        val fechas = listOf(
            R.string.campo_fecha_registro to "20-11-2026 · 09:30",
            R.string.campo_registrado to "21-11-2026 · 10:00",
            R.string.pago_fecha_label to "22-11-2026 · 11:15",
        )
        compose.setContent { BelmonteTheme { Column { fechas.forEach { (etiqueta, valor) -> Dato(etiqueta, valor) } } } }

        fechas.forEach { (_, valor) -> assertEnMono(valor) }
    }
}
