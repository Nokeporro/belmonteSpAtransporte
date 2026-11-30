/*
 * Comprueba la consulta del reembolso después de cancelar la solicitud.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.solicitante

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoPago
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.MedioPago
import cl.belmontespa.myapplication.model.Pago
import cl.belmontespa.myapplication.model.TipoRecibo
import cl.belmontespa.myapplication.model.viajeDePrueba
import cl.belmontespa.myapplication.viewmodel.ReposP1Falsos
import cl.belmontespa.myapplication.viewmodel.aplicacionFalsa
import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SolicitudCanceladaViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private val ahora = LocalDateTime.of(2026, 10, 23, 12, 0)
    private lateinit var repos: ReposP1Falsos
    private lateinit var vm: SolicitudCanceladaViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        vm = SolicitudCanceladaViewModel(aplicacionFalsa(), repos.viajes, repos.pagos)
    }

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun cargaElMontoReembolsadoPersistido() = runTest(dispatcher) {
        repos.pago = Pago("pago-prueba", "TR-1051", 50_001, EstadoPago.REEMBOLSADO, "Banco", 12, "12345678-5",
            MedioPago.TRANSFERENCIA, TipoRecibo.BOLETA, ahora.minusDays(1), 25_000)
        repos.viajeActual.value = viajeDePrueba(ahora.plusHours(3), estado = EstadoViaje.CANCELADO)
            .copy(hashPago = "pago-prueba", estadoPago = EstadoPago.REEMBOLSADO)
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        vm.cargar("TR-1051"); runCurrent()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(25_000, vm.estado.value.pago?.montoReembolsado)
        assertEquals(EstadoViaje.CANCELADO, vm.estado.value.viaje?.estado)
    }

    @Test fun elFalloAlLeerElPagoQuedaVisibleYSePuedeReintentar() = runTest(dispatcher) {
        repos.viajeActual.value = viajeDePrueba(ahora.plusHours(3), estado = EstadoViaje.CANCELADO)
            .copy(hashPago = "pago-prueba", estadoPago = EstadoPago.ANULADO)
        repos.errorPago = ErrorApp.SinConexion
        vm.cargar("TR-1051"); runCurrent()
        assertEquals(ErrorApp.SinConexion, vm.estado.value.error); assertFalse(vm.estado.value.cargando)
        repos.errorPago = null
        repos.pago = Pago("pago-prueba", "TR-1051", 50_001, EstadoPago.ANULADO, "Banco", 12, "12345678-5",
            MedioPago.TRANSFERENCIA, TipoRecibo.BOLETA, null, null)
        vm.reintentar(); runCurrent()
        assertNull(vm.estado.value.error); assertEquals(EstadoPago.ANULADO, vm.estado.value.pago?.estado)
    }
}
