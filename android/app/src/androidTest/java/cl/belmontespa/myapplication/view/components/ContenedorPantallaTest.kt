/*
 * Comprueba que los avisos del contenedor común de formularios queden a la vista.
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
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import org.junit.Rule
import org.junit.Test

class ContenedorPantallaTest {

    @get:Rule
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext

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
}
