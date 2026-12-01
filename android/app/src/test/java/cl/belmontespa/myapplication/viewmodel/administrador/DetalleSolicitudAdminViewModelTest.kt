/*
 * Comprueba la consulta actualizada del viaje que ve el administrador.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.administrador

import cl.belmontespa.myapplication.model.ErrorApp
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
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleSolicitudAdminViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repos: ReposP1Falsos
    private lateinit var vm: DetalleSolicitudAdminViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        repos.viajeActual.value = viajeDePrueba(LocalDateTime.of(2026, 11, 15, 15, 0))
        vm = DetalleSolicitudAdminViewModel(aplicacionFalsa(), repos.viajes, repos.pagos)
    }
    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun un403OUn404AlPedirElViajePidenVolverALaLista() = runTest(dispatcher) {
        vm.cargar(repos.viajeActual.value!!.folio); runCurrent()
        for (rechazo in listOf(ErrorApp.SinPermiso(), ErrorApp.NoEncontrado)) {
            repos.errorRefrescoViaje = rechazo
            vm.reintentar(); runCurrent()
            assertEquals(rechazo, vm.estado.value.sinAcceso)
        }
    }

    @Test fun sinRedNiTiempoAgotadoNoPidenVolverALaLista() = runTest(dispatcher) {
        vm.cargar(repos.viajeActual.value!!.folio); runCurrent()
        for (fallo in listOf(ErrorApp.SinConexion, ErrorApp.TiempoAgotado, ErrorApp.Inesperado)) {
            repos.errorRefrescoViaje = fallo
            vm.reintentar(); runCurrent()
            assertNull(vm.estado.value.sinAcceso)
        }
    }

    @Test fun abrirYReintentarConsultanElServidorYSinConexionConservanElDetalle() = runTest(dispatcher) {
        val folio = repos.viajeActual.value!!.folio
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        vm.cargar(folio); runCurrent()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertNotNull(vm.estado.value.viaje)
        repos.errorRefrescoViaje = ErrorApp.SinConexion
        vm.reintentar(); runCurrent()
        assertEquals(listOf(folio, folio), repos.refrescosViaje)
        assertNotNull(vm.estado.value.viaje)
        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertFalse(vm.estado.value.actualizando)
        repos.errorRefrescoViaje = null
        vm.reintentar(); runCurrent()
        assertNotNull(vm.estado.value.viaje)
        assertNull(vm.estado.value.error)
    }

    @Test fun sinAccesoOSinRegistroSeOcultaLoGuardado() = runTest(dispatcher) {
        vm.cargar(repos.viajeActual.value!!.folio); runCurrent()
        for (rechazo in listOf(ErrorApp.SinPermiso(), ErrorApp.NoEncontrado)) {
            repos.errorRefrescoViaje = null
            vm.reintentar(); runCurrent()
            assertNotNull(vm.estado.value.viaje)
            repos.errorRefrescoViaje = rechazo
            vm.reintentar(); runCurrent()
            assertNull(vm.estado.value.viaje); assertNull(vm.estado.value.pago)
            assertEquals(rechazo, vm.estado.value.error)
            assertFalse(vm.estado.value.actualizando)
        }
    }

    @Test fun mientrasElServidorNoRespondeSeVeLoGuardadoYSigueElIndicador() = runTest(dispatcher) {
        repos.esperaRefresco = CompletableDeferred()
        vm.cargar(repos.viajeActual.value!!.folio); runCurrent()
        assertNotNull(vm.estado.value.viaje)
        assertFalse(vm.estado.value.cargando)
        assertTrue(vm.estado.value.actualizando)
        repos.esperaRefresco!!.complete(Unit); runCurrent()
        assertFalse(vm.estado.value.actualizando)
    }
}
