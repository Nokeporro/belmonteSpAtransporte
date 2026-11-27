/*
 * Comprueba el registro de vehículos y sus códigos de abordaje.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.administrador

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.MainActivity
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.navigation.DestinoPantalla
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.util.Formatos
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class HU17ScreenTest {
    @get:Rule(order = 0) val entorno = EntornoPruebas()
    // Esta regla abre la actividad y permite buscar controles y simular acciones en su interfaz Compose.
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    private val sesiones get() = entorno.sesiones
    private val local get() = entorno.local
    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // Espera aquí a que termine la operación suspendida; así la preparación o la comprobación queda completa.
        runBlocking { sesiones.guardar(Sesion("prueba", "recepcion@belmontespa.cl", Rol.ADMINISTRADOR, System.currentTimeMillis() + 3_600_000)) }
    }
    private fun abrir(escala: Float = 1f) {
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                var ruta by remember { mutableStateOf(PantallaDemo.VEHICULOS to "") }
                // Cambia la escala del texto para comprobar que los campos y botones sigan siendo alcanzables.
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, escala)) {
                    BelmonteTheme {
                        key(ruta) {
                            DestinoPantalla(ruta.first, ruta.second, onNavegar = { p, id -> ruta = p to id },
                                onVolver = { ruta = PantallaDemo.VEHICULOS to "" }, onCerrarSesion = {})
                        }
                    }
                }
            }
        }
        esperarTexto(R.string.t06_registrar_vehiculo)
        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        compose.onNodeWithText(compose.activity.getString(R.string.t06_registrar_vehiculo)).performScrollTo().performClick()
        esperarTexto(R.string.vehiculo_registro_indicacion)
    }
    // La interfaz se actualiza de forma asíncrona: se espera esta condición antes de seguir tocando la pantalla.
    private fun esperarTexto(id: Int) = compose.waitUntil(15_000) {
        compose.onAllNodesWithText(compose.activity.getString(id)).fetchSemanticsNodes().isNotEmpty()
    }
    private fun campo(id: Int) = compose.onNode(hasText(compose.activity.getString(id)) and hasSetTextAction())
    private fun guardar() = compose.onNodeWithText(compose.activity.getString(R.string.accion_guardar)).performScrollTo().performClick()
    @Test fun altaDesdeListaMuestraDetalleConCodigoDeAbordajeYRefrescaLaListaAlVolver() {
        abrir()
        campo(R.string.campo_patente).performTextInput("zx-cv 17")
        campo(R.string.campo_capacidad).performTextInput("20")
        campo(R.string.campo_gps).performTextInput("123456")
        guardar()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("ZXCV17").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("123456").performScrollTo().assertIsDisplayed()
        val movil = runBlocking { local.db.movilDao().obtener("ZXCV17")!! }
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(20, movil.capacidad); assertEquals(123456L, movil.gpsSerial)
        assertTrue(movil.activo); assertEquals("DISPONIBLE", movil.estadoMovil)
        assertTrue(movil.codigoAbordaje.matches(Regex("[0-9A-F]{16}")))
        compose.onNodeWithText(Formatos.codigoAbordaje(movil.codigoAbordaje)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(compose.activity.getString(R.string.accion_volver)).performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("ZXCV17").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("ZXCV17").performScrollTo().assertIsDisplayed()
    }
    @Test fun erroresYPatenteDuplicadaConservanDatosConTextoAl200PorCiento() {
        abrir(2f)
        campo(R.string.campo_patente).performScrollTo().performTextInput("ABC123")
        campo(R.string.campo_capacidad).performScrollTo().performTextInput("21")
        campo(R.string.campo_gps).performScrollTo().performTextInput("0")
        guardar()
        compose.onNodeWithTag("pantalla_error").performScrollTo().assertIsDisplayed()
        campo(R.string.campo_capacidad).performScrollTo().assertTextContains("21")
        assertNull(runBlocking { local.db.movilDao().obtener("ABC123") })
        campo(R.string.campo_patente).performScrollTo().performTextReplacement("kx-jr42")
        campo(R.string.campo_capacidad).performScrollTo().performTextReplacement("1")
        campo(R.string.campo_gps).performScrollTo().performTextClearance()
        val original = runBlocking { local.db.movilDao().obtener("KXJR42") }
        guardar()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("La patente ya está registrada.").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("pantalla_error").performScrollTo().assertIsDisplayed()
        campo(R.string.campo_patente).performScrollTo().assertTextContains("kx-jr42")
        assertEquals(original, runBlocking { local.db.movilDao().obtener("KXJR42") })
        campo(R.string.campo_patente).performScrollTo().performTextReplacement("ZXCV18")
        guardar()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("ZXCV18").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(compose.activity.getString(R.string.vehiculo_sin_gps)).performScrollTo().assertIsDisplayed()
        assertNull(runBlocking { local.db.movilDao().obtener("ZXCV18")!!.gpsSerial })
    }
}
