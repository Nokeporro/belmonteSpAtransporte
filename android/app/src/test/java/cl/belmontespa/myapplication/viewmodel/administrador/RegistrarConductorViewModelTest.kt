/*
 * Comprueba el formulario para crear un conductor.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.administrador

import cl.belmontespa.myapplication.model.ErrorApp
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
class RegistrarConductorViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repos: ReposP1Falsos
    private lateinit var vm: RegistrarConductorViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        vm = RegistrarConductorViewModel(aplicacionFalsa(), repos.flota)
    }

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    private fun formulario() {
        vm.escribirNombre("Ana Conductora"); vm.escribirCorreo("ana@test.cl")
        vm.escribirTelefono("9 5555-0101"); vm.escribirPassword("Clave12345")
    }

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun unaAltaInvalidaNoLlamaAlRepositorioYMuestraErroresPorCampo() = runTest(dispatcher) {
        vm.escribirNombre("A"); vm.escribirCorreo("invalido"); vm.escribirPassword("abcdefgh"); vm.escribirTelefono("123")
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        vm.guardar(); runCurrent()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(
            setOf("nombre", "correo", "telefono", "password"),
            (vm.estado.value.error as ErrorApp.Validacion).errores.keys,
        )
        assertEquals(0, repos.enviosConductor); assertTrue(vm.estado.value.modificado)
    }

    @Test fun bloqueaElDobleEnvioYBorraLaClaveAntesDeNavegarAlDetalle() = runTest(dispatcher) {
        // Esta señal permite detener y liberar una respuesta para comprobar qué ocurre durante un envío lento.
        formulario(); repos.espera = CompletableDeferred()
        vm.guardar(); vm.guardar(); runCurrent()
        assertEquals(1, repos.enviosConductor); assertTrue(vm.estado.value.enviando)
        repos.espera!!.complete(Unit); runCurrent()
        assertEquals(repos.conductor.correo, vm.estado.value.registrado)
        assertEquals("", vm.estado.value.password); assertFalse(vm.estado.value.modificado)
        vm.consumirRegistrado(); assertNull(vm.estado.value.registrado)
    }

    @Test fun unConflictoConservaLosDatosYPermiteCorregirElCorreo() = runTest(dispatcher) {
        formulario(); repos.fallo = ErrorApp.Conflicto("El correo ya está registrado.")
        vm.guardar(); runCurrent()
        assertEquals(repos.fallo, vm.estado.value.error)
        assertEquals("Clave12345", vm.estado.value.password); assertNull(vm.estado.value.registrado)
        vm.escribirCorreo("otra@test.cl"); repos.fallo = null
        vm.guardar(); runCurrent()
        assertEquals("otra@test.cl", repos.cuentaConductor?.correo)
        assertNotNull(vm.estado.value.registrado)
    }

    @Test fun unaClaveDeMasDe72BytesNoSeEnvia() = runTest(dispatcher) {
        formulario(); vm.escribirPassword("é".repeat(36) + "1")
        vm.guardar(); runCurrent()
        assertTrue("password" in (vm.estado.value.error as ErrorApp.Validacion).errores)
        assertEquals(0, repos.enviosConductor)
    }
}
