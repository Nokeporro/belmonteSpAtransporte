/*
 * Comprueba qué se muestra en las pantallas que guardan viajes cuando no hay nada guardado y el
 * servidor no se alcanza. Las dos listas que se dibujan a partir de un estado se prueban en sus
 * propias clases.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.repository.api.ErrorMapper
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.view.administrador.DetalleSolicitudAdminScreen
import cl.belmontespa.myapplication.view.conductor.DetalleViajeContenido
import cl.belmontespa.myapplication.view.solicitante.DetalleSolicitudScreen
import cl.belmontespa.myapplication.view.solicitante.MisSolicitudesScreen
import cl.belmontespa.myapplication.viewmodel.administrador.DetalleSolicitudAdminViewModel
import cl.belmontespa.myapplication.viewmodel.conductor.DetalleViajeUiState
import cl.belmontespa.myapplication.viewmodel.solicitante.DetalleSolicitudViewModel
import cl.belmontespa.myapplication.viewmodel.solicitante.MisSolicitudesViewModel
import java.net.SocketTimeoutException
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

class SinDatosGuardadosTest {

    @get:Rule(order = 0)
    val entorno = EntornoPruebas()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val aplicacion = ApplicationProvider.getApplicationContext<Application>()

    // Un servidor que no se alcanza, con la lista que ya hubiera en el teléfono.
    private fun viajesSinServidor(fallo: ErrorApp = ErrorApp.SinConexion, guardados: List<Viaje> = emptyList()) =
        object : ViajeRepository(entorno.local) {
            override fun observarViajes(filtro: FiltroViajes): Flow<List<Viaje>> = MutableStateFlow(guardados)
            override fun observarViaje(folio: String): Flow<Viaje?> = MutableStateFlow(null)
            override suspend fun refrescarViajes(filtro: FiltroViajes): Resultado<Unit> = Resultado.Fallo(fallo)
            override suspend fun refrescarViaje(folio: String): Resultado<Unit> = Resultado.Fallo(fallo)
        }

    private fun mostrarMisSolicitudes(viajes: ViajeRepository) {
        val viewModel = MisSolicitudesViewModel(aplicacion, viajes)
        compose.setContent { BelmonteTheme { MisSolicitudesScreen(onNavegar = { _, _ -> }, viewModel = viewModel) } }
        compose.waitUntil(5_000) { viewModel.estado.value.error != null && !viewModel.estado.value.actualizando }
    }

    private fun seVe(id: Int) = compose.onNodeWithText(textos.getString(id)).assertIsDisplayed()
    private fun noEsta(id: Int) = compose.onNodeWithText(textos.getString(id)).assertDoesNotExist()

    @Test
    fun misSolicitudesSinConexionNiNadaGuardadoPidenConectarseSinDecirQueNoHaySolicitudes() {
        mostrarMisSolicitudes(viajesSinServidor())

        seVe(R.string.error_sin_datos_guardados)
        noEsta(R.string.vacio_mis_solicitudes)
    }

    // El servidor está al alcance, solo tardó: no se pide conectarse.
    @Test
    fun conUnTiempoAgotadoMisSolicitudesNoPidenConectarse() {
        mostrarMisSolicitudes(viajesSinServidor(ErrorMapper.aErrorApp(SocketTimeoutException("timeout"))))

        seVe(R.string.error_tiempo_agotado)
        noEsta(R.string.error_sin_datos_guardados)
        noEsta(R.string.vacio_mis_solicitudes)
    }

    @Test
    fun conSolicitudesGuardadasElAvisoSigueSiendoSinConexion() {
        val lugar = Ubicacion("Av. Providencia 1234", "Providencia", "Metropolitana de Santiago", -33.4261, -70.611)
        val agenda = LocalDateTime.of(2026, 12, 15, 10, 0)
        val guardada = Viaje(
            folio = "TR-1038", estado = EstadoViaje.PENDIENTE, correoSolicitante = "solicitante@ejemplo.cl",
            nombreSolicitante = "Marcela Soto", telefonoSolicitante = null, razonSocial = "Empresa",
            origen = lugar, destino = lugar, fhCreacion = agenda.minusDays(1), fhAgenda = agenda,
            fhAsignacion = null, fhInicio = null, fhFin = null, numeroVuelo = null, cantidadPasajeros = 1,
            correoConductor = null, nombreConductor = null, patenteMovil = null, hashPago = null,
            estadoPago = null, motivo = null, pasajeros = emptyList(),
        )

        mostrarMisSolicitudes(viajesSinServidor(guardados = listOf(guardada)))

        seVe(R.string.error_sin_conexion)
        compose.onNodeWithText("TR-1038").assertExists()
        noEsta(R.string.error_sin_datos_guardados)
    }

    @Test
    fun elDetalleDeUnaSolicitudSinConexionNiNadaGuardadoPideConectarse() {
        val viewModel = DetalleSolicitudViewModel(aplicacion, viajesSinServidor())
        compose.setContent {
            BelmonteTheme {
                DetalleSolicitudScreen(
                    pantalla = PantallaDemo.DETALLE_SOLICITUD, folio = "TR-1038",
                    onNavegar = { _, _ -> }, onVolver = {}, onSinAcceso = {}, viewModel = viewModel,
                )
            }
        }
        compose.waitUntil(5_000) { viewModel.estado.value.error != null && !viewModel.estado.value.cargando }

        seVe(R.string.error_sin_datos_guardados)
    }

    @Test
    fun elDetalleDelAdministradorSinConexionNiNadaGuardadoPideConectarse() {
        val viewModel = DetalleSolicitudAdminViewModel(aplicacion, viajesSinServidor())
        compose.setContent {
            BelmonteTheme {
                DetalleSolicitudAdminScreen(
                    pantalla = PantallaDemo.DETALLE_ADMIN, folio = "TR-1038",
                    onNavegar = { _, _ -> }, onVolver = {}, onSinAcceso = {}, viewModel = viewModel,
                )
            }
        }
        compose.waitUntil(5_000) { viewModel.estado.value.error != null && !viewModel.estado.value.cargando }

        seVe(R.string.error_sin_datos_guardados)
    }

    @Test
    fun elDetalleDelConductorSinConexionNiViajeGuardadoPideConectarse() {
        compose.setContent {
            BelmonteTheme {
                DetalleViajeContenido(
                    folio = "TR-1042", estado = DetalleViajeUiState(cargando = false, error = ErrorApp.SinConexion),
                    onActualizar = {}, onVolver = {}, onIniciar = {}, onFinalizar = {}, onConfirmarFinalizar = {},
                    onDescartarFinalizar = {}, onRechazar = {}, onMotivo = {}, onConfirmarRechazo = {}, onDescartarRechazo = {},
                )
            }
        }

        seVe(R.string.error_sin_datos_guardados)
    }
}
