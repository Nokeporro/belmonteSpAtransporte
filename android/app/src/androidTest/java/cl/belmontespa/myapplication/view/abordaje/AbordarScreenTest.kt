/*
 * Comprueba la lectura del QR y el ingreso manual de los datos de abordaje.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.abordaje

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.abordaje.AbordarUiState
import cl.belmontespa.myapplication.viewmodel.abordaje.AvisoAbordar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AbordarScreenTest {

    @get:Rule
    // Esta regla monta una interfaz Compose de prueba sin necesitar el recorrido completo de navegación.
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val llamadas = mutableListOf<String>()

    private fun mostrar(estado: AbordarUiState = AbordarUiState(), pantalla: PantallaDemo = PantallaDemo.ABORDAR) {
        compose.setContent {
            BelmonteTheme {
                AbordarContenido(
                    pantalla = pantalla, estado = estado,
                    onEscanear = { llamadas += "escanear" },
                    onIngresar = { llamadas += "ingresar" },
                    onVolver = { llamadas += "volver" },
                    onPatente = { llamadas += "patente:$it" },
                    onCodigo = { llamadas += "codigo:$it" },
                    onContinuar = { llamadas += "continuar" },
                    onCerrarIngreso = { llamadas += "cerrar" },
                )
            }
        }
    }

    private fun texto(id: Int) = textos.getString(id)

    @Test
    fun ofreceEscanearEIngresarElCodigoSinAbrirElLectorAlEntrar() {
        mostrar()

        compose.onNodeWithTag("pantalla_contenido").assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_indicacion)).assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_escanear)).assertIsEnabled()
        compose.onNodeWithText(texto(R.string.abordaje_ingresar_codigo)).assertIsEnabled()
        compose.onNodeWithTag("pantalla_aviso_abordaje").assertDoesNotExist()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(emptyList<String>(), llamadas)
    }

    @Test
    fun laVarianteEscanearUsaElTituloYLaIndicacionDelLector() {
        mostrar(pantalla = PantallaDemo.ESCANEAR)

        compose.onNodeWithText(texto(R.string.abordaje_lector_indicacion)).assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_indicacion)).assertDoesNotExist()
        compose.onAllNodesWithText(texto(R.string.abordaje_escanear)).assertCountEquals(2)
        assertEquals(emptyList<String>(), llamadas)
    }

    @Test
    fun losBotonesAvisanALaPantalla() {
        mostrar()

        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        compose.onNodeWithText(texto(R.string.abordaje_escanear)).performClick()
        compose.onNodeWithText(texto(R.string.abordaje_ingresar_codigo)).performClick()

        assertEquals(listOf("escanear", "ingresar"), llamadas)
    }

    @Test
    fun unQrAjenoDiceQueNoEsDeUnVehiculoBelmonte() {
        mostrar(AbordarUiState(aviso = AvisoAbordar.QR_AJENO))

        compose.onNodeWithTag("pantalla_aviso_abordaje").assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_qr_ajeno)).assertExists()
    }

    @Test
    fun conElLectorNoDisponibleAvisaYDejaEscanearOIngresarElCodigo() {
        mostrar(AbordarUiState(aviso = AvisoAbordar.LECTOR_NO_DISPONIBLE))

        compose.onNodeWithTag("pantalla_aviso_abordaje").assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_lector_no_disponible)).assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_escanear)).assertIsEnabled()
        compose.onNodeWithText(texto(R.string.abordaje_ingresar_codigo)).assertIsEnabled().performClick()

        assertEquals(listOf("ingresar"), llamadas)
    }

    @Test
    fun elDialogoPideLaPatenteYElCodigoYNoDejaContinuarSinLosDos() {
        mostrar(AbordarUiState(ingresando = true, patente = "KXJR42"))

        compose.onNodeWithText(texto(R.string.campo_patente)).assertExists()
        compose.onNodeWithText(texto(R.string.campo_codigo)).assertExists()
        compose.onNodeWithText(texto(R.string.accion_continuar)).assertIsNotEnabled()
    }

    @Test
    fun conLosDosCamposEscritosSePuedeContinuarOCancelar() {
        mostrar(AbordarUiState(ingresando = true, patente = "KXJR42", codigo = "7F3A9C21B04E58D6"))

        compose.onNodeWithText(texto(R.string.accion_continuar)).assertIsEnabled().performClick()
        compose.onNodeWithText(texto(R.string.accion_cancelar)).performClick()

        assertEquals(listOf("continuar", "cerrar"), llamadas)
    }

    @Test
    fun unIngresoMalFormadoMuestraElErrorBajoLaPatente() {
        mostrar(AbordarUiState(ingresando = true, patente = "KXJR4", codigo = "7F3A", ingresoInvalido = true))

        compose.onNodeWithText(texto(R.string.abordaje_codigo_invalido)).assertExists()
    }

    @Test
    fun sinElDialogoAbiertoNoSeMuestranLosCamposDelIngreso() {
        mostrar()

        compose.onNodeWithText(texto(R.string.campo_patente)).assertDoesNotExist()
        compose.onNodeWithText(texto(R.string.campo_codigo)).assertDoesNotExist()
    }
}
