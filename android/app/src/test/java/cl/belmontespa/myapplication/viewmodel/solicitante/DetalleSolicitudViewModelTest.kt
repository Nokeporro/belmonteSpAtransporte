/*
 * Comprueba el detalle de una solicitud propia y el resumen de su pago.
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
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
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
class DetalleSolicitudViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    // Fija la hora de este escenario para repetir exactamente las mismas condiciones de vigencia y horarios.
    private val clock = Clock.fixed(Instant.parse("2026-10-24T15:00:00Z"), ZoneId.of("America/Santiago"))
    private lateinit var repos: ReposP1Falsos
    private lateinit var vm: DetalleSolicitudViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        repos.viajeActual.value = viajeDePrueba(LocalDateTime.now(clock).plusHours(3))
            .copy(hashPago = "pago", estadoPago = EstadoPago.PAGADO)
        repos.pago = Pago("pago", repos.viajeActual.value!!.folio, 50001, EstadoPago.PAGADO, "Banco", 12,
            "12345678-5", MedioPago.TRANSFERENCIA, TipoRecibo.BOLETA, LocalDateTime.now(clock), null)
        vm = DetalleSolicitudViewModel(aplicacionFalsa(), repos.viajes, repos.pagos, clock)
    }

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    private fun cargar() = vm.cargar(repos.viajeActual.value!!.folio)

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun un403OUn404AlPedirElViajePidenVolverALaLista() = runTest(dispatcher) {
        for (rechazo in listOf(ErrorApp.SinPermiso(), ErrorApp.NoEncontrado)) {
            cargar(); runCurrent()
            repos.errorRefrescoViaje = rechazo
            vm.reintentar(); runCurrent()
            assertEquals(rechazo, vm.estado.value.sinAcceso)
        }
    }

    @Test fun sinRedNiTiempoAgotadoNoPidenVolverALaLista() = runTest(dispatcher) {
        cargar(); runCurrent()
        for (fallo in listOf(ErrorApp.SinConexion, ErrorApp.TiempoAgotado, ErrorApp.Inesperado)) {
            repos.errorRefrescoViaje = fallo
            vm.reintentar(); runCurrent()
            assertNull(vm.estado.value.sinAcceso)
        }
    }

    @Test fun muestraLosCincoEstadosYElReembolsoDeLaSolicitud() = runTest(dispatcher) {
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        cargar(); runCurrent()
        for (estado in EstadoPago.entries) {
            repos.pago = repos.pago!!.copy(estado = estado, montoReembolsado = if (estado == EstadoPago.REEMBOLSADO) 25000 else null)
            repos.viajeActual.value = repos.viajeActual.value!!.copy(estadoPago = estado); runCurrent()
            // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
            assertEquals(repos.pago, vm.estado.value.pago); assertNull(vm.estado.value.errorPago)
            assertFalse(vm.estado.value.cargandoPago)
        }
    }

    @Test fun sinPagoNoConsultaNiConservaElPagoAnterior() = runTest(dispatcher) {
        cargar(); runCurrent(); assertNotNull(vm.estado.value.pago)
        repos.viajeActual.value = repos.viajeActual.value!!.copy(hashPago = null, estadoPago = null); runCurrent()
        assertEquals(1, repos.consultasPago); assertNull(vm.estado.value.pago); assertNull(vm.estado.value.errorPago)
    }

    @Test fun elFalloDelPagoConservaLaSolicitudYLaObservacionYPermiteReintentar() = runTest(dispatcher) {
        repos.errorPago = ErrorApp.SinConexion; cargar(); runCurrent()
        assertNotNull(vm.estado.value.viaje); assertNull(vm.estado.value.error)
        assertEquals(ErrorApp.SinConexion, vm.estado.value.errorPago); assertNull(vm.estado.value.pago)
        repos.errorPago = null; vm.reintentar(); runCurrent()
        assertEquals(repos.pago, vm.estado.value.pago); assertNull(vm.estado.value.errorPago)
        repos.pago = repos.pago!!.copy(estado = EstadoPago.ANULADO)
        repos.viajeActual.value = repos.viajeActual.value!!.copy(estado = EstadoViaje.CANCELADO, estadoPago = EstadoPago.ANULADO); runCurrent()
        assertEquals(EstadoPago.ANULADO, vm.estado.value.pago!!.estado)
    }

    @Test fun unaConsultaLentaNoOcultaElViajeNiReapareceSiElViajeYaNoTienePago() = runTest(dispatcher) {
        // Esta señal permite detener y liberar una respuesta para comprobar qué ocurre durante un envío lento.
        repos.esperaPago = CompletableDeferred(); cargar(); runCurrent()
        assertNotNull(vm.estado.value.viaje); assertFalse(vm.estado.value.cargando); assertTrue(vm.estado.value.cargandoPago)
        repos.viajeActual.value = repos.viajeActual.value!!.copy(hashPago = null, estadoPago = null); runCurrent()
        repos.esperaPago!!.complete(Unit); runCurrent()
        assertNull(vm.estado.value.pago); assertFalse(vm.estado.value.cargandoPago)
    }

    @Test fun alVolverAPrimerPlanoRecargaElPagoAunqueElViajeNoHayaEmitido() = runTest(dispatcher) {
        cargar(); runCurrent(); repos.pago = repos.pago!!.copy(estado = EstadoPago.REEMBOLSADO, montoReembolsado = 25000)
        vm.alVolverAPrimerPlano(); runCurrent()
        assertEquals(2, repos.consultasPago); assertEquals(25000, vm.estado.value.pago!!.montoReembolsado)
    }

    @Test fun unaSolicitudInexistenteSeInformaComoNoEncontrada() = runTest(dispatcher) {
        repos.viajeActual.value = null; vm.cargar("TR-9999"); runCurrent()
        assertEquals(ErrorApp.NoEncontrado, vm.estado.value.error); assertNull(vm.estado.value.viaje)
    }

    @Test fun consultaElServidorAlAbrirYAlReintentarAunqueExistaCache() = runTest(dispatcher) {
        cargar(); runCurrent()
        vm.reintentar(); runCurrent()
        assertEquals(listOf(repos.viajeActual.value!!.folio, repos.viajeActual.value!!.folio), repos.refrescosViaje)
    }

    @Test fun unaRespuestaSinPermisoOcultaElViajeAnteriorYPermiteReintentar() = runTest(dispatcher) {
        cargar(); runCurrent(); assertNotNull(vm.estado.value.viaje)
        repos.errorRefrescoViaje = ErrorApp.SinPermiso()
        vm.reintentar(); runCurrent()
        assertNull(vm.estado.value.viaje); assertNull(vm.estado.value.pago)
        assertEquals(ErrorApp.SinPermiso(), vm.estado.value.error)
        repos.errorRefrescoViaje = null; vm.reintentar(); runCurrent()
        assertNotNull(vm.estado.value.viaje); assertNull(vm.estado.value.error)
    }

    @Test fun sinConexionAlRecargarConservaElViajeYAvisa() = runTest(dispatcher) {
        cargar(); runCurrent()
        repos.errorRefrescoViaje = ErrorApp.SinConexion
        vm.reintentar(); runCurrent()
        assertNotNull(vm.estado.value.viaje); assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertFalse(vm.estado.value.actualizando); assertFalse(vm.estado.value.cargando)
    }

    @Test fun mientrasElServidorNoRespondeSeVeLoGuardadoYVolverNoLanzaOtraConsulta() = runTest(dispatcher) {
        repos.esperaRefresco = CompletableDeferred(); cargar(); runCurrent()
        assertNotNull(vm.estado.value.viaje); assertTrue(vm.estado.value.actualizando)
        vm.alVolverAPrimerPlano(); runCurrent()
        assertEquals(1, repos.refrescosViaje.size)
        repos.esperaRefresco!!.complete(Unit); runCurrent()
        assertFalse(vm.estado.value.actualizando)
    }

    @Test fun unViajeQueNoEstaGuardadoEsperaAlServidorAntesDeDecirQueNoExiste() = runTest(dispatcher) {
        repos.viajeActual.value = null; repos.esperaRefresco = CompletableDeferred()
        vm.cargar("TR-9999"); runCurrent()
        assertTrue(vm.estado.value.cargando); assertNull(vm.estado.value.error)
        repos.esperaRefresco!!.complete(Unit); runCurrent()
        assertFalse(vm.estado.value.cargando); assertEquals(ErrorApp.NoEncontrado, vm.estado.value.error)
    }
}
