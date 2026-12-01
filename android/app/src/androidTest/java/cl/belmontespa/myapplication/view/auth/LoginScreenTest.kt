/*
 * Comprueba la entrada a la aplicación y el manejo de credenciales incorrectas.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.auth.LoginUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LoginScreenTest {

    @get:Rule
    // Esta regla monta una interfaz Compose de prueba sin necesitar el recorrido completo de navegación.
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext

    private fun mostrar(estado: LoginUiState, llamadas: MutableList<String> = mutableListOf()) {
        compose.setContent {
            BelmonteTheme {
                LoginContenido(
                    estado = estado, modoDemo = false,
                    onCorreo = {}, onPassword = {}, onIniciarSesion = {}, onCrearCuenta = {}, onAbordarViaje = {},
                    onConfirmarOtraCuenta = { llamadas += "continuar" },
                    onCancelarOtraCuenta = { llamadas += "cancelar" },
                )
            }
        }
    }

    @Test
    fun conCambiosDeOtraCuentaPideConfirmarYPermiteContinuar() {
        val llamadas = mutableListOf<String>()
        mostrar(LoginUiState(correo = "otra@belmontespa.cl", confirmandoOtraCuenta = true), llamadas)

        compose.onNodeWithText(textos.getString(R.string.aviso_pendientes_otra_cuenta)).assertExists()
        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        compose.onNodeWithText(textos.getString(R.string.accion_continuar)).performClick()

        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(listOf("continuar"), llamadas)
    }

    @Test
    fun cancelarLaConfirmacionAvisaAlViewModel() {
        val llamadas = mutableListOf<String>()
        mostrar(LoginUiState(correo = "otra@belmontespa.cl", confirmandoOtraCuenta = true), llamadas)

        compose.onNodeWithText(textos.getString(R.string.accion_cancelar)).performClick()

        assertEquals(listOf("cancelar"), llamadas)
    }

    @Test
    fun sinConfirmacionPendienteNoHayDialogo() {
        mostrar(LoginUiState(correo = "otra@belmontespa.cl"))

        compose.onNodeWithText(textos.getString(R.string.aviso_pendientes_otra_cuenta)).assertDoesNotExist()
    }

    @Test
    fun siAlRestaurarSePerdioLoEscritoLoAvisa() {
        var actual = LoginUiState(correo = "persona@ejemplo.cl", password = "Clave12345")
        val restauracion = StateRestorationTester(compose)
        restauracion.setContent {
            BelmonteTheme {
                LoginContenido(
                    estado = actual, modoDemo = false,
                    onCorreo = {}, onPassword = {}, onIniciarSesion = {}, onCrearCuenta = {}, onAbordarViaje = {},
                )
            }
        }
        compose.onNodeWithText(textos.getString(R.string.aviso_formulario_reiniciado)).assertDoesNotExist()

        // Android cerró la app: la pantalla se reconstruye y el ViewModel llega vacío.
        actual = LoginUiState()
        restauracion.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(textos.getString(R.string.aviso_formulario_reiniciado)).assertIsDisplayed()
    }
}
