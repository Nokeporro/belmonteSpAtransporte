/*
 * Comprueba cuándo «Mis solicitudes» pide la lista al servidor y qué muestra si la consulta falla.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.solicitante

import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.viajeDePrueba
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.viewmodel.aplicacionFalsa
import cl.belmontespa.myapplication.viewmodel.soporteVacio
import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MisSolicitudesViewModelTest {

    private val viajes = ListaFalsa()
    private lateinit var vm: MisSolicitudesViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = MisSolicitudesViewModel(aplicacionFalsa(), viajes)
    }

    @After
    fun cerrar() = Dispatchers.resetMain()

    private fun viaje(folio: String) = viajeDePrueba(fhAgenda = LocalDateTime.of(2026, 12, 15, 10, 0), folio = folio)

    @Test
    fun alAbrirPideLaListaAlServidorYMuestraLoQueLlega() {
        viajes.alRefrescar = { viajes.guardados.value = listOf(viaje("TR-1100")) }

        vm.cargar()

        assertEquals(listOf(FiltroViajes()), viajes.pedidos)
        assertEquals(listOf("TR-1100"), vm.estado.value.viajes.map { it.folio })
        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun volverAAbrirPideLaListaOtraVezSinDuplicarLaObservacion() {
        vm.cargar()
        vm.cargar()

        assertEquals(2, viajes.pedidos.size)
        assertEquals(1, viajes.observaciones)
    }

    @Test
    fun actualizarVuelveAPedirLaLista() {
        vm.cargar()

        vm.actualizar()

        assertEquals(2, viajes.pedidos.size)
    }

    @Test
    fun filtrarPideLosViajesDeEseEstado() {
        vm.cargar()

        vm.filtrar(EstadoViaje.PENDIENTE)

        assertEquals(FiltroViajes(estado = EstadoViaje.PENDIENTE), viajes.pedidos.last())
        assertEquals(EstadoViaje.PENDIENTE, vm.estado.value.estado)
    }

    @Test
    fun siLaConsultaFallaAvisaYConservaLaListaGuardada() {
        viajes.guardados.value = listOf(viaje("TR-1042"))
        viajes.resultado = Resultado.Fallo(ErrorApp.SinConexion)

        vm.cargar()

        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertEquals(listOf("TR-1042"), vm.estado.value.viajes.map { it.folio })
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun alRecuperarseElServidorElAvisoDesaparece() {
        viajes.resultado = Resultado.Fallo(ErrorApp.SinConexion)
        vm.cargar()

        viajes.resultado = Resultado.Exito(Unit)
        vm.actualizar()

        assertNull(vm.estado.value.error)
    }

    @Test
    fun elIndicadorDuraLoQueTardeElServidorTambienSiFalla() {
        val espera = CompletableDeferred<Unit>()
        viajes.espera = espera
        viajes.resultado = Resultado.Fallo(ErrorApp.SinConexion)
        vm.cargar()
        assertTrue(vm.estado.value.actualizando)

        espera.complete(Unit)

        assertFalse(vm.estado.value.actualizando)
    }

    @Test
    fun unaConsultaNuevaCancelaLaAnteriorParaQueNoPiseElResultado() {
        val lenta = CompletableDeferred<Unit>()
        viajes.espera = lenta
        viajes.resultado = Resultado.Fallo(ErrorApp.SinConexion)
        vm.cargar()

        viajes.espera = null
        viajes.resultado = Resultado.Exito(Unit)
        vm.actualizar()
        lenta.complete(Unit)

        assertNull(vm.estado.value.error)
    }
}

private class ListaFalsa : ViajeRepository(soporteVacio()) {
    val guardados = MutableStateFlow<List<Viaje>>(emptyList())
    val pedidos = mutableListOf<FiltroViajes>()
    var observaciones = 0
    var resultado: Resultado<Unit> = Resultado.Exito(Unit)
    var alRefrescar: () -> Unit = {}
    var espera: CompletableDeferred<Unit>? = null

    // Como Room, esta fuente no termina y publica cada cambio de la copia guardada.
    override fun observarViajes(filtro: FiltroViajes): Flow<List<Viaje>> = guardados.onStart { observaciones++ }

    override suspend fun refrescarViajes(filtro: FiltroViajes): Resultado<Unit> {
        pedidos += filtro
        val respuesta = resultado
        espera?.await()
        alRefrescar()
        return respuesta
    }
}
