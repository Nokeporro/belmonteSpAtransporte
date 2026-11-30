package cl.belmontespa.myapplication.view.components

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

// Comprobación explícita del motor nativo y OpenFreeMap. Se habilita con -e mapaReal true.
// Las pruebas habituales del componente no dependen de Internet ni de una GPU.
class MapaRealTest {
    @get:Rule val compose = createComposeRule()
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val textos = instrumentacion.targetContext
    private val origen = Ubicacion("Aeropuerto A. Merino Benítez", "Pudahuel", "Metropolitana de Santiago", -33.392975, -70.785803)
    private val destino = Ubicacion("Av. Apoquindo 5400", "Las Condes", "Metropolitana de Santiago", -33.41152, -70.575384)

    @Test fun cargaElMotorConsultaLosLugaresYCierraYReabreSinPerderElDetalle() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("mapaReal") == "true")
        compose.setContent { BelmonteTheme { VerMapaViaje("TR-1005", origen, destino) } }
        abrirYEsperar()
        listOf(R.string.campo_origen to origen, R.string.campo_destino to destino).forEach { (etiqueta, lugar) ->
            compose.onNodeWithText(textos.getString(R.string.mapa_direccion, textos.getString(etiqueta), lugar.direccion)).performScrollTo().performClick()
            compose.onNodeWithText(textos.getString(R.string.mapa_punto_detalle, lugar.direccion, lugar.comuna, lugar.region)).assertExists()
            compose.onNodeWithText(textos.getString(R.string.accion_cerrar_mapa_punto)).performClick()
        }
        compose.onNodeWithText(textos.getString(R.string.mapa_centrar)).performClick()
        compose.waitForIdle()
        // La captura permite revisar el encuadre, los marcadores y la atribución con el motor real.
        val captura = instrumentacion.uiAutomation.takeScreenshot()
        if (captura != null) {
            File(textos.getExternalFilesDir(null), "mapa-viaje.png").outputStream().use {
                captura.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            captura.recycle()
        }
        cerrar()
        repeat(3) {
            abrirYEsperar()
            cerrar()
        }
    }

    private fun abrirYEsperar() {
        compose.onNodeWithTag("ver_mapa_viaje").performClick()
        compose.waitUntil(60_000) {
            compose.onAllNodesWithTag("mapa_listo").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("mapa_error").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("mapa_error").assertDoesNotExist()
        compose.onNodeWithTag("mapa_listo").assertExists()
    }

    private fun cerrar() {
        compose.onNodeWithContentDescription(textos.getString(R.string.accion_volver)).performClick()
        compose.onNodeWithTag("mapa_viaje").assertDoesNotExist()
        compose.onNodeWithTag("ver_mapa_viaje").assertIsEnabled()
    }
}
