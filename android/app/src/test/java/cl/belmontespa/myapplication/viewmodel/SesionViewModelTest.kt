/*
 * Comprueba los cambios de sesión que observa la interfaz y el cierre por vencimiento.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel

import cl.belmontespa.myapplication.model.Catalogos
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.model.Sesion
import cl.belmontespa.myapplication.repository.AuthRepository
import cl.belmontespa.myapplication.repository.CatalogoRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    private val sesiones = MutableSharedFlow<EstadoSesion>(replay = 1)

    private val auth = object : AuthRepository(soporteVacio()) {
        override fun observarSesion(): Flow<EstadoSesion> = sesiones
    }

    // Un servidor que nunca responde: cuenta los pedidos y deja la consulta esperando.
    private var pedidosDeCatalogos = 0
    private val catalogos = object : CatalogoRepository(soporteVacio()) {
        override suspend fun obtenerCatalogos(): Resultado<Catalogos> {
            pedidosDeCatalogos++
            awaitCancellation()
        }
    }

    // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() { Dispatchers.setMain(dispatcher) }

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    private fun reloj() = object : Clock() {
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = Instant.ofEpochMilli(dispatcher.scheduler.currentTime)
    }

    private fun sesion(expiraEn: Long) = Sesion("token", "usuario@belmontespa.cl", Rol.SOLICITANTE, expiraEn)

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun empiezaSinEstadoMientrasLeeLaSesionGuardada() = runTest(dispatcher) {
        val viewModel = SesionViewModel(aplicacionFalsa(), auth, reloj(), catalogos)
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        runCurrent()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertNull(viewModel.estado.value)
    }

    @Test fun sigueElEstadoDeLaSesionYLoPasaASinSesionAlVencer() = runTest(dispatcher) {
        val viewModel = SesionViewModel(aplicacionFalsa(), auth, reloj(), catalogos)
        val autenticada = EstadoSesion.Autenticada(sesion(expiraEn = 1_000))
        sesiones.emit(autenticada)
        runCurrent()
        assertEquals(autenticada, viewModel.estado.value)

        // Adelanta el reloj de prueba sin esperar ese tiempo en la vida real.
        advanceTimeBy(999)
        runCurrent()
        assertEquals(autenticada, viewModel.estado.value)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(EstadoSesion.SinSesion, viewModel.estado.value)
    }

    @Test fun unaSesionNuevaReemplazaLaEsperaDeLaAnterior() = runTest(dispatcher) {
        val viewModel = SesionViewModel(aplicacionFalsa(), auth, reloj(), catalogos)
        sesiones.emit(EstadoSesion.Autenticada(sesion(expiraEn = 1_000)))
        runCurrent()
        val nueva = EstadoSesion.Autenticada(sesion(expiraEn = 5_000))
        sesiones.emit(nueva)
        runCurrent()

        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(nueva, viewModel.estado.value)

        advanceTimeBy(4_000)
        runCurrent()
        assertEquals(EstadoSesion.SinSesion, viewModel.estado.value)
    }

    @Test fun conSesionPideLosCatalogosSinEsperarlosParaPublicarla() = runTest(dispatcher) {
        val viewModel = SesionViewModel(aplicacionFalsa(), auth, reloj(), catalogos)
        val autenticada = EstadoSesion.Autenticada(sesion(expiraEn = 1_000))

        sesiones.emit(autenticada)
        runCurrent()

        assertEquals(1, pedidosDeCatalogos)
        assertEquals(autenticada, viewModel.estado.value)
    }

    @Test fun sinSesionNoPideCatalogos() = runTest(dispatcher) {
        SesionViewModel(aplicacionFalsa(), auth, reloj(), catalogos)

        sesiones.emit(EstadoSesion.SinSesion)
        runCurrent()

        assertEquals(0, pedidosDeCatalogos)
    }
}
