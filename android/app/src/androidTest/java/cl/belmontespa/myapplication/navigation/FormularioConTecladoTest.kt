/*
 * Comprueba en la app completa que, con el teclado abierto, cada formulario ocupa todo el espacio hasta el
 * teclado. Las pruebas de una sola pantalla no pasan por el Scaffold de la navegación y no lo detectan.
 * Se ejecuta en un teléfono o emulador: necesita el teclado en pantalla.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.navigation

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.MainActivity
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.CodigoAbordaje
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource

class FormularioConTecladoTest {
    @get:Rule(order = 0) val teclado = TecladoEnPantalla()
    @get:Rule(order = 1) val entorno = EntornoPruebas()
    // Esta regla abre la actividad y permite buscar controles y simular acciones en su interfaz Compose.
    @get:Rule(order = 2) val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var navegacion: NavHostController

    // Hay un caso por cada formulario que descuenta el teclado por su cuenta.
    @Test fun restablecerContrasenaOcupaHastaElTeclado() {
        abrir(Destino(PantallaDemo.RESTABLECER), Rol.ADMINISTRADOR)
        comprobarConTeclado(R.string.campo_correo_cuenta, R.string.accion_restablecer_password)
    }

    @Test fun cancelarViajeOcupaHastaElTeclado() {
        abrir(Destino(PantallaDemo.CANCELAR_VIAJE, "TR-1053"), Rol.ADMINISTRADOR)
        comprobarConTeclado(R.string.campo_motivo, R.string.accion_confirmar)
    }

    @Test fun confirmarAbordajeOcupaHastaElTeclado() {
        abrir(Destino(PantallaDemo.CONFIRMAR_ABORDAJE, CodigoAbordaje("KXJR42", "7F3A9C21B04E58D6").paraRuta()), null)
        comprobarConTeclado(R.string.campo_documento, R.string.abordaje_confirmar)
    }

    // Monta la app completa, espera el inicio que corresponde a la sesión y navega al formulario.
    private fun abrir(destino: Destino, rol: Rol?) {
        runBlocking {
            if (rol == null) {
                entorno.sesiones.borrar()
            } else {
                entorno.sesiones.guardar(Sesion("prueba", "recepcion@belmontespa.cl", rol, Long.MAX_VALUE))
            }
        }
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                BelmonteTheme {
                    val estado by entorno.sesiones.estado.collectAsStateWithLifecycle(null)
                    navegacion = rememberNavController()
                    BelmonteApp(estado, onCerrarSesion = {}, navController = navegacion)
                }
            }
        }
        val inicio = texto(if (rol == null) R.string.login_iniciar_sesion else R.string.nav_perfil)
        // La interfaz se actualiza de forma asíncrona: se espera esta condición antes de seguir tocando la pantalla.
        compose.waitUntil(15_000) { compose.onAllNodesWithText(inicio).fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { navegacion.navigate(destino.ruta()) }
    }

    private fun comprobarConTeclado(@StringRes campo: Int, @StringRes boton: Int) {
        val entrada = hasText(texto(campo)) and hasSetTextAction()
        compose.waitUntil(15_000) { compose.onAllNodes(entrada).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(entrada).performScrollTo().performClick()
        compose.waitUntil(15_000) { altoDelTeclado() > 0 }
        // El teclado entra con una animación: se mide cuando el formulario deja de cambiar de tamaño.
        val finDelFormulario = esperarEstable {
            compose.onNodeWithTag("pantalla_contenido").fetchSemanticsNode().boundsInWindow.bottom
        }
        val alto = altoDelTeclado()
        val bordeDelTeclado = (compose.activity.window.decorView.height - alto).toFloat()

        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(
            "El formulario debe terminar donde empieza el teclado (alto del teclado: $alto px)",
            bordeDelTeclado, finDelFormulario, 2f,
        )
        val accion = compose.onNode(hasText(texto(boton)) and hasClickAction())
        accion.performScrollTo().assertIsDisplayed()
        assertTrue(accion.fetchSemanticsNode().boundsInWindow.bottom <= bordeDelTeclado + 2f)
    }

    private fun altoDelTeclado(): Int = compose.runOnUiThread {
        ViewCompat.getRootWindowInsets(compose.activity.window.decorView)
            ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
    }

    private fun esperarEstable(medir: () -> Float): Float {
        var anterior = Float.NaN
        compose.waitUntil(15_000) {
            SystemClock.sleep(300)
            val actual = medir()
            val estable = actual == anterior
            anterior = actual
            estable
        }
        return anterior
    }

    private fun texto(@StringRes id: Int) = compose.activity.getString(id)
}

// Muestra el teclado en pantalla aunque el emulador declare uno físico, y restaura el ajuste al terminar.
class TecladoEnPantalla : ExternalResource() {
    private var anterior = ""

    override fun before() {
        anterior = ejecutar("settings get secure $AJUSTE").trim()
        ejecutar("settings put secure $AJUSTE 1")
    }

    override fun after() {
        ejecutar(if (anterior == "null") "settings delete secure $AJUSTE" else "settings put secure $AJUSTE $anterior")
    }

    // Leer toda la salida garantiza que la orden ya terminó antes de continuar.
    private fun ejecutar(orden: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(orden),
        ).bufferedReader().use { it.readText() }

    private companion object {
        const val AJUSTE = "show_ime_with_hard_keyboard"
    }
}
