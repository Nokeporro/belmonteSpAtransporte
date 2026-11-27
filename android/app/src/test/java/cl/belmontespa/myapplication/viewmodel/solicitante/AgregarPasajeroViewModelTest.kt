/*
 * Comprueba la validación y el guardado de un pasajero sin duplicar el envío.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.solicitante

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.NuevoPasajero
import cl.belmontespa.myapplication.model.TipoDocumento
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
class AgregarPasajeroViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repos: ReposP1Falsos
    private lateinit var vm: AgregarPasajeroViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        vm = AgregarPasajeroViewModel(aplicacionFalsa(), repos.viajes)
        vm.escribirNombre("Invitado"); vm.elegirTipoDocumento("PASAPORTE"); vm.escribirDocumento("DEMO123")
    }

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun dobleToqueAgregaUnaVezYVuelveAlDetalle() = runTest(dispatcher) {
        // Esta señal permite detener y liberar una respuesta para comprobar qué ocurre durante un envío lento.
        repos.espera = CompletableDeferred()
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        vm.agregar("TR-1051"); vm.agregar("TR-1051"); runCurrent()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(1, repos.enviosPasajero); assertTrue(vm.estado.value.enviando)
        repos.espera!!.complete(Unit); runCurrent()
        assertEquals("TR-1051" to NuevoPasajero(TipoDocumento.PASAPORTE, "DEMO123", "Invitado"), repos.nuevoPasajero)
        assertTrue(vm.estado.value.agregado); assertFalse(vm.estado.value.enviando); assertFalse(vm.estado.value.modificado)
    }

    @Test fun elFalloConservaLosDatosYPermiteReintentar() = runTest(dispatcher) {
        repos.fallo = ErrorApp.Validacion(mapOf("documento" to "Documento inválido."))
        vm.agregar("TR-1051"); runCurrent()
        assertEquals(setOf("documento"), (vm.estado.value.error as ErrorApp.Validacion).errores.keys)
        assertEquals("DEMO123", vm.estado.value.documento); assertTrue(vm.estado.value.modificado)
        assertFalse(vm.estado.value.agregado)
        repos.fallo = null; vm.agregar("TR-1051"); runCurrent()
        assertTrue(vm.estado.value.agregado); assertNull(vm.estado.value.error)
    }
}
