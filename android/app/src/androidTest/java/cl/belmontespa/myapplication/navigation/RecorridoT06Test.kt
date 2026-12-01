/*
 * Comprueba el recorrido de las pantallas de ejemplo y su uso con texto ampliado.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.navigation

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import cl.belmontespa.myapplication.EntornoPruebas
import cl.belmontespa.myapplication.MainActivity
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.database.DatosDemo
import cl.belmontespa.myapplication.model.CodigoAbordaje
import cl.belmontespa.myapplication.model.EstadoSolicitante
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.RegistroSolicitante
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.repository.AuthRepository
import cl.belmontespa.myapplication.repository.OperacionesViajeLocal
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.view.auth.LoginContenido
import cl.belmontespa.myapplication.view.components.PantallaCargando
import cl.belmontespa.myapplication.viewmodel.auth.LoginUiState
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RecorridoT06Test {
    @get:Rule(order = 0) val entorno = EntornoPruebas()
    // Esta regla abre la actividad y permite buscar controles y simular acciones en su interfaz Compose.
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    private val sesiones get() = entorno.sesiones
    private val local get() = entorno.local
    private val operaciones by lazy { OperacionesViajeLocal(local) }
    private val authLocal by lazy { AuthRepository(local) }
    private val viajes by lazy { ViajeRepository(local) }

    @Test fun las45VariantesCarganConDatosDemoSinErrores() {
        var seleccion by mutableStateOf(PantallaDemo.REGISTRO to "")
        // Espera aquí a que termine la operación suspendida; así la preparación o la comprobación queda completa.
        val pagos = runBlocking { local.db.pagoDao().observarTodos().first() }
        runBlocking {
            sesiones.guardar(sesion(Rol.SOLICITANTE))
            // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
            assertTrue(operaciones.cancelar("TR-1051", null, null) is Resultado.Exito)
        }
        val horaAbordaje = runBlocking { local.db.viajePasajeroDao().obtenerDelViaje("TR-1042").first { it.fhAbordaje != null }.fhAbordaje!! }
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                BelmonteTheme {
                    val (pantalla, id) = seleccion
                    when (pantalla) {
                        PantallaDemo.INICIO -> PantallaCargando(texto = compose.activity.getString(R.string.inicio_comprobando_sesion))
                        PantallaDemo.LOGIN, PantallaDemo.LOGIN_DEMO -> LoginContenido(LoginUiState(), pantalla == PantallaDemo.LOGIN_DEMO, {}, {}, {}, {}, {})
                        else -> DestinoPantalla(pantalla, id, { _, _ -> }, {}, {})
                    }
                }
            }
        }
        var recorridas = 0
        for (pantalla in PantallaDemo.entries) {
            val rol = pantalla.rol ?: if (pantalla in listOf(PantallaDemo.DETALLE_PAGO, PantallaDemo.NOTIFICACION, PantallaDemo.CAMBIAR_PASSWORD, PantallaDemo.CAMBIO_OBLIGATORIO)) Rol.ADMINISTRADOR else null
            runBlocking {
                if (pantalla == PantallaDemo.CAMBIO_OBLIGATORIO) sesiones.guardarTemporal(sesion(Rol.ADMINISTRADOR))
                else if (rol != null) sesiones.guardar(sesion(rol)) else sesiones.borrar()
            }
            val id = when(pantalla) {
                PantallaDemo.DETALLE_CONDUCTOR -> "ireyes@belmontespa.cl"
                PantallaDemo.DETALLE_VEHICULO -> "KXJR42"
                PantallaDemo.DETALLE_PAGO -> pagos.first().hash
                PantallaDemo.SOLICITUD_SIN_PASAJEROS, PantallaDemo.SIN_PASAJEROS_ADMIN -> "TR-1055"
                PantallaDemo.SOLICITUD_CANCELADA -> "TR-1051"
                PantallaDemo.ANTES_VENTANA -> "TR-1049"
                PantallaDemo.CONFIRMAR_ABORDAJE -> CodigoAbordaje("KXJR42", "7F3A9C21B04E58D6").paraRuta()
                PantallaDemo.ABORDADO -> horaAbordaje
                else -> "TR-1042"
            }
            compose.runOnIdle { seleccion = pantalla to id }
            if (pantalla.ordinal > 2) {
                // La interfaz se actualiza de forma asíncrona: se espera esta condición antes de seguir tocando la pantalla.
                compose.waitUntil(15_000) { compose.onAllNodesWithTag("pantalla_contenido").fetchSemanticsNodes().isNotEmpty() }
                compose.onAllNodesWithTag("pantalla_error").assertCountEquals(0)
            } else compose.waitForIdle()
            if (pantalla in listOf(PantallaDemo.LOGIN_DEMO, PantallaDemo.MIS_SOLICITUDES, PantallaDemo.NUEVA_SOLICITUD, PantallaDemo.DETALLE_ADMIN, PantallaDemo.DETALLE_VEHICULO, PantallaDemo.PERFIL_CONDUCTOR)) {
                val directorio = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "t06-capturas").apply { mkdirs() }
                File(directorio, "${pantalla.name}.png").outputStream().use { salida -> compose.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, salida) }
            }
            recorridas++
        }
        assertEquals(45, recorridas)
    }
    @Test fun elFormularioPermiteLlegarAlBotonConTextoAlDoscientosPorCiento() {
        runBlocking { sesiones.guardar(sesion(Rol.SOLICITANTE)) }
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                val densidad = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                    BelmonteTheme { DestinoPantalla(PantallaDemo.NUEVA_SOLICITUD, onNavegar = { _, _ -> }, onVolver = {}, onCerrarSesion = {}) }
                }
            }
        }
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("pantalla_contenido").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(compose.activity.getString(R.string.accion_guardar)).performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithTag("pantalla_error").assertCountEquals(0)
    }

    @Test fun unaCuentaSinHistorialPuedeCrearSuPrimeraSolicitudDesdeLaInterfaz() {
        val correo = "nueva@empresa-demo.cl"
        runBlocking {
            val registro = authLocal.registrarSolicitante(RegistroSolicitante("Cuenta nueva", correo, null,
                "Belmonte2026", "Empresa de demostración", "12345678-5"))
            assertTrue(registro is Resultado.Exito)
            assertEquals(EstadoSolicitante.APROBADO, (registro as Resultado.Exito).valor.estado)
            sesiones.guardar(Sesion("prueba", correo, Rol.SOLICITANTE, System.currentTimeMillis() + 3_600_000))
            assertTrue(viajes.observarViajes(FiltroViajes()).first().isEmpty())
        }
        var destino: Pair<PantallaDemo, String>? = null
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                BelmonteTheme { DestinoPantalla(PantallaDemo.NUEVA_SOLICITUD,
                    onNavegar = { p, id -> destino = p to id }, onVolver = {}, onCerrarSesion = {}) }
            }
        }
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("pantalla_contenido").fetchSemanticsNodes().isNotEmpty() }
        val (origen, destinoLugar) = DatosDemo.lugares.take(2)
        // Simula un toque del usuario; las comprobaciones posteriores revisan qué cambió en la pantalla o los datos.
        compose.onNodeWithText(compose.activity.getString(R.string.campo_origen)).performScrollTo().performClick()
        compose.onNodeWithText("${origen.direccion} · ${origen.comuna}").performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.campo_destino)).performScrollTo().performClick()
        compose.onNodeWithText("${destinoLugar.direccion} · ${destinoLugar.comuna}").performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.campo_nombre)).performScrollTo().performTextInput("Invitado")
        compose.onNodeWithText(compose.activity.getString(R.string.campo_tipo_documento)).performScrollTo().performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.tipo_documento_pasaporte)).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.campo_documento)).performScrollTo().performTextInput("DEMONUEVO")
        compose.onNodeWithText(compose.activity.getString(R.string.accion_agregar_pasajero)).performScrollTo().performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.accion_quitar)).assertExists()
        compose.onNodeWithText(compose.activity.getString(R.string.accion_guardar)).performScrollTo().assertIsEnabled().performClick()
        compose.waitUntil(15_000) { destino != null || compose.onAllNodesWithTag("pantalla_error").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithTag("pantalla_error").assertCountEquals(0)
        assertEquals(PantallaDemo.DETALLE_SOLICITUD, destino!!.first)
        runBlocking {
            val guardado = viajes.observarViaje(requireNotNull(destino).second).first()!!
            assertEquals(correo, guardado.correoSolicitante)
            assertEquals("Invitado", guardado.pasajeros.single().nombre)
        }
    }

    private fun sesion(rol: Rol) = Sesion("prueba", when(rol) {
        Rol.SOLICITANTE -> "crios@andesconsult.cl"
        Rol.ADMINISTRADOR -> "recepcion@belmontespa.cl"
        Rol.CONDUCTOR -> "ireyes@belmontespa.cl"
    }, rol, System.currentTimeMillis() + 3_600_000)
}
