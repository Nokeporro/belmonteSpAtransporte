/*
 * Comprueba el ingreso del documento y la confirmación de que el pasajero abordó.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.abordaje

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.CodigoAbordaje
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.TipoDocumento
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.abordaje.ConfirmarAbordajeUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ConfirmarAbordajeScreenTest {

    @get:Rule
    // Esta regla monta una interfaz Compose de prueba sin necesitar el recorrido completo de navegación.
    val compose = createComposeRule()

    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private val llamadas = mutableListOf<String>()
    private val codigo = CodigoAbordaje("KXJR42", "7F3A9C21B04E58D6")

    private fun mostrar(estado: ConfirmarAbordajeUiState) {
        compose.setContent {
            BelmonteTheme {
                ConfirmarAbordajeContenido(
                    estado = estado,
                    onTipo = { llamadas += "tipo:$it" },
                    onDocumento = { llamadas += "documento" },
                    onConfirmar = { llamadas += "confirmar" },
                    onVolver = { llamadas += "volver" },
                )
            }
        }
    }

    private fun texto(id: Int) = textos.getString(id)

    private fun botonConfirmar() = hasText(texto(R.string.abordaje_confirmar)) and hasClickAction()

    @Test
    fun muestraElVehiculoYPideElTipoYElDocumento() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo))

        compose.onNodeWithTag("pantalla_contenido").assertExists()
        compose.onNodeWithText("KXJR42").assertExists()
        compose.onNodeWithText(texto(R.string.tipo_documento_rut)).assertExists()
        compose.onNodeWithText(texto(R.string.tipo_documento_pasaporte)).assertExists()
        compose.onNodeWithText(texto(R.string.campo_documento)).assertExists()
        compose.onNodeWithTag("pantalla_error").assertDoesNotExist()
    }

    @Test
    fun noDejaConfirmarSinDocumento() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo))

        compose.onNode(botonConfirmar()).assertIsNotEnabled()
    }

    @Test
    fun conDocumentoDejaConfirmar() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo, documento = "15.234.567-4"))

        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        compose.onNode(botonConfirmar()).assertIsEnabled().performClick()

        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(listOf("confirmar"), llamadas)
    }

    @Test
    fun elTipoSeCambiaConLosBotonesSegmentados() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo))

        compose.onNodeWithText(texto(R.string.tipo_documento_pasaporte)).performClick()

        assertEquals(listOf("tipo:${TipoDocumento.PASAPORTE}"), llamadas)
    }

    @Test
    fun unDocumentoInvalidoMuestraSuErrorBajoElCampo() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo, documento = "15.234.567-0", documentoInvalido = true))

        compose.onNodeWithText(texto(R.string.abordaje_documento_invalido)).assertExists()
        compose.onNodeWithTag("pantalla_error").assertDoesNotExist()
    }

    @Test
    fun elViajeNoEncontradoUsaElTextoDelAbordajeYConservaElFormulario() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo, documento = "15.234.567-4", error = ErrorApp.NoEncontrado))

        compose.onNodeWithTag("pantalla_error").assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_no_encontrado)).assertExists()
        compose.onNode(botonConfirmar()).assertIsEnabled()
    }

    @Test
    fun sinConexionMuestraSuTextoYSePuedeReintentar() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo, documento = "15.234.567-4", error = ErrorApp.SinConexion))

        compose.onNodeWithTag("pantalla_error").assertExists()
        compose.onNodeWithText(texto(R.string.error_sin_conexion)).assertExists()
        compose.onNode(botonConfirmar()).assertIsEnabled()
    }

    @Test
    fun mientrasSeEnviaNoSePuedeConfirmarDeNuevo() {
        mostrar(ConfirmarAbordajeUiState(codigo = codigo, documento = "15.234.567-4", enviando = true))

        compose.onNode(botonConfirmar()).assertIsNotEnabled()
    }

    @Test
    fun unaRutaSinCodigoValidoNoOfreceElFormulario() {
        mostrar(ConfirmarAbordajeUiState(codigo = null))

        compose.onNodeWithTag("pantalla_error").assertExists()
        compose.onNodeWithText(texto(R.string.abordaje_qr_ajeno)).assertExists()
        compose.onNode(botonConfirmar()).assertDoesNotExist()
        compose.onNodeWithText(texto(R.string.accion_volver)).performClick()

        assertEquals(listOf("volver"), llamadas)
    }

    // Una ventana baja obliga a desplazar, como en un teléfono chico o con letra grande.
    @Test
    fun elErrorSeVeSinDesplazarTrasEnviarDesdeAbajo() {
        var actual by mutableStateOf(ConfirmarAbordajeUiState(codigo = codigo, documento = "15.234.567-4"))
        compose.setContent {
            BelmonteTheme {
                Box(Modifier.size(360.dp, 260.dp)) {
                    ConfirmarAbordajeContenido(estado = actual, onTipo = {}, onDocumento = {}, onConfirmar = {}, onVolver = {})
                }
            }
        }
        compose.onNode(botonConfirmar()).performScrollTo().assertIsDisplayed()
        // La parte de arriba, donde aparece el aviso, quedó fuera de la vista.
        compose.onNodeWithText(codigo.patente).assertIsNotDisplayed()

        compose.runOnIdle { actual = actual.copy(error = ErrorApp.Inesperado) }

        compose.onNodeWithText(textos.getString(R.string.error_inesperado)).assertIsDisplayed()
    }

    @Test
    fun siAlRestaurarSePerdioLoEscritoLoAvisa() {
        var actual = ConfirmarAbordajeUiState(codigo = codigo, documento = "15.234.567-4")
        val restauracion = StateRestorationTester(compose)
        restauracion.setContent {
            BelmonteTheme {
                ConfirmarAbordajeContenido(estado = actual, onTipo = {}, onDocumento = {}, onConfirmar = {}, onVolver = {})
            }
        }
        compose.onNodeWithText(textos.getString(R.string.aviso_formulario_reiniciado)).assertDoesNotExist()

        // Android cerró la app: la pantalla se reconstruye y el ViewModel llega vacío.
        actual = ConfirmarAbordajeUiState(codigo = codigo)
        restauracion.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(textos.getString(R.string.aviso_formulario_reiniciado)).assertIsDisplayed()
    }
}
