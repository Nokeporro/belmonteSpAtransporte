/*
 * Comprueba que los diálogos de pantalla completa pinten de un color legible los iconos de la barra de
 * estado y de la de navegación. Cada diálogo es otra ventana y no hereda el de la actividad: con el
 * tema claro salían blancos sobre fondo blanco.
 * Se fuerza el tema en cada caso para no depender del modo del emulador.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.components

import android.view.Window
import androidx.compose.material3.Text
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.solicitante.BusquedaDeLugar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BarrasDelSistemaTest {

    @get:Rule
    val compose = createComposeRule()

    private val lugar = Ubicacion("Av. Providencia 1234", "Providencia", "Metropolitana de Santiago", -33.4261, -70.611)

    // La ventana propia del diálogo que contiene el elemento con esa etiqueta.
    private fun SemanticsNodeInteraction.ventanaDelDialogo(): Window {
        val vista = (fetchSemanticsNode().root as ViewRootForTest).view
        return checkNotNull((vista.parent as? DialogWindowProvider)?.window) { "El elemento no está dentro de un diálogo" }
    }

    private fun Window.iconosOscurosEnLaBarraDeEstado() =
        WindowCompat.getInsetsController(this, decorView).isAppearanceLightStatusBars

    private fun Window.iconosOscurosEnLaBarraDeNavegacion() =
        WindowCompat.getInsetsController(this, decorView).isAppearanceLightNavigationBars

    private fun assertIconos(etiqueta: String, oscuro: Boolean) {
        val ventana = compose.onNodeWithTag(etiqueta).ventanaDelDialogo()
        // Tema claro, superficie clara: los iconos deben ser oscuros. Con el tema oscuro, al revés.
        assertEquals("barra de estado, tema oscuro=$oscuro", !oscuro, ventana.iconosOscurosEnLaBarraDeEstado())
        assertEquals("barra de navegación, tema oscuro=$oscuro", !oscuro, ventana.iconosOscurosEnLaBarraDeNavegacion())
    }

    private fun abrirElMapa(oscuro: Boolean) {
        compose.setContent {
            BelmonteTheme(oscuro = oscuro) {
                VerMapaViaje("TR-1005", lugar, lugar, mapa = { _, modifier -> Text("Mapa de prueba", modifier) })
            }
        }
        compose.onNodeWithTag("ver_mapa_viaje").performClick()
    }

    private fun abrirLaBusqueda(oscuro: Boolean) {
        compose.setContent {
            BelmonteTheme(oscuro = oscuro) {
                BuscarLugar(BusquedaDeLugar(esOrigen = true), onTexto = {}, onBuscar = {}, onElegir = {}, onCerrar = {})
            }
        }
    }

    @Test
    fun elMapaConTemaClaroUsaIconosOscuros() {
        abrirElMapa(oscuro = false)

        assertIconos("mapa_viaje", oscuro = false)
    }

    @Test
    fun elMapaConTemaOscuroUsaIconosClaros() {
        abrirElMapa(oscuro = true)

        assertIconos("mapa_viaje", oscuro = true)
    }

    @Test
    fun laBusquedaDeLugarConTemaClaroUsaIconosOscuros() {
        abrirLaBusqueda(oscuro = false)

        assertIconos("buscar_lugar", oscuro = false)
    }

    @Test
    fun laBusquedaDeLugarConTemaOscuroUsaIconosClaros() {
        abrirLaBusqueda(oscuro = true)

        assertIconos("buscar_lugar", oscuro = true)
    }
}
