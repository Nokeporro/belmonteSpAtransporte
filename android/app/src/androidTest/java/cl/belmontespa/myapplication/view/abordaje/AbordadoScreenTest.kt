/*
 * Comprueba la confirmación visible después de registrar un abordaje.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.abordaje

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AbordadoScreenTest {

    @get:Rule
    // Esta regla monta una interfaz Compose de prueba sin necesitar el recorrido completo de navegación.
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val llamadas = mutableListOf<String>()

    private fun mostrar(hora: LocalDateTime?) {
        compose.setContent {
            BelmonteTheme {
                AbordadoContenido(hora, onVolverAlInicio = { llamadas += "inicio" }, onVolver = { llamadas += "volver" })
            }
        }
    }

    @Test
    fun diceLaHoraDelAbordajeYDespideAlPasajero() {
        mostrar(LocalDateTime.of(2026, 10, 28, 14, 5, 9))

        compose.onNodeWithTag("pantalla_contenido").assertExists()
        compose.onNodeWithText(textos.getString(R.string.abordaje_registrado, "14:05")).assertExists()
    }

    @Test
    fun volverAlInicioAvisaALaPantalla() {
        mostrar(LocalDateTime.of(2026, 10, 28, 14, 5))

        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        compose.onNodeWithText(textos.getString(R.string.abordaje_volver_inicio)).performClick()

        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(listOf("inicio"), llamadas)
    }

    @Test
    fun unaHoraIlegibleNoInventaUnAbordaje() {
        mostrar(null)

        compose.onNodeWithText(textos.getString(R.string.abordaje_no_encontrado)).assertExists()
        compose.onNodeWithText(textos.getString(R.string.abordaje_volver_inicio)).assertExists()
    }
}
