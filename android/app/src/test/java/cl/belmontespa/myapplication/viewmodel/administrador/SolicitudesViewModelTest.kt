/*
 * Comprueba los filtros y el listado de solicitudes para el administrador.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.administrador

import androidx.lifecycle.SavedStateHandle
import cl.belmontespa.myapplication.RelojMovil
import cl.belmontespa.myapplication.model.Cuenta
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoSolicitante
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.NuevaCuenta
import cl.belmontespa.myapplication.model.NuevaSolicitud
import cl.belmontespa.myapplication.model.NuevoPasajero
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Retraso
import cl.belmontespa.myapplication.model.Solicitante
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.model.viajeDePrueba
import cl.belmontespa.myapplication.repository.CuentaRepository
import cl.belmontespa.myapplication.repository.ViajeRepository
import cl.belmontespa.myapplication.viewmodel.aplicacionFalsa
import cl.belmontespa.myapplication.viewmodel.soporteVacio
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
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
class SolicitudesViewModelTest {

    private val zona = ZoneId.of("America/Santiago")
    private val reloj = RelojMovil(LocalDateTime.of(2026, 10, 28, 12, 0), zona)
    private val viajes = ViajesFalso()
    private val cuentas = CuentasFalso()

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before
    // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
    fun prepararHilo() = Dispatchers.setMain(UnconfinedTestDispatcher())

    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After
    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    fun soltarHilo() = Dispatchers.resetMain()

    private fun crear(guardado: SavedStateHandle = SavedStateHandle()) =
        SolicitudesViewModel(aplicacionFalsa(), guardado, viajes, cuentas, reloj)

    private fun viaje(folio: String, estado: EstadoViaje, minutosDesdeAhora: Long, pasajeros: Int = 2) =
        viajeDePrueba(
            fhAgenda = reloj.ahora.plusMinutes(minutosDesdeAhora),
            folio = folio,
            estado = estado,
            cantidadPasajeros = pasajeros,
        )

    @Test
    fun empiezaEnPendientesYPideSoloLasPendientes() {
        val vm = crear()

        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(FiltroSolicitudes.PENDIENTES, vm.estado.value.filtro)
        assertEquals(FiltroViajes(estado = EstadoViaje.PENDIENTE), viajes.observados.last())
        assertEquals(listOf(FiltroViajes(estado = EstadoViaje.PENDIENTE)), viajes.refrescados)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun cadaFiltroPideSuEstadoYTodasNoPideNinguno() {
        val vm = crear()

        FiltroSolicitudes.entries.forEach { filtro ->
            vm.elegirFiltro(filtro)
            assertEquals(filtro, vm.estado.value.filtro)
            assertEquals(FiltroViajes(estado = filtro.estado), viajes.observados.last())
        }
        assertNull(FiltroSolicitudes.TODAS.estado)
    }

    @Test
    fun volverAElegirElMismoFiltroNoRepiteLaConsulta() {
        val vm = crear()
        val consultas = viajes.observados.size

        vm.elegirFiltro(FiltroSolicitudes.PENDIENTES)

        assertEquals(consultas, viajes.observados.size)
    }

    @Test
    fun soloLasPendientesVigentesConPasajerosOfrecenAsignar() {
        viajes.todos.value = listOf(
            viaje("TR-1038", EstadoViaje.PENDIENTE, -180),
            viaje("TR-1047", EstadoViaje.PENDIENTE, -30),
            viaje("TR-1051", EstadoViaje.PENDIENTE, 1440),
            viaje("TR-1055", EstadoViaje.PENDIENTE, 2880, pasajeros = 0),
            viaje("TR-1042", EstadoViaje.ASIGNADO, 30),
            viaje("TR-1045", EstadoViaje.EN_CURSO, -20),
        )
        val vm = crear()
        vm.elegirFiltro(FiltroSolicitudes.TODAS)

        val puedeAsignar = vm.estado.value.filas.associate { it.viaje.folio to it.puedeAsignar }

        assertEquals(
            mapOf(
                "TR-1038" to false,
                "TR-1047" to true,
                "TR-1051" to true,
                "TR-1055" to false,
                "TR-1042" to false,
                "TR-1045" to false,
            ),
            puedeAsignar,
        )
    }

    @Test
    fun cadaFilaLlevaSuRetrasoSoloSiEstaPendienteOAsignado() {
        viajes.todos.value = listOf(
            viaje("TR-1038", EstadoViaje.PENDIENTE, -180),
            viaje("TR-1047", EstadoViaje.PENDIENTE, -30),
            viaje("TR-1051", EstadoViaje.PENDIENTE, 1440),
            viaje("TR-1040", EstadoViaje.ASIGNADO, -10),
            viaje("TR-1045", EstadoViaje.EN_CURSO, -200),
        )
        val vm = crear()
        vm.elegirFiltro(FiltroSolicitudes.TODAS)

        val retrasos = vm.estado.value.filas.associate { it.viaje.folio to it.retraso }

        assertEquals(
            mapOf(
                "TR-1038" to Retraso.VENCIDO,
                "TR-1047" to Retraso.ATRASADO,
                "TR-1051" to null,
                "TR-1040" to Retraso.ATRASADO,
                "TR-1045" to null,
            ),
            retrasos,
        )
    }

    @Test
    fun alVolverDeRevisarCuentasActualizaCantidadSinCambiarElFiltro() {
        cuentas.pendientes = listOf(solicitante("a@ejemplo.cl"), solicitante("b@ejemplo.cl"))
        val vm = crear()
        vm.elegirFiltro(FiltroSolicitudes.ASIGNADO)
        cuentas.pendientes = emptyList()
        vm.alVolverAPrimerPlano()
        assertEquals(0, vm.estado.value.cuentasPorAprobar)
        assertEquals(FiltroSolicitudes.ASIGNADO, vm.estado.value.filtro)
    }

    @Test
    fun alVolverAPrimerPlanoSeRecalculaElRetraso() {
        viajes.todos.value = listOf(viaje("TR-1047", EstadoViaje.PENDIENTE, -30))
        val vm = crear()
        assertEquals(Retraso.ATRASADO, vm.estado.value.filas.single().retraso)
        assertTrue(vm.estado.value.filas.single().puedeAsignar)

        reloj.ahora = reloj.ahora.plusMinutes(40)
        assertEquals(Retraso.ATRASADO, vm.estado.value.filas.single().retraso)
        vm.alVolverAPrimerPlano()

        assertEquals(Retraso.VENCIDO, vm.estado.value.filas.single().retraso)
        assertFalse(vm.estado.value.filas.single().puedeAsignar)
    }

    @Test
    fun cuentaLasCuentasPorAprobarYLaActualiza() {
        cuentas.pendientes = listOf(solicitante("a@ejemplo.cl"), solicitante("b@ejemplo.cl"))
        val vm = crear()
        assertEquals(2, vm.estado.value.cuentasPorAprobar)

        cuentas.pendientes = cuentas.pendientes + solicitante("c@ejemplo.cl")
        vm.actualizar()

        assertEquals(3, vm.estado.value.cuentasPorAprobar)
    }

    @Test
    fun unFalloAlActualizarMuestraElErrorYReintentarLoLimpia() {
        val vm = crear()
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)

        vm.actualizar()

        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)

        viajes.resultadoRefresco = Resultado.Exito(Unit)
        vm.actualizar()

        assertNull(vm.estado.value.error)
    }

    @Test
    fun unFalloAlAbrirTambienSeMuestra() {
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.Inesperado)

        val vm = crear()

        assertEquals(ErrorApp.Inesperado, vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun unFalloAlLeerLaListaMuestraUnErrorInesperado() {
        viajes.falla = true

        val vm = crear()

        assertEquals(ErrorApp.Inesperado, vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun reintentarRecuperaUnaListaQueNoSePudoLeer() {
        viajes.todos.value = listOf(viaje("TR-1047", EstadoViaje.PENDIENTE, -30))
        viajes.falla = true
        val vm = crear()
        assertEquals(ErrorApp.Inesperado, vm.estado.value.error)

        viajes.falla = false
        vm.actualizar()

        assertNull(vm.estado.value.error)
        assertEquals(listOf("TR-1047"), vm.estado.value.filas.map { it.viaje.folio })
    }

    @Test
    fun elFiltroSobreviveALaMuerteDelProceso() {
        val guardado = SavedStateHandle()
        crear(guardado).elegirFiltro(FiltroSolicitudes.ASIGNADO)

        val restaurado = crear(guardado)

        assertEquals(FiltroSolicitudes.ASIGNADO, restaurado.estado.value.filtro)
        assertEquals(FiltroViajes(estado = EstadoViaje.ASIGNADO), viajes.observados.last())
    }

    @Test
    fun unFiltroGuardadoDesconocidoVuelveAPendientes() {
        val vm = crear(SavedStateHandle(mapOf("filtro" to "OTRO")))

        assertEquals(FiltroSolicitudes.PENDIENTES, vm.estado.value.filtro)
    }

    @Test
    fun elIndicadorSigueHastaQueRespondenTodasLasConsultas() {
        val primera = CompletableDeferred<Unit>()
        viajes.esperaRefresco = primera
        val vm = crear()
        assertTrue(vm.estado.value.actualizando)

        val segunda = CompletableDeferred<Unit>()
        viajes.esperaRefresco = segunda
        vm.actualizar()
        segunda.complete(Unit)
        assertTrue(vm.estado.value.actualizando)

        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)
        primera.complete(Unit)
        assertFalse(vm.estado.value.actualizando)
    }

    private fun solicitante(correo: String) = Solicitante(
        nombre = "Rodrigo Pérez",
        correo = correo,
        telefono = null,
        fechaRegistro = reloj.ahora.minusDays(1),
        razonSocial = "Andes Consultores SpA",
        rutEmpresa = "76543210-3",
        estado = EstadoSolicitante.PENDIENTE,
    )
}

private class ViajesFalso : ViajeRepository(soporteVacio()) {
    val todos = MutableStateFlow<List<Viaje>>(emptyList())
    val observados = mutableListOf<FiltroViajes>()
    val refrescados = mutableListOf<FiltroViajes>()
    var resultadoRefresco: Resultado<Unit> = Resultado.Exito(Unit)
    var esperaRefresco: CompletableDeferred<Unit>? = null
    var falla = false

    override fun observarViajes(filtro: FiltroViajes): Flow<List<Viaje>> {
        observados += filtro
        if (falla) return flow { throw IOException("sin acceso a los datos") }
        return todos.map { lista -> lista.filter { filtro.estado == null || it.estado == filtro.estado } }
    }

    override suspend fun refrescarViajes(filtro: FiltroViajes): Resultado<Unit> {
        refrescados += filtro
        esperaRefresco?.await()
        return resultadoRefresco
    }

    override fun observarViaje(folio: String): Flow<Viaje?> = noSeUsa()
    override suspend fun refrescarViaje(folio: String): Resultado<Unit> = noSeUsa()
    override suspend fun crearSolicitud(solicitud: NuevaSolicitud): Resultado<String> = noSeUsa()
    override suspend fun agregarPasajero(folio: String, pasajero: NuevoPasajero): Resultado<Unit> = noSeUsa()
    override suspend fun asignar(folio: String, correoConductor: String, patente: String): Resultado<Unit> = noSeUsa()
    override suspend fun cancelar(folio: String, motivo: String?, montoReembolso: Int?): Resultado<Unit> = noSeUsa()
    override suspend fun rechazar(folio: String, motivo: String): Resultado<Unit> = noSeUsa()
    override suspend fun cambiarEstado(folio: String, estado: EstadoViaje): Resultado<Unit> = noSeUsa()
}

private class CuentasFalso : CuentaRepository(soporteVacio()) {
    var pendientes: List<Solicitante> = emptyList()

    override suspend fun listarSolicitantesPendientes(): Resultado<List<Solicitante>> = Resultado.Exito(pendientes)

    override suspend fun obtenerPerfil(): Resultado<Cuenta> = noSeUsa()
    override suspend fun actualizarCuentaPropia(nombre: String, telefono: String?): Resultado<Cuenta> = noSeUsa()
    override suspend fun cambiarPassword(passwordActual: String, passwordNueva: String): Resultado<Unit> = noSeUsa()
    override suspend fun aprobarSolicitante(correo: String): Resultado<Solicitante> = noSeUsa()
    override suspend fun rechazarSolicitante(correo: String): Resultado<Solicitante> = noSeUsa()
    override suspend fun registrarAdministrador(cuenta: NuevaCuenta): Resultado<Cuenta> = noSeUsa()
}

private fun noSeUsa(): Nothing = throw UnsupportedOperationException("Esta prueba no usa esa operación")
