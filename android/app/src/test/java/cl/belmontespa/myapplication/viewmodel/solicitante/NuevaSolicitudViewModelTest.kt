/*
 * Comprueba el formulario de viaje, sus pasajeros y la selección de origen y destino.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.solicitante

import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.TipoDocumento
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.view.components.mensajeRes
import cl.belmontespa.myapplication.viewmodel.ReposP1Falsos
import cl.belmontespa.myapplication.viewmodel.aplicacionFalsa
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NuevaSolicitudViewModelTest {
    // Este ejecutor usa el reloj de pruebas: las tareas avanzan cuando el caso lo indica.
    private val dispatcher = StandardTestDispatcher()
    // Fija la hora de este escenario para repetir exactamente las mismas condiciones de vigencia y horarios.
    private val clock = Clock.fixed(Instant.parse("2026-10-22T15:00:00Z"), ZoneId.of("America/Santiago"))
    private val lugares = listOf(
        Ubicacion("Origen", "Providencia", "Metropolitana", -33.42, -70.61),
        Ubicacion("Destino", "Las Condes", "Metropolitana", -33.41, -70.60),
    )
    private val aeropuerto = Ubicacion(
        "Aeropuerto Arturo Merino Benítez", "Pudahuel", "Región Metropolitana de Santiago", -33.393, -70.7858,
    )
    private val mirador = Ubicacion("Mirador sin comuna", "", "", -33.01, -70.02)
    private lateinit var repos: ReposP1Falsos
    private lateinit var buscador: BuscadorFalso
    private lateinit var vm: NuevaSolicitudViewModel

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before fun preparar() {
        // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
        Dispatchers.setMain(dispatcher)
        repos = ReposP1Falsos()
        // Por defecto, como en la build demo, el origen y el destino salen de la lista.
        buscador = BuscadorFalso(disponible = false)
        vm = nuevoViewModel()
    }

    private fun nuevoViewModel() =
        NuevaSolicitudViewModel(aplicacionFalsa(), repos.viajes, clock, lugares, buscador, repos.catalogos)

    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After fun cerrar() { Dispatchers.resetMain() }

    private fun formulario() {
        vm.elegirOrigen("Origen"); vm.elegirDestino("Destino")
        vm.escribirPasajeroNombre("Invitado"); vm.elegirTipoDocumento("PASAPORTE"); vm.escribirDocumento("DEMO123")
        vm.agregarPasajero()
    }

    @Test fun proponeLaHoraTresHorasDespuesYOfreceLosLugaresFicticios() {
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertEquals(LocalDateTime.of(2026, 10, 22, 15, 0), LocalDateTime.of(vm.estado.value.fecha, vm.estado.value.hora))
        assertEquals(lugares, vm.estado.value.lugares)
        assertFalse(vm.estado.value.modificado); assertFalse(vm.estado.value.puedeGuardar)
    }

    @Test fun elegirOrigenYDestinoSoloPermiteGuardarConUnPasajero() {
        vm.elegirOrigen("Origen"); vm.elegirDestino("Destino")
        assertFalse(vm.estado.value.puedeGuardar)
        formulario()
        assertTrue(vm.estado.value.puedeGuardar); assertTrue(vm.estado.value.modificado)
    }

    // El caso usa corrutinas y un reloj de pruebas para controlar las esperas sin bloquear tiempo real.
    @Test fun unDobleToqueNoEnviaDosSolicitudes() = runTest(dispatcher) {
        // Esta señal permite detener y liberar una respuesta para comprobar qué ocurre durante un envío lento.
        formulario(); repos.espera = CompletableDeferred()
        // Ejecuta las tareas pendientes de este instante del reloj de prueba, para poder revisar el resultado.
        vm.guardar(); vm.guardar(); runCurrent()
        assertEquals(1, repos.envios); assertTrue(vm.estado.value.enviando)
        repos.espera!!.complete(Unit); runCurrent()
        assertEquals("TR-2000", vm.estado.value.creada)
        assertEquals("Invitado", repos.solicitud!!.pasajeros.single().nombre)
        assertEquals(lugares[0], repos.solicitud!!.origen); assertEquals(lugares[1], repos.solicitud!!.destino)
        assertNull(repos.solicitud!!.numeroVuelo)
        vm.consumirCreada(); assertNull(vm.estado.value.creada)
    }

    @Test fun elFalloConservaElFormularioYPermiteReintentar() = runTest(dispatcher) {
        formulario(); repos.fallo = ErrorApp.SinConexion
        vm.guardar(); runCurrent()
        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertEquals(1, vm.estado.value.pasajeros.size); assertEquals("Origen", vm.estado.value.origen)
        assertFalse(vm.estado.value.enviando); assertNull(vm.estado.value.creada)
        // Sin conexión el viaje no se creó, así que no hay nada que recargar.
        assertTrue(repos.refrescosLista.isEmpty())
        repos.fallo = null; vm.guardar(); runCurrent()
        assertEquals("TR-2000", vm.estado.value.creada)
    }

    @Test fun unEnvioSinRespuestaAvisaConservaElFormularioYRecargaLaListaSinReenviar() = runTest(dispatcher) {
        formulario(); repos.fallo = ErrorApp.SolicitudSinConfirmar
        vm.guardar(); runCurrent()
        assertEquals(ErrorApp.SolicitudSinConfirmar, vm.estado.value.error)
        assertEquals(R.string.error_solicitud_sin_respuesta, vm.estado.value.error!!.mensajeRes())
        assertEquals(1, vm.estado.value.pasajeros.size); assertEquals("Origen", vm.estado.value.origen)
        assertFalse(vm.estado.value.enviando); assertNull(vm.estado.value.creada)
        assertEquals(1, repos.envios)
        assertEquals(listOf(FiltroViajes()), repos.refrescosLista)
    }

    @Test fun siLaRecargaTambienFallaElAvisoDeEnvioSinRespuestaSeMantiene() = runTest(dispatcher) {
        formulario(); repos.fallo = ErrorApp.SolicitudSinConfirmar; repos.errorRefrescoLista = ErrorApp.SinConexion
        vm.guardar(); runCurrent()
        assertEquals(ErrorApp.SolicitudSinConfirmar, vm.estado.value.error)
        assertEquals(1, repos.envios); assertEquals(1, repos.refrescosLista.size)
    }

    @Test fun sinOrigenODestinoNoSeEnvia() = runTest(dispatcher) {
        formulario(); vm.elegirOrigen("")
        vm.guardar(); runCurrent()
        assertEquals(setOf(CAMPO_ORIGEN), (vm.estado.value.error as ErrorApp.Validacion).errores.keys)
        vm.elegirOrigen("Origen"); vm.elegirDestino("Lugar que no está en la lista")
        vm.guardar(); runCurrent()
        assertEquals(setOf(CAMPO_DESTINO), (vm.estado.value.error as ErrorApp.Validacion).errores.keys)
        assertEquals(0, repos.envios); assertTrue(vm.estado.value.modificado)
    }

    @Test fun elDocumentoInvalidoSeMuestraEnSuCampo() {
        vm.escribirPasajeroNombre("Pasajero"); vm.elegirTipoDocumento(TipoDocumento.RUT.name); vm.escribirDocumento("12345678-4")
        vm.agregarPasajero()
        assertTrue(vm.estado.value.pasajeros.isEmpty())
        assertTrue(CAMPO_DOCUMENTO in (vm.estado.value.error as ErrorApp.Validacion).errores)
    }

    @Test fun faltarElNombreOElDocumentoAvisaYNoAgrega() {
        vm.escribirPasajeroNombre("Pasajero"); vm.agregarPasajero()
        assertTrue(vm.estado.value.pasajeros.isEmpty())
        assertEquals(R.string.aviso_campos_obligatorios, vm.estado.value.aviso)
    }

    @Test fun noAgregaDosVecesElMismoDocumento() {
        formulario()
        vm.escribirPasajeroNombre("Otro"); vm.escribirDocumento("demo123"); vm.agregarPasajero()
        assertEquals(1, vm.estado.value.pasajeros.size)
        assertTrue(CAMPO_DOCUMENTO in (vm.estado.value.error as ErrorApp.Validacion).errores)
    }

    @Test fun editarUnPasajeroLoDevuelveALosCamposYLoQuitaDeLaLista() {
        formulario()
        vm.editarPasajero(0)
        assertTrue(vm.estado.value.pasajeros.isEmpty())
        assertEquals("Invitado", vm.estado.value.pasajeroNombre); assertEquals("DEMO123", vm.estado.value.documento)
        assertEquals(TipoDocumento.PASAPORTE, vm.estado.value.tipoDocumento)
    }

    private fun pasajero() {
        vm.escribirPasajeroNombre("Invitado"); vm.elegirTipoDocumento("PASAPORTE"); vm.escribirDocumento("DEMO123")
        vm.agregarPasajero()
    }

    // Como en debug y release: se busca la dirección y ya no hay lista ficticia.
    private fun usarBusqueda() {
        buscador.disponible = true
        buscador.respuestas["aeropuerto"] = listOf(aeropuerto)
        buscador.respuestas["mirador"] = listOf(mirador)
        vm = nuevoViewModel()
    }

    private fun TestScope.elegirBuscando(esOrigen: Boolean, texto: String) {
        vm.abrirBusqueda(esOrigen); vm.escribirBusqueda(texto); vm.buscarLugar(); runCurrent()
        vm.elegirResultado(vm.estado.value.busqueda!!.resultados.single()); runCurrent()
    }

    @Test fun conBusquedaNoSeOfrecenLosLugaresFicticios() {
        assertFalse(vm.estado.value.conBusqueda); assertEquals(lugares, vm.estado.value.lugares)
        usarBusqueda()
        assertTrue(vm.estado.value.conBusqueda); assertTrue(vm.estado.value.lugares.isEmpty())
    }

    @Test fun escribirNoConsultaYBuscarConsultaUnaSolaVez() = runTest(dispatcher) {
        usarBusqueda(); buscador.espera = CompletableDeferred()
        vm.abrirBusqueda(true); vm.escribirBusqueda("aero"); vm.escribirBusqueda("  aeropuerto "); runCurrent()
        assertTrue(buscador.consultas.isEmpty())
        vm.buscarLugar(); vm.buscarLugar(); runCurrent()
        assertEquals(listOf("aeropuerto"), buscador.consultas); assertTrue(vm.estado.value.busqueda!!.buscando)
        buscador.espera!!.complete(Unit); runCurrent()
        assertEquals(listOf(aeropuerto), vm.estado.value.busqueda!!.resultados)
        assertFalse(vm.estado.value.busqueda!!.buscando); assertFalse(vm.estado.value.modificado)
    }

    @Test fun sinTextoNoSeConsulta() = runTest(dispatcher) {
        usarBusqueda()
        vm.abrirBusqueda(true); vm.escribirBusqueda("   "); vm.buscarLugar(); runCurrent()
        assertTrue(buscador.consultas.isEmpty()); assertFalse(vm.estado.value.busqueda!!.puedeBuscar)
    }

    @Test fun losResultadosElegidosFijanOrigenYDestinoYSeEnvianAlGuardar() = runTest(dispatcher) {
        usarBusqueda()
        elegirBuscando(true, "aeropuerto"); elegirBuscando(false, "mirador")
        assertNull(vm.estado.value.busqueda); assertTrue(vm.estado.value.modificado)
        assertEquals(aeropuerto.direccion, vm.estado.value.origen); assertEquals(mirador.direccion, vm.estado.value.destino)
        vm.corregirComuna(false, "Metropolitana", "Las Condes"); pasajero()
        assertTrue(vm.estado.value.puedeGuardar)
        vm.guardar(); runCurrent()
        assertEquals("TR-2000", vm.estado.value.creada)
        assertEquals(aeropuerto, repos.solicitud!!.origen)
        assertEquals(mirador.copy(comuna = "Las Condes", region = "Metropolitana"), repos.solicitud!!.destino)
    }

    @Test fun unLugarSinComunaPideElSelectorYBloqueaElGuardado() = runTest(dispatcher) {
        usarBusqueda(); pasajero()
        elegirBuscando(true, "mirador"); elegirBuscando(false, "aeropuerto")
        assertTrue(vm.estado.value.origenSinComuna); assertFalse(vm.estado.value.destinoSinComuna)
        assertFalse(vm.estado.value.puedeGuardar)
        assertEquals(listOf("Metropolitana"), vm.estado.value.regiones.map { it.nombre })
        vm.guardar(); runCurrent()
        assertEquals(0, repos.envios)
    }

    @Test fun corregirLaComunaConservaLaDireccionYLasCoordenadas() = runTest(dispatcher) {
        usarBusqueda(); pasajero()
        elegirBuscando(true, "mirador"); elegirBuscando(false, "aeropuerto")
        vm.corregirComuna(true, "Metropolitana", "Valdivia")
        assertTrue(vm.estado.value.origenSinComuna)
        vm.corregirComuna(true, "Metropolitana", "Providencia")
        assertEquals(Ubicacion("Mirador sin comuna", "Providencia", "Metropolitana", -33.01, -70.02), vm.estado.value.origenLugar)
        assertTrue(vm.estado.value.puedeGuardar)
    }

    @Test fun unRechazoDeComunaDelServidorReactivaElSelectorDeEseExtremo() = runTest(dispatcher) {
        usarBusqueda(); pasajero()
        elegirBuscando(true, "aeropuerto"); elegirBuscando(false, "aeropuerto")
        repos.fallo = ErrorApp.Validacion(mapOf("destino.comuna" to "No existe en el catálogo."))
        vm.guardar(); runCurrent()
        assertTrue(vm.estado.value.destinoSinComuna); assertFalse(vm.estado.value.origenSinComuna)
        assertFalse(vm.estado.value.puedeGuardar)
        assertEquals(1, vm.estado.value.regiones.size)
        repos.fallo = null; vm.corregirComuna(false, "Metropolitana", "Las Condes")
        vm.guardar(); runCurrent()
        assertEquals("TR-2000", vm.estado.value.creada)
        assertEquals("Las Condes", repos.solicitud!!.destino.comuna); assertEquals("Pudahuel", repos.solicitud!!.origen.comuna)
    }

    @Test fun sinResultadosYFalloSeDistinguenYNoCambianElCampo() = runTest(dispatcher) {
        usarBusqueda(); elegirBuscando(true, "aeropuerto")
        vm.abrirBusqueda(true); vm.escribirBusqueda("no existe"); vm.buscarLugar(); runCurrent()
        assertTrue(vm.estado.value.busqueda!!.sinResultados); assertFalse(vm.estado.value.busqueda!!.fallo)
        buscador.fallo = ErrorApp.SinConexion; vm.buscarLugar(); runCurrent()
        assertTrue(vm.estado.value.busqueda!!.fallo); assertFalse(vm.estado.value.busqueda!!.sinResultados)
        assertTrue(vm.estado.value.busqueda!!.puedeBuscar); assertEquals(aeropuerto, vm.estado.value.origenLugar)
    }

    @Test fun cerrarLaBusquedaDescartaLaRespuestaPendiente() = runTest(dispatcher) {
        usarBusqueda(); buscador.espera = CompletableDeferred()
        vm.abrirBusqueda(true); vm.escribirBusqueda("aeropuerto"); vm.buscarLugar(); runCurrent()
        vm.cerrarBusqueda(); buscador.espera!!.complete(Unit); runCurrent()
        assertNull(vm.estado.value.busqueda); assertNull(vm.estado.value.origenLugar)
        vm.abrirBusqueda(false)
        assertEquals(BusquedaDeLugar(esOrigen = false), vm.estado.value.busqueda)
    }

    @Test fun sinCatalogoElSelectorDeComunaPermiteReintentar() = runTest(dispatcher) {
        usarBusqueda(); repos.errorCatalogos = ErrorApp.SinConexion
        elegirBuscando(true, "mirador")
        assertTrue(vm.estado.value.regiones.isEmpty()); assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        repos.errorCatalogos = null
        vm.cargarRegiones(); runCurrent()
        assertEquals(1, vm.estado.value.regiones.size)
    }

    @Test fun alRecuperarLosCatalogosDesapareceSuAviso() = runTest(dispatcher) {
        usarBusqueda(); repos.errorCatalogos = ErrorApp.CatalogosNoDisponibles
        elegirBuscando(true, "mirador")
        assertEquals(ErrorApp.CatalogosNoDisponibles, vm.estado.value.error)
        repos.errorCatalogos = null
        vm.cargarRegiones(); runCurrent()
        assertNull(vm.estado.value.error)
    }

    @Test fun elSelectorSabeSiLosCatalogosSiguenEnCamino() = runTest(dispatcher) {
        usarBusqueda(); repos.esperaCatalogos = CompletableDeferred()
        elegirBuscando(true, "mirador")
        assertTrue(vm.estado.value.cargandoRegiones)

        // También al fallar deja de estar en camino.
        repos.errorCatalogos = ErrorApp.CatalogosNoDisponibles
        repos.esperaCatalogos!!.complete(Unit); runCurrent()
        assertFalse(vm.estado.value.cargandoRegiones)

        repos.errorCatalogos = null; repos.esperaCatalogos = CompletableDeferred()
        vm.cargarRegiones(); runCurrent()
        assertTrue(vm.estado.value.cargandoRegiones)
        repos.esperaCatalogos!!.complete(Unit); runCurrent()
        assertFalse(vm.estado.value.cargandoRegiones); assertEquals(1, vm.estado.value.regiones.size)
    }
}
