/*
 * Comprueba la entrada a la aplicación y el manejo de credenciales incorrectas.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.auth

import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.MotivoSinPermiso
import cl.belmontespa.myapplication.viewmodel.ReposP1Falsos
import cl.belmontespa.myapplication.viewmodel.aplicacionFalsa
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repos: ReposP1Falsos

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
    }

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun elLoginConservaElErrorGenericoYDistingueLaCuentaPendiente() = runTest(dispatcher) {
        val login = LoginViewModel(aplicacionFalsa(), repos.auth)
        login.cambiarCorreo("cuenta@test.cl"); login.cambiarPassword("Clave12345")
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        repos.fallo = ErrorApp.SesionExpirada; login.iniciarSesion(); runCurrent()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(R.string.error_credenciales, login.estado.value.error)
        repos.fallo = ErrorApp.SinPermiso(MotivoSinPermiso.CUENTA_PENDIENTE); login.iniciarSesion(); runCurrent()
        assertEquals(R.string.error_cuenta_pendiente, login.estado.value.error)
        repos.fallo = null; login.iniciarSesion(); runCurrent()
        assertEquals("", login.estado.value.password)
    }

    @Test fun conCambiosDeOtraCuentaPideConfirmarAntesDeEntrar() = runTest(dispatcher) {
        val login = LoginViewModel(aplicacionFalsa(), repos.auth)
        login.cambiarCorreo("otra@test.cl"); login.cambiarPassword("Clave12345")
        repos.cambiosDeOtraCuenta = true

        login.iniciarSesion(); runCurrent()

        assertTrue(login.estado.value.confirmandoOtraCuenta)
        assertFalse(login.estado.value.enviando)
        assertEquals(0, repos.iniciosDeSesion)

        login.confirmarOtraCuenta(); runCurrent()

        assertFalse(login.estado.value.confirmandoOtraCuenta)
        assertEquals(1, repos.iniciosDeSesion)
        assertEquals("", login.estado.value.password)
    }

    @Test fun cancelarLaConfirmacionNoIniciaSesionYConservaLosDatos() = runTest(dispatcher) {
        val login = LoginViewModel(aplicacionFalsa(), repos.auth)
        login.cambiarCorreo("otra@test.cl"); login.cambiarPassword("Clave12345")
        repos.cambiosDeOtraCuenta = true
        login.iniciarSesion(); runCurrent()

        login.cancelarOtraCuenta(); runCurrent()

        assertFalse(login.estado.value.confirmandoOtraCuenta)
        assertEquals(0, repos.iniciosDeSesion)
        assertEquals("Clave12345", login.estado.value.password)
    }

    @Test fun sinCambiosDeOtraCuentaEntraSinPreguntar() = runTest(dispatcher) {
        val login = LoginViewModel(aplicacionFalsa(), repos.auth)
        login.cambiarCorreo("cuenta@test.cl"); login.cambiarPassword("Clave12345")

        login.iniciarSesion(); runCurrent()

        assertFalse(login.estado.value.confirmandoOtraCuenta)
        assertEquals(1, repos.iniciosDeSesion)
    }

    @Test fun confirmarSinConfirmacionPendienteNoHaceNada() = runTest(dispatcher) {
        val login = LoginViewModel(aplicacionFalsa(), repos.auth)

        login.confirmarOtraCuenta(); runCurrent()

        assertEquals(0, repos.iniciosDeSesion)
    }
}
