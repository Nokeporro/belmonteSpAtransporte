/*
 * Prepara la conexión y las herramientas de las pruebas de recorrido completo. Estas pruebas usan el
 * backend de pruebas y necesitan sus datos de demostración preparados.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 */
package cl.belmontespa.myapplication.e2e

import android.content.Context
import android.net.ConnectivityManager
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.database.AppDatabase
import cl.belmontespa.myapplication.repository.api.Nominatim
import cl.belmontespa.myapplication.session.SesionStore
import cl.belmontespa.myapplication.util.Reloj
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.rules.ExternalResource

const val CLAVE_DEMO = "Belmonte2026"

// Prepara pruebas de recorrido completo: aquí sí se usa el backend y se puede cambiar la conectividad del dispositivo.
class EntornoE2E : ExternalResource() {
    private val contexto: Context = ApplicationProvider.getApplicationContext()
    val api = ApiE2E()

    // Solo habilita estos recorridos cuando se pidió expresamente el argumento e2e; después limpia el estado local.
    override fun before() {
        assumeTrue(
            "FlujosE2ETest necesita un backend con database/demo.sql: pasar -e e2e true a am instrument",
            InstrumentationRegistry.getArguments().getString("e2e") == "true",
        )
        // Los recorridos eligen lugares ficticios para no depender de Nominatim ni gastar su cupo de consultas.
        Nominatim.habilitadoPorDefecto = false
        limpiarLaApp()
    }

    // Restaura la red y los ajustes y borra los datos locales al terminar el recorrido.
    override fun after() {
        cambiarRed(true)
        limpiarLaApp()
        Nominatim.habilitadoPorDefecto = !BuildConfig.MODO_LOCAL
    }

    // Desactiva la conectividad y espera a que Android confirme el cambio antes de continuar.
    fun cortarRed() {
        cambiarRed(false)
        esperarRed(false)
    }

    // Vuelve a habilitar la conectividad y espera a que Android detecte una red disponible.
    fun restaurarRed() {
        cambiarRed(true)
        esperarRed(true)
    }

    // Usa las herramientas del dispositivo para activar o desactivar tanto Wi-Fi como datos móviles.
    private fun cambiarRed(activa: Boolean) {
        val accion = if (activa) "enable" else "disable"
        for (servicio in listOf("wifi", "data")) shell("svc $servicio $accion")
    }

    // Comprueba la red en intervalos cortos y falla si no alcanza el estado pedido dentro del límite.
    private fun esperarRed(conRed: Boolean) {
        val conectividad = contexto.getSystemService(ConnectivityManager::class.java)
        val limite = System.currentTimeMillis() + 30_000
        while ((conectividad.activeNetwork != null) != conRed) {
            if (System.currentTimeMillis() > limite) fail("La red no quedó ${if (conRed) "activa" else "cortada"} en 30 s")
            Thread.sleep(250)
        }
    }

    // Ejecuta el comando mediante la automatización de pruebas y cierra el canal de lectura al terminar.
    private fun shell(comando: String) {
        val automatizacion = InstrumentationRegistry.getInstrumentation().uiAutomation
        ParcelFileDescriptor.AutoCloseInputStream(automatizacion.executeShellCommand(comando)).use { it.readBytes() }
    }

    // Cancela los trabajos en segundo plano, borra la sesión y vacía la base local de este dispositivo de pruebas.
    private fun limpiarLaApp() {
        WorkManager.getInstance(contexto).cancelAllWork().result.get()
        // Espera aquí a que termine la operación suspendida; así la preparación o la comprobación queda completa.
        runBlocking { SesionStore.getInstance(contexto).borrar() }
        AppDatabase.getDatabase(contexto).clearAllTables()
    }

    // Verifica que el servidor responda antes de empezar a tocar la interfaz del recorrido.
    fun exigirBackend() {
        try {
            api.viajes()
        } catch (e: Exception) {
            fail("No se pudo consultar el backend en ${BuildConfig.API_BASE_URL} con database/demo.sql cargado: ${e.message}")
        }
    }

    // Comprueba que el dato inicial todavía permita asignar el viaje; si no, pide recargar la demostración.
    fun exigirPendiente(folio: String) {
        exigirBackend()
        if (api.viaje(folio).getString("estado") != "PENDIENTE") fail("$folio no está PENDIENTE. $RECARGA")
    }

    // Comprueba la asignación y el margen horario que necesita el recorrido para iniciar el viaje.
    fun exigirEnVentanaDeInicio(folio: String) {
        exigirBackend()
        val viaje = api.viaje(folio)
        if (viaje.getString("estado") != "ASIGNADO") fail("$folio no está ASIGNADO. $RECARGA")
        val agenda = LocalDateTime.parse(viaje.getString("fhAgenda"))
        if (LocalDateTime.now(Reloj.santiago).isAfter(agenda.plus(MARGEN_DE_VENTANA))) fail("$folio está por salir de su ventana de inicio. $RECARGA")
    }

    private companion object {
        val MARGEN_DE_VENTANA: Duration = Duration.ofMinutes(45)
        const val RECARGA = "Recarga database/demo.sql antes de cada corrida y corre dentro de los 90 min siguientes (ventana de inicio de TR-1005)."
    }
}

// Consulta el servidor directamente para contrastar lo que hizo la interfaz con los datos confirmados.
class ApiE2E {
    private val base = BuildConfig.API_BASE_URL + "api/v1"
    private val tokens = mutableMapOf<String, String>()

    // Obtiene del servidor un detalle por folio para las comprobaciones del recorrido.
    fun viaje(folio: String): JSONObject = JSONObject(obtener("/viajes/$folio"))

    // Convierte la lista JSON devuelta por el servidor en objetos que la prueba puede inspeccionar.
    fun viajes(): List<JSONObject> {
        val lista = JSONArray(obtener("/viajes"))
        return List(lista.length()) { lista.getJSONObject(it) }
    }

    // Hace una consulta con la sesión del administrador y libera la conexión aunque la respuesta falle.
    private fun obtener(ruta: String): String {
        val conexion = URL(base + ruta).openConnection() as HttpURLConnection
        conexion.setRequestProperty("Authorization", "Bearer " + token(ADMINISTRADOR))
        conexion.connectTimeout = 10_000
        conexion.readTimeout = 10_000
        try {
            if (conexion.responseCode != 200) fail("GET $ruta respondió ${conexion.responseCode}")
            return conexion.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conexion.disconnect()
        }
    }

    // Inicia sesión la primera vez y reutiliza el token de esa cuenta en las consultas siguientes.
    private fun token(correo: String): String = tokens.getOrPut(correo) {
        val conexion = URL("$base/auth/login").openConnection() as HttpURLConnection
        conexion.requestMethod = "POST"
        conexion.doOutput = true
        conexion.setRequestProperty("Content-Type", "application/json")
        conexion.connectTimeout = 10_000
        conexion.readTimeout = 10_000
        try {
            conexion.outputStream.use { it.write(JSONObject().put("correo", correo).put("password", CLAVE_DEMO).toString().toByteArray()) }
            if (conexion.responseCode != 200) fail("Login de $correo respondió ${conexion.responseCode}")
            JSONObject(conexion.inputStream.bufferedReader().use { it.readText() }).getString("accessToken")
        } finally {
            conexion.disconnect()
        }
    }

    private companion object {
        const val ADMINISTRADOR = "recepcion@belmontespa.cl"
    }
}
