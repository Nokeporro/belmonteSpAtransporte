/*
 * Comprueba «Buscar lugar» y la corrección de la comuna desde la pantalla, con un buscador simulado.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.solicitante

import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.MainActivity
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.repository.api.BuscadorDeLugares
import cl.belmontespa.myapplication.repository.viaje
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.viewmodel.solicitante.NuevaSolicitudViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NuevaSolicitudBusquedaTest {
    @get:Rule(order = 0) val entorno = EntornoPruebas()
    // Esta regla abre la actividad y permite buscar controles y simular acciones en su interfaz Compose.
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    private val buscador = BuscadorDePrueba()
    private var creada: String? = null

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // Espera aquí a que termine la operación suspendida; así la preparación o la comprobación queda completa.
        runBlocking {
            entorno.sesiones.guardar(
                Sesion("prueba", "crios@andesconsult.cl", Rol.SOLICITANTE, entorno.local.clock.millis() + 3_600_000),
            )
        }
    }

    private fun texto(id: Int) = compose.activity.getString(id)
    private fun campo(id: Int) = compose.onNode(hasText(texto(id)) and hasSetTextAction())
    private fun accion(id: Int) = compose.onNode(hasText(texto(id), substring = true) and hasClickAction())
    private fun opcion(nombre: String) = compose.onNode(hasText(nombre) and hasClickAction())
    private fun esperarTexto(texto: String) =
        // La interfaz se actualiza de forma asíncrona: se espera esta condición antes de seguir tocando la pantalla.
        compose.waitUntil(15_000) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun esperarSinTexto(texto: String) =
        compose.waitUntil(15_000) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isEmpty() }
    private fun busquedaAbierta() = compose.onAllNodesWithTag("buscar_lugar").fetchSemanticsNodes().isNotEmpty()

    private fun abrir() {
        val viewModel = NuevaSolicitudViewModel(compose.activity.application, buscador = buscador)
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                BelmonteTheme {
                    NuevaSolicitudScreen(onNavegar = { _, folio -> creada = folio }, onVolver = {}, viewModel = viewModel)
                }
            }
        }
        esperarTexto(texto(R.string.campo_origen))
    }

    private fun escribirBusqueda(campoDelFormulario: Int, consulta: String) {
        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        accion(campoDelFormulario).performScrollTo().performClick()
        esperarTexto(texto(R.string.buscar_lugar_titulo))
        campo(R.string.buscar_lugar_campo).performTextReplacement(consulta)
    }

    private fun buscarYElegir(campoDelFormulario: Int, consulta: String, direccion: String) {
        escribirBusqueda(campoDelFormulario, consulta)
        accion(R.string.accion_buscar).performClick()
        esperarTexto(direccion)
        compose.onNode(hasText(direccion, substring = true) and hasClickAction()).performScrollTo().performClick()
        compose.waitUntil(15_000) { !busquedaAbierta() }
    }

    private fun agregarPasajero() {
        campo(R.string.campo_nombre).performScrollTo().performTextReplacement("Invitada Prueba")
        campo(R.string.campo_documento).performScrollTo().performTextReplacement("12345678-5")
        accion(R.string.accion_agregar_pasajero).performScrollTo().performClick()
    }

    @Test fun escribirNoConsultaYElResultadoElegidoLlenaElCampo() {
        abrir()
        escribirBusqueda(R.string.campo_origen, "aeropuerto")
        compose.waitForIdle()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(emptyList<String>(), buscador.consultas)

        // La tecla de buscar del teclado hace lo mismo que el botón.
        campo(R.string.buscar_lugar_campo).performImeAction()
        esperarTexto("Pudahuel")
        esperarTexto(texto(R.string.buscar_lugar_atribucion))
        compose.onNode(hasText("Aeropuerto Arturo Merino Benítez", substring = true) and hasClickAction()).performClick()

        compose.waitUntil(15_000) { !busquedaAbierta() }
        esperarTexto("Aeropuerto Arturo Merino Benítez")
        assertEquals(listOf("aeropuerto"), buscador.consultas)
    }

    @Test fun unaBusquedaFallidaYOtraSinResultadosMuestranSuMensajeYNoCambianElCampo() {
        abrir()
        buscador.fallo = ErrorApp.SinConexion
        escribirBusqueda(R.string.campo_origen, "aeropuerto")
        accion(R.string.accion_buscar).performClick()
        esperarTexto(texto(R.string.error_busqueda_lugares))

        buscador.fallo = null
        campo(R.string.buscar_lugar_campo).performTextReplacement("nada")
        accion(R.string.accion_buscar).performClick()
        esperarTexto(texto(R.string.buscar_lugar_sin_resultados))
        esperarSinTexto(texto(R.string.error_busqueda_lugares))

        compose.onNode(hasContentDescription(texto(R.string.accion_volver)) and hasAnyAncestor(hasTestTag("buscar_lugar")))
            .performClick()
        compose.waitUntil(15_000) { !busquedaAbierta() }
        // Los dos campos siguen sin lugar elegido.
        assertEquals(2, compose.onAllNodesWithText(texto(R.string.aviso_busca_lugar)).fetchSemanticsNodes().size)
        assertEquals(listOf("aeropuerto", "nada"), buscador.consultas)
    }

    @Test fun unaComunaFueraDelCatalogoSeCorrigeConElSelectorYLaSolicitudSeCrea() {
        abrir()
        buscarYElegir(R.string.campo_origen, "aeropuerto", "Aeropuerto Arturo Merino Benítez")
        buscarYElegir(R.string.campo_destino, "inventada", "Calle Inventada 99")
        agregarPasajero()
        esperarTexto("Invitada Prueba")

        accion(R.string.accion_enviar_solicitud).performScrollTo().performClick()
        esperarTexto(texto(R.string.aviso_comuna_faltante))

        accion(R.string.campo_region).performScrollTo().performClick()
        opcion("Metropolitana de Santiago").performClick()
        accion(R.string.campo_comuna).performScrollTo().performClick()
        opcion("Las Condes").performScrollTo().performClick()
        esperarSinTexto(texto(R.string.aviso_comuna_faltante))

        accion(R.string.accion_enviar_solicitud).performScrollTo().performClick()
        compose.waitUntil(15_000) { creada != null }
        val viaje = runBlocking { entorno.local.viaje(checkNotNull(creada)) }
        assertEquals("Aeropuerto Arturo Merino Benítez", viaje.origenDireccion)
        assertEquals("Pudahuel", viaje.origenComuna)
        assertEquals("Calle Inventada 99", viaje.destinoDireccion)
        assertEquals("Las Condes", viaje.destinoComuna)
        assertEquals("Metropolitana de Santiago", viaje.destinoRegion)
        assertEquals(-33.4, viaje.destinoLatitud, 0.0)
    }
}

// Responde con lugares fijos; «Comuna Inventada» no está en el catálogo y obliga a corregirla.
private class BuscadorDePrueba : BuscadorDeLugares {
    override val disponible = true
    var fallo: ErrorApp? = null
    val consultas = mutableListOf<String>()

    override suspend fun buscar(texto: String): Resultado<List<Ubicacion>> {
        consultas += texto
        fallo?.let { return Resultado.Fallo(it) }
        val region = "Región Metropolitana de Santiago"
        return Resultado.Exito(
            when (texto) {
                "aeropuerto" -> listOf(Ubicacion("Aeropuerto Arturo Merino Benítez", "Pudahuel", region, -33.393, -70.7858))
                "inventada" -> listOf(Ubicacion("Calle Inventada 99", "Comuna Inventada", region, -33.4, -70.6))
                else -> emptyList()
            },
        )
    }
}
