/*
 * Comprueba los datos, la navegación y las acciones del viaje del conductor.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.viewmodel.conductor

import cl.belmontespa.myapplication.RelojMovil
import cl.belmontespa.myapplication.model.AppNavegacion
import cl.belmontespa.myapplication.model.CambioPendiente
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.FiltroViajes
import cl.belmontespa.myapplication.model.Inicio
import cl.belmontespa.myapplication.model.NuevaSolicitud
import cl.belmontespa.myapplication.model.NuevoPasajero
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Retraso
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.model.Viaje
import cl.belmontespa.myapplication.model.arqueo
import cl.belmontespa.myapplication.model.disponibleDesde
import cl.belmontespa.myapplication.model.pasajeroDePrueba
import cl.belmontespa.myapplication.model.retraso
import cl.belmontespa.myapplication.model.viajeDePrueba
import cl.belmontespa.myapplication.notificaciones.AvisoPush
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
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
class DetalleViajeViewModelTest {

    private val zona = ZoneId.of("America/Santiago")
    private val reloj = RelojMovil(LocalDateTime.of(2026, 10, 28, 12, 0), zona)
    private val viajes = DetalleDeViajeFalso()
    private val navegador = NavegadorFalso()
    private val avisos = MutableSharedFlow<AvisoPush>(extraBufferCapacity = 8)

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before
    // El hilo principal se sustituye por uno controlado: la prueba decide cuándo avanza el trabajo pendiente.
    fun prepararHilo() = Dispatchers.setMain(UnconfinedTestDispatcher())

    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After
    // Se devuelve el hilo principal a su estado anterior para no afectar las pruebas siguientes.
    fun soltarHilo() = Dispatchers.resetMain()

    private fun crear(folio: String = "TR-1042") =
        DetalleViajeViewModel(aplicacionFalsa(), viajes, reloj, navegador, avisos).also { it.cargar(folio) }

    private fun viaje(
        estado: EstadoViaje = EstadoViaje.ASIGNADO,
        minutosDesdeAhora: Long = 30,
        folio: String = "TR-1042",
        vararg pasajeros: String,
    ) = viajeDePrueba(
        fhAgenda = reloj.ahora.plusMinutes(minutosDesdeAhora),
        folio = folio,
        estado = estado,
        cantidadPasajeros = pasajeros.size.coerceAtLeast(1),
        correoConductor = "ireyes@ejemplo.cl",
        patenteMovil = "KXJR42",
        pasajeros = pasajeros.map { pasajeroDePrueba(it) },
    )

    @Test
    fun cargaElViajeYPideSuRefresco() {
        viajes.viaje.value = viaje()

        val vm = crear()

        val estado = vm.estado.value
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertFalse(estado.cargando)
        assertEquals("TR-1042", estado.viaje?.folio)
        assertNull(estado.error)
        assertEquals(listOf("TR-1042"), viajes.refrescados)
    }

    @Test
    fun cargarElMismoFolioDosVecesNoVuelveAPedirNada() {
        viajes.viaje.value = viaje()
        val vm = crear()

        vm.cargar("TR-1042")

        assertEquals(1, viajes.refrescados.size)
    }

    @Test
    fun unViajeQueNoEsDelConductorSeVeComoNoEncontrado() {
        viajes.viaje.value = null

        val vm = crear("TR-9999")

        assertNull(vm.estado.value.viaje)
        assertEquals(ErrorApp.NoEncontrado, vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun siElAdministradorLoReasignaConLaPantallaAbiertaDejaDeVerse() {
        viajes.viaje.value = viaje()
        val vm = crear()
        assertNull(vm.estado.value.error)

        viajes.viaje.value = null

        assertNull(vm.estado.value.viaje)
        assertEquals(ErrorApp.NoEncontrado, vm.estado.value.error)
        assertFalse(vm.estado.value.conControles)
    }

    @Test
    fun siElViajeVuelveAAparecerElNoEncontradoSeQuita() {
        viajes.viaje.value = null
        val vm = crear()
        assertEquals(ErrorApp.NoEncontrado, vm.estado.value.error)

        viajes.viaje.value = viaje()

        assertNull(vm.estado.value.error)
        assertEquals("TR-1042", vm.estado.value.viaje?.folio)
    }

    @Test
    fun laVentanaDeInicioAbreUnaHoraAntesYCierraUnaHoraDespuesConAmbosBordesIncluidos() {
        fun inicio(minutos: Long): Inicio {
            viajes.viaje.value = viaje(minutosDesdeAhora = minutos)
            return DetalleViajeViewModel(aplicacionFalsa(), viajes, reloj, navegador).also { it.cargar("TR-1042") }.estado.value.inicio
        }

        assertEquals(Inicio.ANTES_DE_LA_VENTANA, inicio(61))
        assertEquals(Inicio.HABILITADO, inicio(60))
        assertEquals(Inicio.HABILITADO, inicio(0))
        assertEquals(Inicio.HABILITADO, inicio(-60))
        assertEquals(Inicio.VENCIDO, inicio(-61))
    }

    @Test
    fun antesDeLaVentanaDiceDesdeQueHoraSeHabilita() {
        viajes.viaje.value = viaje(minutosDesdeAhora = 360)

        val estado = crear().estado.value

        assertEquals(reloj.ahora.plusMinutes(300), estado.disponibleDesde)
        assertFalse(estado.puedeIniciar)
    }

    @Test
    fun dentroDeLaVentanaIniciarEstaHabilitadoYNoHayPista() {
        viajes.viaje.value = viaje(minutosDesdeAhora = 30)

        val estado = crear().estado.value

        assertTrue(estado.puedeIniciar)
        assertNull(estado.disponibleDesde)
    }

    @Test
    fun vencidoNoSePuedeIniciar() {
        viajes.viaje.value = viaje(minutosDesdeAhora = -120)

        val estado = crear().estado.value

        assertEquals(Inicio.VENCIDO, estado.inicio)
        assertFalse(estado.puedeIniciar)
        assertEquals(Retraso.VENCIDO, estado.retraso)
        assertNull(estado.disponibleDesde)
    }

    @Test
    fun atrasadoPeroDentroDeLaVentanaSiSePuedeIniciar() {
        viajes.viaje.value = viaje(minutosDesdeAhora = -30)

        val estado = crear().estado.value

        assertEquals(Retraso.ATRASADO, estado.retraso)
        assertTrue(estado.puedeIniciar)
    }

    @Test
    fun losControlesDependenDelEstadoDelViaje() {
        data class Esperado(val controles: Boolean, val iniciar: Boolean, val finalizar: Boolean, val rechazar: Boolean)

        val esperados = mapOf(
            EstadoViaje.ASIGNADO to Esperado(controles = true, iniciar = true, finalizar = false, rechazar = true),
            EstadoViaje.EN_CURSO to Esperado(controles = true, iniciar = false, finalizar = true, rechazar = false),
            EstadoViaje.FINALIZADO to Esperado(controles = false, iniciar = false, finalizar = false, rechazar = false),
            EstadoViaje.CANCELADO to Esperado(controles = false, iniciar = false, finalizar = false, rechazar = false),
            EstadoViaje.PENDIENTE to Esperado(controles = false, iniciar = false, finalizar = false, rechazar = false),
        )

        esperados.forEach { (estadoViaje, esperado) ->
            viajes.viaje.value = viaje(estado = estadoViaje, minutosDesdeAhora = 10)
            val estado = DetalleViajeViewModel(aplicacionFalsa(), viajes, reloj, navegador).also { it.cargar("TR-1042") }.estado.value
            val real = Esperado(estado.conControles, estado.puedeIniciar, estado.puedeFinalizar, estado.puedeRechazar)
            assertEquals(estadoViaje.name, esperado, real)
        }
    }

    @Test
    fun alIniciarseElViajeLosControlesCambianSinRecargar() {
        viajes.viaje.value = viaje(estado = EstadoViaje.ASIGNADO, minutosDesdeAhora = 10)
        val vm = crear()
        assertTrue(vm.estado.value.puedeIniciar)
        assertFalse(vm.estado.value.puedeFinalizar)
        val refrescos = viajes.refrescados.size

        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO, minutosDesdeAhora = 10)

        assertFalse(vm.estado.value.puedeIniciar)
        assertTrue(vm.estado.value.puedeFinalizar)
        assertFalse(vm.estado.value.puedeRechazar)
        assertEquals(refrescos, viajes.refrescados.size)
    }

    @Test
    fun elArqueoSeActualizaCuandoUnPasajeroAborda() {
        viajes.viaje.value = viaje(minutosDesdeAhora = 10, pasajeros = arrayOf("Constanza Ríos", "Tomás Vidal"))
        val vm = crear()
        assertEquals(0, vm.estado.value.arqueo?.abordaron)
        assertEquals(listOf("Constanza Ríos", "Tomás Vidal"), vm.estado.value.arqueo?.faltan)

        viajes.viaje.value = viajes.viaje.value!!.copy(
            pasajeros = listOf(pasajeroDePrueba("Constanza Ríos", reloj.ahora), pasajeroDePrueba("Tomás Vidal")),
        )

        assertEquals(1, vm.estado.value.arqueo?.abordaron)
        assertEquals(listOf("Tomás Vidal"), vm.estado.value.arqueo?.faltan)
    }

    @Test
    fun unViajeFinalizadoConservaSuArqueoYUnoCanceladoNoLoTiene() {
        viajes.viaje.value = viaje(estado = EstadoViaje.FINALIZADO, pasajeros = arrayOf("Constanza Ríos", "Tomás Vidal"))
        val vm = crear()
        assertEquals(listOf("Constanza Ríos", "Tomás Vidal"), vm.estado.value.arqueo?.faltan)

        viajes.viaje.value = viaje(estado = EstadoViaje.CANCELADO, pasajeros = arrayOf("Constanza Ríos", "Tomás Vidal"))

        assertNull(vm.estado.value.arqueo)
    }

    @Test
    fun alVolverAPrimerPlanoSeRecalculaLaVentana() {
        viajes.viaje.value = viaje(minutosDesdeAhora = 90)
        val vm = crear()
        assertEquals(Inicio.ANTES_DE_LA_VENTANA, vm.estado.value.inicio)

        reloj.ahora = reloj.ahora.plusMinutes(40)
        assertEquals(Inicio.ANTES_DE_LA_VENTANA, vm.estado.value.inicio)
        vm.alVolverAPrimerPlano()

        assertEquals(Inicio.HABILITADO, vm.estado.value.inicio)
        assertNull(vm.estado.value.disponibleDesde)
    }

    @Test
    fun finalizarPideConfirmacionYLlamaAFinalizado() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()

        vm.pedirFinalizar()
        assertTrue(vm.estado.value.confirmandoFin)
        assertTrue(viajes.estados.isEmpty())
        vm.confirmarFinalizar()

        assertEquals(listOf("TR-1042" to EstadoViaje.FINALIZADO), viajes.estados)
        assertFalse(vm.estado.value.confirmandoFin)
        assertFalse(vm.estado.value.enviando)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun descartarLaConfirmacionNoFinalizaNada() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()
        vm.pedirFinalizar()

        vm.descartarFinalizar()

        assertFalse(vm.estado.value.confirmandoFin)
        assertTrue(viajes.estados.isEmpty())
    }

    @Test
    fun soloSePuedeFinalizarUnViajeEnCurso() {
        viajes.viaje.value = viaje(estado = EstadoViaje.ASIGNADO)
        val vm = crear()

        vm.pedirFinalizar()
        vm.confirmarFinalizar()

        assertFalse(vm.estado.value.confirmandoFin)
        assertTrue(viajes.estados.isEmpty())
    }

    @Test
    fun unSegundoToqueMientrasFinalizaNoDuplicaElEnvio() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()
        // Esta señal permite detener y liberar una respuesta para comprobar qué ocurre durante un envío lento.
        val respuesta = CompletableDeferred<Resultado<Unit>>()
        viajes.respuestaEstado = { respuesta.await() }

        vm.pedirFinalizar()
        vm.confirmarFinalizar()
        assertTrue(vm.estado.value.enviando)
        assertFalse(vm.estado.value.puedeFinalizar)
        vm.pedirFinalizar()
        vm.confirmarFinalizar()
        respuesta.complete(Resultado.Exito(Unit))

        assertEquals(1, viajes.estados.size)
        assertFalse(vm.estado.value.enviando)
    }

    @Test
    fun unConflictoAlFinalizarMuestraElMensajeYVuelveAPedirElViaje() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()
        val refrescos = viajes.refrescados.size
        viajes.respuestaEstado = { Resultado.Fallo(ErrorApp.Conflicto("El viaje cambió de estado. Actualiza el detalle.")) }

        vm.pedirFinalizar()
        vm.confirmarFinalizar()

        assertEquals(ErrorApp.Conflicto("El viaje cambió de estado. Actualiza el detalle."), vm.estado.value.error)
        assertFalse(vm.estado.value.enviando)
        assertTrue(viajes.refrescados.size > refrescos)
    }

    @Test
    fun unFalloDeConexionAlFinalizarMuestraElErrorSinRecargar() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()
        val refrescos = viajes.refrescados.size
        viajes.respuestaEstado = { Resultado.Fallo(ErrorApp.SinConexion) }

        vm.pedirFinalizar()
        vm.confirmarFinalizar()

        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertEquals(refrescos, viajes.refrescados.size)
        assertTrue(vm.estado.value.puedeFinalizar)
    }

    @Test
    fun unCambioEnColaNoSeMuestraComoConfirmadoNiComoError() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()
        viajes.respuestaEstado = { Resultado.Encolado }

        vm.pedirFinalizar()
        vm.confirmarFinalizar()

        assertNull(vm.estado.value.error)
        assertFalse(vm.estado.value.enviando)
        assertTrue(vm.estado.value.sinConexion)
        assertEquals(EstadoViaje.EN_CURSO, vm.estado.value.viaje?.estado)
    }

    @Test
    fun conUnInicioPendienteSeHabilitaFinalizarYNoSePuedeIniciarDeNuevo() {
        viajes.viaje.value = viaje(minutosDesdeAhora = -30)
        val vm = crear()
        assertEquals(Retraso.ATRASADO, vm.estado.value.retraso)
        assertTrue(vm.estado.value.puedeIniciar)

        viajes.viaje.value = viaje(minutosDesdeAhora = -30).copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO))

        val estado = vm.estado.value
        assertEquals(EstadoViaje.ASIGNADO, estado.viaje?.estado)
        assertNull(estado.retraso)
        assertEquals(Inicio.NO_APLICA, estado.inicio)
        assertTrue(estado.pendiente)
        assertFalse(estado.puedeIniciar)
        assertTrue(estado.puedeFinalizar)
        assertFalse(estado.puedeRechazar)
    }

    @Test
    fun conUnFinalizarPendienteYaNoQuedanControles() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO).copy(cambioPendiente = CambioPendiente(EstadoViaje.FINALIZADO))

        val estado = crear().estado.value

        assertTrue(estado.pendiente)
        assertFalse(estado.conControles)
        assertFalse(estado.puedeFinalizar)
    }

    @Test
    fun unCambioEnConflictoOcultaLosControlesYSePuedeDescartar() {
        val conflicto = CambioPendiente(EstadoViaje.EN_CURSO, enConflicto = true, mensajeError = "El viaje fue cancelado.")
        viajes.viaje.value = viaje().copy(cambioPendiente = conflicto)
        val vm = crear()

        assertTrue(vm.estado.value.enConflicto)
        assertFalse(vm.estado.value.pendiente)
        assertFalse(vm.estado.value.conControles)
        assertFalse(vm.estado.value.puedeIniciar)

        vm.descartarCambio()

        assertEquals(listOf("TR-1042"), viajes.descartados)
        assertFalse(vm.estado.value.enviando)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun descartarSinConflictoNoHaceNada() {
        viajes.viaje.value = viaje()
        val vm = crear()

        vm.descartarCambio()

        assertTrue(viajes.descartados.isEmpty())
    }

    @Test
    fun elBannerDeSinConexionSoloApareceConUnCambioPendiente() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()
        viajes.respuestaEstado = { Resultado.Encolado }

        vm.pedirFinalizar()
        vm.confirmarFinalizar()
        assertTrue(vm.estado.value.sinConexion)
        assertFalse(vm.estado.value.bannerSinConexion)

        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO).copy(cambioPendiente = CambioPendiente(EstadoViaje.FINALIZADO))
        assertTrue(vm.estado.value.bannerSinConexion)
    }

    @Test
    fun alSincronizarseElCambioPendienteDesapareceElAvisoDeSinConexion() {
        viajes.viaje.value = viaje().copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO))
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)
        val vm = crear()
        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertTrue(vm.estado.value.sinConexion)

        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)

        assertNull(vm.estado.value.error)
        assertFalse(vm.estado.value.sinConexion)
    }

    @Test
    fun alPasarElCambioAConflictoDesapareceElAvisoDeSinConexion() {
        viajes.viaje.value = viaje().copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO))
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)
        val vm = crear()
        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)

        viajes.viaje.value = viaje(estado = EstadoViaje.CANCELADO)
            .copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO, enConflicto = true, mensajeError = "No se puede"))

        assertNull(vm.estado.value.error)
        assertFalse(vm.estado.value.sinConexion)
        assertTrue(vm.estado.value.enConflicto)
    }

    @Test
    fun alSincronizarseUnOtroErrorNoSeBorra() {
        viajes.viaje.value = viaje().copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO))
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.Inesperado)
        val vm = crear()

        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)

        assertEquals(ErrorApp.Inesperado, vm.estado.value.error)
    }

    @Test
    fun unRefrescoExitosoApagaElIndicadorDeSinConexion() {
        viajes.viaje.value = viaje()
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)
        val vm = crear()
        assertTrue(vm.estado.value.sinConexion)

        viajes.resultadoRefresco = Resultado.Exito(Unit)
        vm.actualizar()

        assertFalse(vm.estado.value.sinConexion)
    }

    @Test
    fun rechazarExigeUnMotivoYMuestraSuErrorBajoElCampo() {
        viajes.viaje.value = viaje()
        val vm = crear()
        vm.pedirRechazo()
        assertTrue(vm.estado.value.rechazando)
        assertTrue(vm.estado.value.puedeConfirmarRechazo)

        vm.confirmarRechazo()
        assertEquals(mapOf("motivo" to "Es obligatorio."), vm.estado.value.errores)

        vm.escribirMotivo("   ")
        assertTrue(vm.estado.value.errores.isEmpty())
        vm.confirmarRechazo()

        assertEquals(mapOf("motivo" to "Es obligatorio."), vm.estado.value.errores)
        assertTrue(viajes.rechazos.isEmpty())
        assertTrue(vm.estado.value.rechazando)
        assertFalse(vm.estado.value.enviando)
    }

    @Test
    fun unMotivoDeMenosDeCincoOMasDeDoscientosCaracteresNoSeEnvia() {
        viajes.viaje.value = viaje()
        val vm = crear()
        vm.pedirRechazo()

        for (motivo in listOf("abcd", "  abcd  ", "x".repeat(201))) {
            vm.escribirMotivo(motivo)
            vm.confirmarRechazo()
            assertEquals(mapOf("motivo" to "Debe tener entre 5 y 200 caracteres."), vm.estado.value.errores)
            assertTrue(vm.estado.value.rechazando)
        }
        assertTrue(viajes.rechazos.isEmpty())

        vm.escribirMotivo("x".repeat(200))
        vm.confirmarRechazo()

        assertEquals(listOf("TR-1042" to "x".repeat(200)), viajes.rechazos)
        assertTrue(vm.estado.value.rechazado)
    }

    @Test
    fun descartarElDialogoQuitaElErrorYConservaLoEscrito() {
        viajes.viaje.value = viaje()
        val vm = crear()
        vm.pedirRechazo()
        vm.escribirMotivo("abc")
        vm.confirmarRechazo()
        assertTrue(vm.estado.value.errores.isNotEmpty())

        vm.descartarRechazo()
        vm.pedirRechazo()

        assertTrue(vm.estado.value.errores.isEmpty())
        assertEquals("abc", vm.estado.value.motivo)
    }

    @Test
    fun unaValidacionDelServidorVuelveAlDialogoConElErrorDelCampo() {
        viajes.viaje.value = viaje()
        val vm = crear()
        viajes.respuestaRechazo = {
            Resultado.Fallo(ErrorApp.Validacion(mapOf("motivo" to "Debe tener entre 5 y 200 caracteres.", "otro" to "No vale.")))
        }

        vm.pedirRechazo()
        vm.escribirMotivo("Vehículo con falla")
        vm.confirmarRechazo()

        assertTrue(vm.estado.value.rechazando)
        assertFalse(vm.estado.value.rechazado)
        assertFalse(vm.estado.value.enviando)
        assertEquals(mapOf("motivo" to "Debe tener entre 5 y 200 caracteres."), vm.estado.value.errores)
        assertEquals(ErrorApp.Validacion(mapOf("otro" to "No vale.")), vm.estado.value.error)
        assertEquals("Vehículo con falla", vm.estado.value.motivo)
    }

    @Test
    fun unConflictoAlRechazarCierraElDialogoMuestraElErrorYVuelveAPedirElViaje() {
        viajes.viaje.value = viaje()
        val vm = crear()
        val pedidos = viajes.refrescados.size
        viajes.respuestaRechazo = { Resultado.Fallo(ErrorApp.Conflicto("El viaje ya no se puede rechazar.")) }

        vm.pedirRechazo()
        vm.escribirMotivo("Vehículo con falla")
        vm.confirmarRechazo()

        assertEquals(ErrorApp.Conflicto("El viaje ya no se puede rechazar."), vm.estado.value.error)
        assertFalse(vm.estado.value.rechazando)
        assertFalse(vm.estado.value.rechazado)
        assertTrue(vm.estado.value.errores.isEmpty())
        assertEquals(pedidos + 1, viajes.refrescados.size)
    }

    @Test
    fun rechazarEnviaElMotivoSinEspaciosYVuelveAMisViajes() {
        viajes.viaje.value = viaje()
        val vm = crear()

        vm.pedirRechazo()
        vm.escribirMotivo("  Vehículo con falla  ")
        vm.confirmarRechazo()

        assertEquals(listOf("TR-1042" to "Vehículo con falla"), viajes.rechazos)
        assertTrue(vm.estado.value.rechazado)
        assertFalse(vm.estado.value.rechazando)
        assertFalse(vm.estado.value.enviando)
        assertEquals("", vm.estado.value.motivo)
    }

    @Test
    fun soloSePuedeRechazarUnViajeAsignado() {
        viajes.viaje.value = viaje(estado = EstadoViaje.EN_CURSO)
        val vm = crear()

        vm.pedirRechazo()

        assertFalse(vm.estado.value.rechazando)
    }

    @Test
    fun siRechazarFallaElMotivoSeConservaYElErrorSeMuestra() {
        viajes.viaje.value = viaje()
        val vm = crear()
        viajes.respuestaRechazo = { Resultado.Fallo(ErrorApp.SinConexion) }

        vm.pedirRechazo()
        vm.escribirMotivo("Vehículo con falla")
        vm.confirmarRechazo()

        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertFalse(vm.estado.value.rechazado)
        assertFalse(vm.estado.value.rechazando)
        assertEquals("Vehículo con falla", vm.estado.value.motivo)

        viajes.respuestaRechazo = { Resultado.Exito(Unit) }
        vm.pedirRechazo()
        vm.confirmarRechazo()

        assertTrue(vm.estado.value.rechazado)
        assertEquals(2, viajes.rechazos.size)
    }

    @Test
    fun unSegundoToqueMientrasRechazaNoDuplicaElEnvio() {
        viajes.viaje.value = viaje()
        val vm = crear()
        val respuesta = CompletableDeferred<Resultado<Unit>>()
        viajes.respuestaRechazo = { respuesta.await() }

        vm.pedirRechazo()
        vm.escribirMotivo("Vehículo con falla")
        vm.confirmarRechazo()
        vm.pedirRechazo()
        vm.confirmarRechazo()
        respuesta.complete(Resultado.Exito(Unit))

        assertEquals(1, viajes.rechazos.size)
    }

    @Test
    fun unFalloAlPedirElViajeSeMuestraSinBorrarLoYaCargado() {
        viajes.viaje.value = viaje()
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)

        val vm = crear()

        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
        assertEquals("TR-1042", vm.estado.value.viaje?.folio)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun reintentarLimpiaElErrorYVuelveAPedirElViaje() {
        viajes.viaje.value = viaje()
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)
        val vm = crear()

        viajes.resultadoRefresco = Resultado.Exito(Unit)
        vm.actualizar()

        assertNull(vm.estado.value.error)
        assertEquals(2, viajes.refrescados.size)
    }

    @Test
    fun unFalloAlLeerElViajeEsUnErrorInesperadoQueReintentarRecupera() {
        viajes.viaje.value = viaje()
        viajes.falla = true
        val vm = crear()
        assertEquals(ErrorApp.Inesperado, vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)

        viajes.falla = false
        vm.actualizar()

        assertNull(vm.estado.value.error)
        assertEquals("TR-1042", vm.estado.value.viaje?.folio)
    }

    private val origen = Ubicacion("Aeropuerto A. Merino Benítez", "Pudahuel", "Metropolitana de Santiago", -33.393, -70.786)
    private val destino = Ubicacion("Av. Apoquindo 5400", "Las Condes", "Metropolitana de Santiago", -33.41, -70.57)

    private fun conRuta(estado: EstadoViaje = EstadoViaje.ASIGNADO) = viaje(estado = estado).copy(origen = origen, destino = destino)

    @Test
    fun sinAplicacionesDeNavegacionAvisaYNoAbreNada() {
        viajes.viaje.value = conRuta()
        val vm = crear()

        vm.navegar()

        assertTrue(vm.estado.value.sinAppDeNavegacion)
        assertNull(vm.estado.value.opcionesDeNavegacion)
        assertTrue(navegador.abiertas.isEmpty())
    }

    @Test
    fun conUnaSolaAplicacionLaAbreDirectoAlOrigenSinPreguntar() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.WAZE)
        val vm = crear()

        vm.navegar()

        assertEquals(listOf(AppNavegacion.WAZE to origen), navegador.abiertas)
        assertNull(vm.estado.value.opcionesDeNavegacion)
        assertFalse(vm.estado.value.sinAppDeNavegacion)
    }

    @Test
    fun conElViajeEnCursoNavegaAlDestino() {
        viajes.viaje.value = conRuta(EstadoViaje.EN_CURSO)
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS)
        val vm = crear()

        vm.navegar()

        assertEquals(listOf(AppNavegacion.GOOGLE_MAPS to destino), navegador.abiertas)
    }

    @Test
    fun conUnInicioPendienteNavegaAlDestino() {
        viajes.viaje.value = conRuta().copy(cambioPendiente = CambioPendiente(EstadoViaje.EN_CURSO))
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS)

        crear().navegar()

        assertEquals(listOf(AppNavegacion.GOOGLE_MAPS to destino), navegador.abiertas)
    }

    @Test
    fun conVariasAplicacionesPreguntaConCualSinAbrirNada() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        val vm = crear()

        vm.navegar()

        assertEquals(listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE), vm.estado.value.opcionesDeNavegacion)
        assertTrue(navegador.abiertas.isEmpty())
    }

    @Test
    fun elegirAbreLaAplicacionConLaRutaYCierraLaHoja() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        val vm = crear()
        vm.navegar()

        vm.elegir(AppNavegacion.WAZE)

        assertEquals(listOf(AppNavegacion.WAZE to origen), navegador.abiertas)
        assertNull(vm.estado.value.opcionesDeNavegacion)
        assertFalse(vm.estado.value.sinAppDeNavegacion)
    }

    @Test
    fun elegirUnaAplicacionQueNoEstaEnLaHojaSeIgnora() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS)
        val vm = crear()
        vm.mostrarOpciones()

        vm.elegir(AppNavegacion.WAZE)

        assertTrue(navegador.abiertas.isEmpty())
        assertEquals(listOf(AppNavegacion.GOOGLE_MAPS), vm.estado.value.opcionesDeNavegacion)
    }

    @Test
    fun elegirConLaHojaCerradaNoAbreNada() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        val vm = crear()

        vm.elegir(AppNavegacion.WAZE)

        assertTrue(navegador.abiertas.isEmpty())
    }

    @Test
    fun siLaAplicacionNoSePuedeAbrirSeAvisa() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.WAZE)
        navegador.puedeAbrir = false
        val vm = crear()

        vm.navegar()

        assertTrue(vm.estado.value.sinAppDeNavegacion)
        assertNull(vm.estado.value.opcionesDeNavegacion)
    }

    @Test
    fun laVarianteAbrirNavegacionMuestraLaHojaAunqueHayaUnaSolaYNoAbreNada() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS)
        val vm = crear()

        vm.mostrarOpciones()

        assertEquals(listOf(AppNavegacion.GOOGLE_MAPS), vm.estado.value.opcionesDeNavegacion)
        assertTrue(navegador.abiertas.isEmpty())
    }

    @Test
    fun laVarianteAbrirNavegacionSinAplicacionesAvisa() {
        viajes.viaje.value = conRuta()
        val vm = crear()

        vm.mostrarOpciones()

        assertNull(vm.estado.value.opcionesDeNavegacion)
        assertTrue(vm.estado.value.sinAppDeNavegacion)
    }

    @Test
    fun unViajeSinRutaNoNavegaNiMuestraLaHoja() {
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        for (estadoViaje in listOf(EstadoViaje.PENDIENTE, EstadoViaje.FINALIZADO, EstadoViaje.CANCELADO)) {
            viajes.viaje.value = conRuta(estadoViaje)
            val vm = DetalleViajeViewModel(aplicacionFalsa(), viajes, reloj, navegador).also { it.cargar("TR-1042") }

            vm.navegar()
            vm.mostrarOpciones()

            assertNull(estadoViaje.name, vm.estado.value.opcionesDeNavegacion)
            assertFalse(estadoViaje.name, vm.estado.value.sinAppDeNavegacion)
        }
        assertTrue(navegador.abiertas.isEmpty())
    }

    @Test
    fun laHojaYElAvisoSeCierranSiElViajeYaNoTieneRuta() {
        viajes.viaje.value = conRuta(EstadoViaje.EN_CURSO)
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        val vm = crear()
        vm.navegar()
        assertEquals(2, vm.estado.value.opcionesDeNavegacion?.size)

        viajes.viaje.value = conRuta(EstadoViaje.FINALIZADO)

        assertNull(vm.estado.value.opcionesDeNavegacion)
        assertFalse(vm.estado.value.sinAppDeNavegacion)
    }

    @Test
    fun siElViajeDesapareceLaHojaSeCierra() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        val vm = crear()
        vm.navegar()

        viajes.viaje.value = null

        assertNull(vm.estado.value.opcionesDeNavegacion)
    }

    @Test
    fun siElViajeEmpiezaConLaHojaAbiertaSeNavegaAlDestino() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        val vm = crear()
        vm.navegar()

        viajes.viaje.value = conRuta(EstadoViaje.EN_CURSO)
        vm.elegir(AppNavegacion.GOOGLE_MAPS)

        assertEquals(listOf(AppNavegacion.GOOGLE_MAPS to destino), navegador.abiertas)
    }

    @Test
    fun unNuevoIntentoReemplazaElAvisoAnterior() {
        viajes.viaje.value = conRuta()
        val vm = crear()
        vm.navegar()
        assertTrue(vm.estado.value.sinAppDeNavegacion)

        navegador.disponibles = listOf(AppNavegacion.WAZE)
        vm.navegar()

        assertFalse(vm.estado.value.sinAppDeNavegacion)
        assertEquals(listOf(AppNavegacion.WAZE to origen), navegador.abiertas)
    }

    @Test
    fun cerrarLaHojaLaDejaCerrada() {
        viajes.viaje.value = conRuta()
        navegador.disponibles = listOf(AppNavegacion.GOOGLE_MAPS, AppNavegacion.WAZE)
        val vm = crear()
        vm.navegar()

        vm.cerrarOpciones()

        assertNull(vm.estado.value.opcionesDeNavegacion)
        assertTrue(navegador.abiertas.isEmpty())
    }

    @Test
    fun unViajeQueAunNoEstaEnRoomSeVeCargandoHastaQueLlegaDelServidor() {
        viajes.esperaRefresco = CompletableDeferred()

        val vm = crear()

        assertTrue(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
        assertNull(vm.estado.value.viaje)

        viajes.viaje.value = viaje()
        viajes.esperaRefresco?.complete(Unit)

        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
        assertEquals("TR-1042", vm.estado.value.viaje?.folio)
    }

    @Test
    fun siElServidorNoLoTieneSeVeNoEncontradoAlTerminarElRefresco() {
        viajes.esperaRefresco = CompletableDeferred()
        val vm = crear("TR-9999")
        assertTrue(vm.estado.value.cargando)

        viajes.esperaRefresco?.complete(Unit)

        assertFalse(vm.estado.value.cargando)
        assertEquals(ErrorApp.NoEncontrado, vm.estado.value.error)
    }

    @Test
    fun siElRefrescoFallaMientrasNoHayViajeSeMuestraEseError() {
        viajes.esperaRefresco = CompletableDeferred()
        viajes.resultadoRefresco = Resultado.Fallo(ErrorApp.SinConexion)
        val vm = crear()

        viajes.esperaRefresco?.complete(Unit)

        assertFalse(vm.estado.value.cargando)
        assertEquals(ErrorApp.SinConexion, vm.estado.value.error)
    }

    @Test
    fun unAvisoDeEsteViajeLoVuelveAPedirAlServidor() {
        viajes.viaje.value = viaje()
        val vm = crear()

        avisos.tryEmit(AvisoPush.desde("VIAJE", "TR-1042"))

        assertEquals(listOf("TR-1042", "TR-1042"), viajes.refrescados)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun unAvisoDeOtroViajeOSinFolioNoRecargaEstaPantalla() {
        viajes.viaje.value = viaje()
        crear()

        avisos.tryEmit(AvisoPush.desde("VIAJE", "TR-1099"))
        avisos.tryEmit(AvisoPush.desde("CUENTAS", null))

        assertEquals(listOf("TR-1042"), viajes.refrescados)
    }
}

private class DetalleDeViajeFalso : ViajeRepository(soporteVacio()) {
    val viaje = MutableStateFlow<Viaje?>(null)
    val refrescados = mutableListOf<String>()
    val estados = mutableListOf<Pair<String, EstadoViaje>>()
    val rechazos = mutableListOf<Pair<String, String>>()
    val descartados = mutableListOf<String>()
    var resultadoRefresco: Resultado<Unit> = Resultado.Exito(Unit)
    var respuestaEstado: suspend () -> Resultado<Unit> = { Resultado.Exito(Unit) }
    var respuestaRechazo: suspend () -> Resultado<Unit> = { Resultado.Exito(Unit) }
    var esperaRefresco: CompletableDeferred<Unit>? = null
    var falla = false

    override fun observarViaje(folio: String): Flow<Viaje?> {
        if (falla) return flow { throw IOException("sin acceso a los datos") }
        return viaje
    }

    override suspend fun refrescarViaje(folio: String): Resultado<Unit> {
        refrescados += folio
        esperaRefresco?.await()
        return resultadoRefresco
    }

    override suspend fun cambiarEstado(folio: String, estado: EstadoViaje): Resultado<Unit> {
        estados += folio to estado
        return respuestaEstado()
    }

    override suspend fun rechazar(folio: String, motivo: String): Resultado<Unit> {
        rechazos += folio to motivo
        return respuestaRechazo()
    }

    override suspend fun descartarCambio(folio: String): Resultado<Unit> {
        descartados += folio
        return Resultado.Exito(Unit)
    }

    override fun observarViajes(filtro: FiltroViajes): Flow<List<Viaje>> = sinUso()
    override suspend fun refrescarViajes(filtro: FiltroViajes): Resultado<Unit> = sinUso()
    override suspend fun crearSolicitud(solicitud: NuevaSolicitud): Resultado<String> = sinUso()
    override suspend fun agregarPasajero(folio: String, pasajero: NuevoPasajero): Resultado<Unit> = sinUso()
    override suspend fun asignar(folio: String, correoConductor: String, patente: String): Resultado<Unit> = sinUso()
    override suspend fun cancelar(folio: String, motivo: String?, montoReembolso: Int?): Resultado<Unit> = sinUso()
}

private fun sinUso(): Nothing = throw UnsupportedOperationException("Esta prueba no usa esa operación")
