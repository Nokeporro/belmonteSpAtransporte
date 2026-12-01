/*
 * Comprueba el restablecimiento de contraseñas por un Administrador y el cambio de la contraseña propia.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.view.auth

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.MainActivity
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.navigation.DestinoPantalla
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.repository.AuthRepository
import cl.belmontespa.myapplication.repository.usuario
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.util.Hashes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class HU22ScreenTest {
    @get:Rule(order = 0) val entorno = EntornoPruebas()
    // Esta regla abre la actividad y permite buscar controles y simular acciones en su interfaz Compose.
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    private val sesiones get() = entorno.sesiones
    private val local get() = entorno.local
    private val correo = "recepcion@belmontespa.cl"
    private fun texto(id: Int) = compose.activity.getString(id)
    private fun campo(id: Int) = compose.onNode(hasText(texto(id)) and hasSetTextAction())
    private fun accion(id: Int) = compose.onNode(hasText(texto(id)) and hasClickAction())
    // La interfaz se actualiza de forma asíncrona: se espera esta condición antes de seguir tocando la pantalla.
    private fun esperar(id: Int) = compose.waitUntil(15_000) { compose.onAllNodesWithText(texto(id)).fetchSemanticsNodes().isNotEmpty() }
    private fun esperarMensaje(mensaje: String) = compose.waitUntil(15_000) {
        compose.onAllNodesWithText(mensaje, substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    private fun vacio() = SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(""))

    // Abre una sola pantalla como Administrador, con el texto a la escala pedida.
    private fun abrir(pantalla: PantallaDemo, escala: Float = 2f) {
        // Espera aquí a que termine la operación suspendida; así la preparación o la comprobación queda completa.
        runBlocking { sesiones.guardar(Sesion("prueba", correo, Rol.ADMINISTRADOR, local.clock.millis() + 3_600_000)) }
        compose.activity.runOnUiThread { compose.activity.setContent { BelmonteTheme {
            // Cambia la escala del texto para comprobar que los campos y botones sigan siendo alcanzables.
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, escala)) {
                DestinoPantalla(pantalla, onNavegar = { _, _ -> }, onVolver = {}, onCerrarSesion = {})
            }
        } } }
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("pantalla_contenido").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun restablecer(destino: String, nueva: String = "NuevaClave123") {
        campo(R.string.campo_correo_cuenta).performScrollTo().performTextReplacement(destino)
        campo(R.string.campo_password_nueva).performScrollTo().performTextReplacement(nueva)
        campo(R.string.campo_confirmacion).performScrollTo().performTextReplacement(nueva)
        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        accion(R.string.accion_restablecer_password).performScrollTo().performClick()
    }

    @Test fun elAdministradorRestableceLaClaveDeUnSolicitanteAl200PorCientoYVeElAvisoSinDesplazarse() {
        val destino = "crios@andesconsult.cl"
        runBlocking { local.db.usuarioDao().guardar(local.usuario(destino).copy(passwordSha256 = Hashes.password("Anterior1234"))) }
        abrir(PantallaDemo.RESTABLECER)

        restablecer(destino)

        esperar(R.string.restablecer_listo)
        // El aviso pide enviar la clave: tiene que quedar a la vista, sin que haya que buscarlo. La ventana puede
        // seguir ajustándose cuando aparece, así que se espera un momento sin desplazar nada.
        compose.waitUntil(5_000) {
            runCatching { compose.onNodeWithText(texto(R.string.restablecer_listo)).assertIsDisplayed() }.isSuccess
        }
        campo(R.string.campo_password_nueva).assert(vacio())
        campo(R.string.campo_confirmacion).assert(vacio())
        compose.onAllNodesWithText("NuevaClave123", substring = true).assertCountEquals(0)
        runBlocking {
            assertEquals(Hashes.password("NuevaClave123"), local.usuario(destino).passwordSha256)
            assertEquals(correo, (sesiones.estado.first() as EstadoSesion.Autenticada).sesion.correo)
            val auth = AuthRepository(local)
            // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
            assertTrue(auth.iniciarSesion(destino, "Anterior1234") is Resultado.Fallo)
            assertTrue((auth.iniciarSesion(destino, "NuevaClave123") as Resultado.Exito).valor is EstadoSesion.Autenticada)
        }
    }

    @Test fun losCorreosQueNoSePuedenRestablecerSeExplicanJuntoAlCampoSinCambiarCuentas() {
        val conductor = runBlocking { local.usuario("ireyes@belmontespa.cl") }
        val propia = runBlocking { local.usuario(correo) }
        abrir(PantallaDemo.RESTABLECER)

        restablecer("invalido")
        esperarMensaje("Ingresa un correo válido.")
        restablecer(conductor.correo)
        esperarMensaje("No hay un Solicitante ni un Administrador con ese correo.")
        restablecer(correo)
        esperarMensaje("Para tu cuenta usa «Cambiar contraseña» en tu Perfil.")

        compose.onAllNodesWithText(texto(R.string.restablecer_listo)).assertCountEquals(0)
        runBlocking {
            assertEquals(conductor, local.usuario(conductor.correo))
            assertEquals(propia, local.usuario(correo))
        }
    }

    @Test fun recuperarContrasenaEnElLoginSoloIndicaPedirUnaNuevaAUnAdministrador() {
        runBlocking { sesiones.borrar() }
        compose.activity.runOnUiThread { compose.activity.setContent { BelmonteTheme {
            DestinoPantalla(PantallaDemo.LOGIN, onNavegar = { _, _ -> }, onVolver = {}, onCerrarSesion = {})
        } } }
        esperar(R.string.login_recuperar_password)
        compose.onAllNodesWithText(texto(R.string.aviso_pedir_password_admin)).assertCountEquals(0)
        accion(R.string.login_recuperar_password).performScrollTo().performClick()
        esperar(R.string.aviso_pedir_password_admin)
    }

    @Test fun cambiarLaClavePropiaAl200PorCientoExigeLaActualYConservaLosCamposSiNoCoincide() {
        runBlocking { local.db.usuarioDao().guardar(local.usuario(correo).copy(passwordSha256 = Hashes.password("Normal1234"))) }
        abrir(PantallaDemo.CAMBIAR_PASSWORD)
        accion(R.string.accion_guardar).performScrollTo().performClick()
        compose.onNodeWithTag("pantalla_error").performScrollTo().assertIsDisplayed()

        campo(R.string.campo_password_actual).performScrollTo().performTextInput("Incorrecta123")
        campo(R.string.campo_password_nueva).performScrollTo().performTextInput("NuevaClave123")
        campo(R.string.campo_confirmacion).performScrollTo().performTextInput("NuevaClave123")
        accion(R.string.accion_guardar).performScrollTo().performClick()
        esperarMensaje("No coincide.")
        campo(R.string.campo_password_nueva).assertTextContains("NuevaClave123")
        assertEquals(Hashes.password("Normal1234"), runBlocking { local.usuario(correo).passwordSha256 })

        campo(R.string.campo_password_actual).performScrollTo().performTextReplacement("Normal1234")
        accion(R.string.accion_guardar).performScrollTo().performClick()
        esperar(R.string.aviso_password_guardada)
        assertEquals(Hashes.password("NuevaClave123"), runBlocking { local.usuario(correo).passwordSha256 })
        assertTrue(runBlocking { sesiones.estado.first() } is EstadoSesion.Autenticada)
    }
}
