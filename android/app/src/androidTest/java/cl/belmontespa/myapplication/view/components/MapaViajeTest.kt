package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import org.junit.Rule
import org.junit.Test

// Prueba apertura, cierre y recreación sin descargar mapas ni necesitar una GPU para estos controles.
class MapaViajeTest {
    @get:Rule val compose = createComposeRule()
    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val origen = Ubicacion("Aeropuerto ficticio", "Pudahuel", "Metropolitana", -33.39, -70.79)
    private val destino = Ubicacion("Oficina ficticia", "Las Condes", "Metropolitana", -33.41, -70.57)

    @Test fun abreConLosPuntosDelViajeYCerrarDevuelveAlMismoDetalle() {
        compose.setContent {
            BelmonteTheme {
                VerMapaViaje("TR-1005", origen, destino, mapa = { recorrido, modifier ->
                    Column(modifier.testTag("superficie_de_prueba")) {
                        Text(recorrido.origen.direccion)
                        Text(recorrido.destino.direccion)
                    }
                })
            }
        }
        compose.onNodeWithTag("superficie_de_prueba").assertDoesNotExist()
        compose.onNodeWithTag("ver_mapa_viaje").performClick()
        compose.onNodeWithText(origen.direccion).assertExists()
        compose.onNodeWithText(destino.direccion).assertExists()
        compose.onNodeWithText(textos.getString(R.string.mapa_viaje_titulo, "TR-1005")).assertExists()
        compose.onNodeWithContentDescription(textos.getString(R.string.accion_volver)).performClick()
        compose.onNodeWithTag("mapa_viaje").assertDoesNotExist()
        compose.onNodeWithTag("ver_mapa_viaje").assertIsEnabled()
    }

    @Test fun datosInvalidosDeshabilitanLaAperturaSinInvocarElMotor() {
        compose.setContent {
            BelmonteTheme {
                VerMapaViaje("TR-1005", origen.copy(latitud = Double.NaN), destino, mapa = { _, _ ->
                    error("El mapa no debe abrirse con coordenadas inválidas")
                })
            }
        }
        compose.onNodeWithTag("ver_mapa_viaje").assertIsNotEnabled()
        compose.onNodeWithText(textos.getString(R.string.mapa_coordenadas_invalidas)).assertExists()
        compose.onNodeWithTag("mapa_viaje").assertDoesNotExist()
    }

    @Test fun alCambiarDeViajeCierraElMapaParaNoConservarLasDireccionesAnteriores() {
        val folio = mutableStateOf("TR-1005")
        compose.setContent {
            BelmonteTheme {
                VerMapaViaje(folio.value, origen, destino, mapa = { _, modifier ->
                    Text("Mapa de prueba", modifier)
                })
            }
        }
        compose.onNodeWithTag("ver_mapa_viaje").performClick()
        compose.onNodeWithTag("mapa_viaje").assertExists()
        compose.runOnIdle { folio.value = "TR-1006" }
        compose.onNodeWithTag("mapa_viaje").assertDoesNotExist()
        compose.onNodeWithTag("ver_mapa_viaje").assertIsEnabled()
    }
}
