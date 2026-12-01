/*
 * Comprueba que las etiquetas de la barra inferior de cada rol se lean enteras con el texto al 200 %,
 * en un teléfono angosto (360 dp). Cada etiqueta es una sola palabra: si no cabe, el texto se parte a
 * mitad de palabra.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BarraInferiorRolTest {

    @get:Rule
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext

    private fun mostrar(rol: Rol) {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                BelmonteTheme {
                    Box(Modifier.width(360.dp)) {
                        BarraInferiorRol(items = itemsBarra(rol), destinoActual = null, onElegir = {})
                    }
                }
            }
        }
    }

    // Cuenta las líneas que ocupa cada etiqueta de la barra, ya dibujada.
    private fun assertUnaLineaPorEtiqueta(rol: Rol) {
        mostrar(rol)
        itemsBarra(rol).forEach { item ->
            val etiqueta = textos.getString(item.etiqueta)
            val dibujos = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(etiqueta, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { pedir -> pedir(dibujos) }
            assertEquals("«$etiqueta» al 200 %", 1, dibujos.single().lineCount)
        }
    }

    @Test
    fun lasCuatroSeccionesDelAdministradorSeLeenEnterasAlDoscientosPorCiento() = assertUnaLineaPorEtiqueta(Rol.ADMINISTRADOR)

    @Test
    fun lasSeccionesDelSolicitanteSeLeenEnterasAlDoscientosPorCiento() = assertUnaLineaPorEtiqueta(Rol.SOLICITANTE)

    @Test
    fun lasSeccionesDelConductorSeLeenEnterasAlDoscientosPorCiento() = assertUnaLineaPorEtiqueta(Rol.CONDUCTOR)
}
