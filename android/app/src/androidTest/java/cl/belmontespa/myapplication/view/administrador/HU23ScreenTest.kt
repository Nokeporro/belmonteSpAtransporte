/*
 * Comprueba el reemplazo de conductor o vehículo de un viaje ya asignado.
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

class HU23ScreenTest {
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
    private fun abrir(folio: String, escala: Float = 1f) {
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                var ruta by remember { mutableStateOf(PantallaDemo.DETALLE_ADMIN to folio) }
                // Cambia la escala del texto para comprobar que los campos y botones sigan siendo alcanzables.
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, escala)) {
                    BelmonteTheme {
                        key(ruta) {
                            DestinoPantalla(ruta.first, ruta.second, onNavegar = { p, id -> ruta = p to id }, onVolver = { ruta = PantallaDemo.DETALLE_ADMIN to folio }, onCerrarSesion = {})
                        }
                    }
                }
            }
        }
        esperarTexto(compose.activity.getString(R.string.accion_reasignar))
    }
    // La interfaz se actualiza de forma asíncrona: se espera esta condición antes de seguir tocando la pantalla.
    private fun esperarTexto(texto: String) = compose.waitUntil(15_000) { compose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
    // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
    private fun reasignar() = compose.onNodeWithText(compose.activity.getString(R.string.accion_reasignar)).performScrollTo().performClick()
    private fun confirmar() = compose.onNodeWithText(compose.activity.getString(R.string.accion_confirmar_asignacion)).performScrollTo()

    @Test fun reasignaElConductorDesdeElDetalleYElDetalleMuestraAlNuevo() {
        abrir("TR-1042")
        compose.onNodeWithText("Iván Reyes").performScrollTo().assertIsDisplayed()
        reasignar()

        esperarTexto("Paula Muñoz")
        compose.onNodeWithText("Paula Muñoz").performScrollTo().performClick()
        esperarTexto("KXJR42")
        compose.onNodeWithText("KXJR42").performScrollTo().performClick()
        confirmar().assertIsEnabled().performClick()

        esperarTexto(compose.activity.getString(R.string.accion_reasignar))
        compose.onNodeWithText(compose.activity.getString(R.string.accion_confirmar_asignacion)).assertDoesNotExist()
        runBlocking {
            val viaje = local.viaje("TR-1042")
            // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
            assertEquals("ASIGNADO", viaje.estado)
            assertEquals("pmunoz@belmontespa.cl", viaje.correoConductor)
            assertEquals("Paula Muñoz", viaje.nombreConductor)
            assertEquals("KXJR42", viaje.patenteMovil)
            assertEquals(1, local.db.viajePasajeroDao().obtenerDelViaje("TR-1042").count { it.fhAbordaje != null })
        }
    }

    @Test fun elFormularioAlcanzaSusBotonesConTextoAl200PorCiento() {
        abrir("TR-1042", escala = 2f)
        reasignar()

        esperarTexto("Paula Muñoz")
        compose.onNodeWithText("Paula Muñoz").performScrollTo().assertIsDisplayed().performClick()
        esperarTexto("KXJR42")
        compose.onNodeWithText("KXJR42").performScrollTo().assertIsDisplayed().performClick()
        confirmar().assertIsDisplayed().assertIsEnabled()
        runBlocking { assertEquals("ireyes@belmontespa.cl", local.viaje("TR-1042").correoConductor) }
    }
}
