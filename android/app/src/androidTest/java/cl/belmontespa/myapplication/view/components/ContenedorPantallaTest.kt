/*
 * Comprueba que los avisos del contenedor común de formularios queden a la vista y que avise cuando
 * un formulario se reinició.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.components

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ContenedorPantallaTest {

    @get:Rule
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun conOnDeslizarArrastrarHaciaAbajoPideActualizarUnaVez() {
        var veces = 0
        compose.setContent {
            BelmonteTheme {
                // El contenido es corto a propósito: el gesto debe funcionar aunque no haya nada que desplazar.
                ContenedorPantalla(
                    titulo = "Detalle", cargando = false, modificado = false, onVolver = null, onDeslizar = { veces++ },
                ) { Text("Contenido corto") }
            }
        }

        compose.onNodeWithTag("pantalla_contenido").performTouchInput { swipeDown() }

        compose.runOnIdle { assertEquals(1, veces) }
    }

    @Test
    fun elAvisoDeEnvioSinRespuestaSeVeAunqueElFormularioEsteDesplazadoHastaElFinal() {
        var error by mutableStateOf<ErrorApp?>(null)
        compose.setContent {
            BelmonteTheme {
                ContenedorPantalla(titulo = "Formulario", cargando = false, modificado = false, onVolver = null, error = error) {
                    repeat(40) { Text("Campo $it") }
                    Text("Final del formulario")
                }
            }
        }
        // La persona está abajo, junto al botón de envío, cuando vence el plazo.
        compose.onNodeWithText("Final del formulario").performScrollTo().assertIsDisplayed()

        compose.runOnIdle { error = ErrorApp.SolicitudSinConfirmar }

        compose.onNodeWithText(textos.getString(R.string.error_solicitud_sin_respuesta)).assertIsDisplayed()
    }

    // Deja la pantalla abajo, junto al botón, que es donde se está al enviar.
    private fun formularioDesplazadoHastaElFinal(error: () -> ErrorApp?, aviso: () -> Int?) {
        compose.setContent {
            BelmonteTheme {
                ContenedorPantalla(
                    titulo = "Formulario", cargando = false, modificado = false, onVolver = null, error = error(), aviso = aviso(),
                ) {
                    repeat(40) { Text("Campo $it") }
                    Text("Final del formulario")
                }
            }
        }
        compose.onNodeWithText("Final del formulario").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cualquierErrorSeVeSinDesplazarAunqueSeHayaEnviadoDesdeAbajo() {
        var error by mutableStateOf<ErrorApp?>(null)
        formularioDesplazadoHastaElFinal({ error }, { null })

        compose.runOnIdle { error = ErrorApp.Inesperado }

        compose.onNodeWithText(textos.getString(R.string.error_inesperado)).assertIsDisplayed()
    }

    @Test
    fun unAvisoTambienSeVeSinDesplazar() {
        var aviso by mutableStateOf<Int?>(null)
        formularioDesplazadoHastaElFinal({ null }, { aviso })

        compose.runOnIdle { aviso = R.string.aviso_guardado }

        compose.onNodeWithText(textos.getString(R.string.aviso_guardado)).assertIsDisplayed()
    }

    private val reiniciado get() = textos.getString(R.string.aviso_formulario_reiniciado)

    // `modificado` imita al ViewModel: no se guarda con la pantalla.
    private fun restaurable(modificado: () -> Boolean): StateRestorationTester {
        val restauracion = StateRestorationTester(compose)
        restauracion.setContent {
            BelmonteTheme {
                ContenedorPantalla(titulo = "Formulario", cargando = false, modificado = modificado(), onVolver = null) {
                    repeat(40) { Text("Campo $it") }
                    Text("Final del formulario")
                }
            }
        }
        return restauracion
    }

    @Test
    fun siAlRestaurarLaPantallaSePerdieronLosCambiosLoAvisaALaVista() {
        // Sin estado observable: perder los datos no debe redibujar la pantalla viva.
        var modificado = true
        val restauracion = restaurable { modificado }
        // La posición también se restaura: el aviso debe verse aunque se estuviera abajo.
        compose.onNodeWithText("Final del formulario").performScrollTo()
        compose.onNodeWithText(reiniciado).assertDoesNotExist()

        // Android cerró la app: la pantalla se reconstruye y el ViewModel llega vacío.
        modificado = false
        restauracion.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(reiniciado).assertIsDisplayed()
    }

    @Test
    fun siLosCambiosSiguenAlRestaurarNoSeAvisa() {
        val restauracion = restaurable { true }

        restauracion.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(reiniciado).assertDoesNotExist()
    }

    @Test
    fun sinCambiosPorEnviarRestaurarNoAvisaNada() {
        val restauracion = restaurable { false }

        restauracion.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(reiniciado).assertDoesNotExist()
    }

    @Test
    fun elAvisoDeReinicioDuraHastaQueSeVuelveAEscribir() {
        var datosPerdidos = false
        var escritoDeNuevo by mutableStateOf(false)
        val restauracion = restaurable { if (datosPerdidos) escritoDeNuevo else true }
        datosPerdidos = true
        restauracion.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(reiniciado).assertExists()

        // Una segunda restauración sin haber escrito lo conserva.
        restauracion.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(reiniciado).assertExists()

        compose.runOnIdle { escritoDeNuevo = true }
        compose.onNodeWithText(reiniciado).assertDoesNotExist()

        compose.runOnIdle { escritoDeNuevo = false }
        compose.onNodeWithText(reiniciado).assertDoesNotExist()
    }
}
