/*
 * Comprueba el restablecimiento de la contraseña de otra cuenta por un Administrador.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.auth

import cl.belmontespa.myapplication.R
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RestablecerPasswordViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repos: ReposP1Falsos
    private lateinit var vm: RestablecerPasswordViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        vm = RestablecerPasswordViewModel(aplicacionFalsa(), repos.cuentas)
    }

    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    private fun datos(correo: String = "ana@test.cl", nueva: String = "NuevaClave123", confirmacion: String = nueva) {
        vm.escribirCorreo(correo); vm.escribirPassword(nueva); vm.escribirConfirmacion(confirmacion)
    }

    private fun camposConError() = (vm.estado.value.error as ErrorApp.Validacion).errores.keys

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun losDatosInvalidosNoSeEnvian() = runTest(dispatcher) {
        for (correo in listOf("", "no-es-correo", "a b@test.cl", "a".repeat(145) + "@test.cl")) {
            // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
            datos(correo = correo); vm.restablecer(); runCurrent()
            // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
            assertEquals(setOf("correo"), camposConError())
        }
        datos(nueva = "soloLetras", confirmacion = "distinta"); vm.restablecer(); runCurrent()
        assertEquals(setOf("password", "confirmacion"), camposConError())
        datos(nueva = "á".repeat(36) + "1"); vm.restablecer(); runCurrent()
        assertEquals(setOf("password"), camposConError())
        assertEquals(0, repos.restablecimientos)
    }

    @Test fun enviaUnaVezConElCorreoNormalizadoYAlTerminarBorraLasClaves() = runTest(dispatcher) {
        datos(correo = "  ANA@Test.CL  ")
        // Esta señal permite detener y liberar una respuesta para comprobar qué ocurre durante un envío lento.
        repos.espera = CompletableDeferred()
        vm.restablecer(); vm.restablecer(); runCurrent()
        assertEquals(1, repos.restablecimientos)
        assertEquals("ana@test.cl" to "NuevaClave123", repos.restablecida)
        assertTrue(vm.estado.value.enviando); assertNull(vm.estado.value.aviso)

        repos.espera!!.complete(Unit); runCurrent()

        assertEquals("", vm.estado.value.password); assertEquals("", vm.estado.value.confirmacion)
        assertEquals(R.string.restablecer_listo, vm.estado.value.aviso)
        assertFalse(vm.estado.value.enviando); assertFalse(vm.estado.value.modificado)
    }

    @Test fun volverAEscribirQuitaElAvisoAnterior() = runTest(dispatcher) {
        datos(); vm.restablecer(); runCurrent()
        assertEquals(R.string.restablecer_listo, vm.estado.value.aviso)
        vm.escribirCorreo("beto@test.cl")
        assertNull(vm.estado.value.aviso); assertTrue(vm.estado.value.modificado)
    }

    @Test fun unaCuentaQueNoEsDeSolicitanteNiDeAdministradorSeAvisaEnElCorreo() = runTest(dispatcher) {
        datos(correo = "conductor@test.cl")
        repos.fallo = ErrorApp.NoEncontrado; vm.restablecer(); runCurrent()
        assertEquals(setOf("correo"), camposConError())
        assertNull(vm.estado.value.aviso); assertEquals("NuevaClave123", vm.estado.value.password)
    }

    @Test fun sinConexionConservaElFormularioYPermiteReintentar() = runTest(dispatcher) {
        datos()
        repos.fallo = ErrorApp.SinConexion; vm.restablecer(); runCurrent()
        assertEquals(repos.fallo, vm.estado.value.error)
        assertEquals("NuevaClave123", vm.estado.value.password); assertNull(vm.estado.value.aviso)
        assertFalse(vm.estado.value.enviando); assertTrue(vm.estado.value.modificado)
        repos.fallo = null; vm.restablecer(); runCurrent()
        assertEquals(R.string.restablecer_listo, vm.estado.value.aviso)
    }
}
