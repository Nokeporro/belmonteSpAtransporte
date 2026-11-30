/*
 * Comprueba el registro de un pago asociado a un viaje.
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
import cl.belmontespa.myapplication.repository.viaje
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class HU19ScreenTest {
    @get:Rule(order = 0) val entorno = EntornoPruebas()
    // Esta regla abre la actividad y permite buscar controles y simular acciones en su interfaz Compose.
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    private val sesiones get() = entorno.sesiones
    private val local get() = entorno.local
    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // Espera aquí a que termine la operación suspendida; así la preparación o la comprobación queda completa.
        runBlocking {
            sesiones.guardar(Sesion("prueba", "recepcion@belmontespa.cl", Rol.ADMINISTRADOR, System.currentTimeMillis() + 3_600_000))
            local.db.viajeDao().guardar(local.viaje("TR-1051").copy(folio = "TR-1919", hashPago = null, estadoPago = null))
        }
    }
    private fun abrir(escala: Float = 1f) {
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                var ruta by remember { mutableStateOf(PantallaDemo.DETALLE_ADMIN to "TR-1919") }
                // Cambia la escala del texto para comprobar que los campos y botones sigan siendo alcanzables.
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, escala)) {
                    BelmonteTheme {
                        key(ruta) {
                            DestinoPantalla(ruta.first, ruta.second, onNavegar = { p, id -> ruta = p to id },
                                onVolver = { ruta = PantallaDemo.DETALLE_ADMIN to "TR-1919" }, onCerrarSesion = {})
                        }
                    }
                }
            }
        }
        // La interfaz se actualiza de forma asíncrona: se espera esta condición antes de seguir tocando la pantalla.
        compose.waitUntil(15_000) { compose.onAllNodes(hasText(texto(R.string.accion_registrar_pago)) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        registrar()
        compose.waitUntil(15_000) { compose.onAllNodes(hasText(texto(R.string.campo_monto)) and hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun texto(id: Int) = compose.activity.getString(id)
    // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
    private fun registrar() = compose.onNode(hasText(texto(R.string.accion_registrar_pago)) and hasClickAction()).performScrollTo().performClick()
    private fun monto() = compose.onNode(hasText(texto(R.string.campo_monto)) and hasSetTextAction())
    private fun elegir(id: Int, opcion: String) {
        compose.onNode(hasText(texto(id)) and hasClickAction()).performScrollTo().performClick()
        compose.onNode(hasText(opcion) and hasClickAction() and hasAnyAncestor(isDialog())).performScrollTo().performClick()
    }
    private fun esperarDetalle() = compose.waitUntil(15_000) {
        compose.onAllNodesWithText(texto(R.string.pago_fecha_pendiente)).fetchSemanticsNodes().isNotEmpty()
    }
    @Test fun registraDesdeElViajeYAbreElDetalleDelPagoPendiente() {
        abrir()
        monto().performTextInput("45001")
        elegir(R.string.campo_banco, "BancoEstado")
        elegir(R.string.campo_medio_pago, "Efectivo")
        elegir(R.string.campo_tipo_recibo, "Factura")
        registrar(); esperarDetalle()
        compose.onNodeWithText("TR-1919").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(texto(R.string.pago_fecha_pendiente)).performScrollTo().assertIsDisplayed()
        runBlocking {
            val pago = local.db.pagoDao().obtenerDelViaje("TR-1919")!!
            // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
            assertEquals(45001, pago.monto); assertEquals("PENDIENTE", pago.estadoPago)
            assertEquals(12, pago.codSbif); assertEquals("EFECTIVO", pago.medioPago); assertEquals("FACTURA", pago.tipoRecibo)
            assertTrue(pago.hash.matches(Regex("[0-9a-f]{32}"))); assertNull(pago.fechaPago)
        }
        compose.onNodeWithContentDescription(texto(R.string.accion_volver)).performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithText(texto(R.string.campo_pago)).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(texto(R.string.accion_registrar_pago)) and hasClickAction()).assertCountEquals(0)
    }
    @Test fun erroresAl200PorCientoConservanElMontoYPermitenCorregir() {
        abrir(2f)
        monto().performScrollTo().performTextInput("0"); registrar()
        compose.onNodeWithTag("pantalla_error").performScrollTo().assertIsDisplayed()
        assertNull(runBlocking { local.db.pagoDao().obtenerDelViaje("TR-1919") })
        monto().performScrollTo().assertTextContains("0")
        elegir(R.string.campo_banco, "BancoEstado")
        monto().performScrollTo().performTextReplacement("1")
        registrar(); esperarDetalle()
        assertEquals(1, runBlocking { local.db.pagoDao().obtenerDelViaje("TR-1919")!!.monto })
    }
}
