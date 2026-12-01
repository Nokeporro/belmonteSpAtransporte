/*
 * Comprueba qué ofrece el selector de comuna mientras no tiene las regiones del catálogo.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import org.junit.Rule
import org.junit.Test

class CorreccionDeComunaTest {

    @get:Rule
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val indicador = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private fun mostrarSinRegiones(cargando: Boolean) {
        compose.setContent {
            BelmonteTheme {
                Column {
                    CorreccionDeComuna(regiones = emptyList(), onCorregir = { _, _ -> }, onReintentar = {}, cargando = cargando)
                }
            }
        }
    }

    @Test
    fun mientrasLleganLosCatalogosMuestraUnIndicadorEnVezDeReintentar() {
        mostrarSinRegiones(cargando = true)

        compose.onNode(indicador).assertIsDisplayed()
        compose.onNodeWithText(textos.getString(R.string.accion_reintentar)).assertDoesNotExist()
    }

    @Test
    fun siNoLlegaronOfreceReintentar() {
        mostrarSinRegiones(cargando = false)

        compose.onNodeWithText(textos.getString(R.string.accion_reintentar)).assertIsDisplayed()
        compose.onNode(indicador).assertDoesNotExist()
    }
}
