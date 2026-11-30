/*
 * Comprueba la activación del vehículo y la conservación de su QR.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.administrador

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoMovil
import cl.belmontespa.myapplication.model.Movil
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.viewmodel.ReposP1Falsos
import cl.belmontespa.myapplication.viewmodel.aplicacionFalsa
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
class DetalleVehiculoViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repos: ReposP1Falsos
    private lateinit var vm: DetalleVehiculoViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        repos.perfil = repos.perfil.copy(rol = Rol.ADMINISTRADOR)
        repos.moviles.add(Movil("ZZ1234", 4, null, true, EstadoMovil.DISPONIBLE, "0123456789ABCDEF"))
        vm = DetalleVehiculoViewModel(aplicacionFalsa(), repos.flota, repos.cuentas)
    }

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun elMovilConservaQrCapacidadYGps() = runTest(dispatcher) {
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        vm.cargar("ZZ1234"); runCurrent()
        val original = vm.estado.value.movil!!
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        vm.cambiarActivo(); runCurrent(); assertEquals(original.copy(activo = false), vm.estado.value.movil)
        vm.cambiarActivo(); runCurrent(); assertEquals(original, vm.estado.value.movil)
    }

    @Test fun elConflictoYLaDesconexionNoAfirmanExitoNiCambianElEstado() = runTest(dispatcher) {
        vm.cargar("ZZ1234"); runCurrent()
        for (error in listOf(ErrorApp.Conflicto("Tiene viajes asignados."), ErrorApp.SinConexion)) {
            repos.fallo = error; vm.cambiarActivo(); runCurrent()
            assertTrue(vm.estado.value.movil!!.activo); assertEquals(error, vm.estado.value.error)
            assertNull(vm.estado.value.aviso); assertFalse(vm.estado.value.enviando)
        }
        repos.fallo = null; vm.reintentar(); runCurrent(); vm.cambiarActivo(); runCurrent()
        assertFalse(vm.estado.value.movil!!.activo)
    }

    @Test fun soloElAdministradorPuedeCambiarElActivo() = runTest(dispatcher) {
        repos.perfil = repos.perfil.copy(rol = Rol.CONDUCTOR)
        vm.cargar("ZZ1234"); runCurrent(); vm.cambiarActivo(); runCurrent()
        assertTrue(vm.estado.value.error is ErrorApp.SinPermiso); assertEquals(0, repos.cambiosActivo)
    }

    @Test fun unVehiculoInexistenteSeInformaComoNoEncontrado() = runTest(dispatcher) {
        vm.cargar("NOEXISTE"); runCurrent()
        assertEquals(ErrorApp.NoEncontrado, vm.estado.value.error); assertNull(vm.estado.value.movil)
    }
}
