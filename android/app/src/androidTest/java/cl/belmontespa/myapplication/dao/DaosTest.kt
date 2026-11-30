/*
 * Comprueba las lecturas, escrituras y relaciones de la base local Room.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.myapplication.dao

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.belmontespa.myapplication.database.AppDatabase
import cl.belmontespa.myapplication.model.HabilitacionEntity
import cl.belmontespa.myapplication.model.MovilEntity
import cl.belmontespa.myapplication.model.OperacionPendienteEntity
import cl.belmontespa.myapplication.model.PasajeroEntity
import cl.belmontespa.myapplication.model.UsuarioEntity
import cl.belmontespa.myapplication.model.ViajeEntity
import cl.belmontespa.myapplication.model.ViajePasajeroEntity
import cl.belmontespa.myapplication.util.Hashes
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaosTest {

    private lateinit var db: AppDatabase

    // Antes de cada caso prepara los objetos y ajustes que necesita esta prueba.
    @Before
    fun crearBase() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).build()
    }

    // Después de cada caso restaura los ajustes y libera los recursos para no afectar al siguiente.
    @After
    fun cerrarBase() = db.close()

    @Test
    // Espera aquí a que termine la operación suspendida; así la preparación o la comprobación queda completa.
    fun laPkRechazaUnCorreoRepetido() = runBlocking {
        db.usuarioDao().insertar(usuario("ireyes@belmontespa.cl"))
        val error = runCatching { db.usuarioDao().insertar(usuario("ireyes@belmontespa.cl")) }.exceptionOrNull()
        // Estas comprobaciones comparan el resultado con lo esperado y detienen la prueba si no coincide.
        assertTrue(error is SQLiteConstraintException)
    }

    @Test
    fun laUqRechazaUnCodigoDeAbordajeRepetido() = runBlocking {
        db.movilDao().insertar(movil("KXJR42", "7F3A9C21B04E58D6"))
        val error = runCatching { db.movilDao().insertar(movil("LPHT17", "7F3A9C21B04E58D6")) }.exceptionOrNull()
        assertTrue(error is SQLiteConstraintException)
    }

    @Test
    fun laFkRechazaUnaHabilitacionDeUnVehiculoInexistente() = runBlocking {
        db.usuarioDao().insertar(usuario("ireyes@belmontespa.cl"))
        val error = runCatching {
            db.habilitacionDao().insertar(HabilitacionEntity("ZZZZ99", "ireyes@belmontespa.cl"))
        }.exceptionOrNull()
        assertTrue(error is SQLiteConstraintException)
    }

    @Test
    fun unaHabilitacionRepetidaSeIgnoraSinDuplicar() = runBlocking {
        db.usuarioDao().insertar(usuario("ireyes@belmontespa.cl"))
        db.movilDao().insertar(movil("KXJR42", "7F3A9C21B04E58D6"))
        db.habilitacionDao().insertar(HabilitacionEntity("KXJR42", "ireyes@belmontespa.cl"))
        assertEquals(-1L, db.habilitacionDao().insertar(HabilitacionEntity("KXJR42", "ireyes@belmontespa.cl")))
        assertEquals(1, db.habilitacionDao().observarDelMovil("KXJR42").first().size)
    }

    @Test
    fun borrarUnViajeBorraSusPasajerosEnCascada() = runBlocking {
        guardarViaje(1042, pasajeros = listOf("Constanza Ríos", "Tomás Vidal"))
        db.viajeDao().borrar("TR-1042")
        assertTrue(db.viajePasajeroDao().obtenerDelViaje("TR-1042").isEmpty())
        assertEquals(2, db.pasajeroDao().observarTodos().first().size)
    }

    @Test
    fun observarEmiteElViajeConSusPasajerosAlGuardarlo() = runBlocking {
        // Inicia una operación que puede coincidir con otra; así se comprueba lo que ocurre antes de que ambas terminen.
        val siguiente = async { withTimeout(5_000) { db.viajeDao().observar("TR-1042").first { it != null } } }
        guardarViaje(1042, pasajeros = listOf("Constanza Ríos", "Tomás Vidal"))
        val viaje = siguiente.await()!!
        assertEquals("TR-1042", viaje.viaje.folio)
        assertEquals(setOf("Constanza Ríos", "Tomás Vidal"), viaje.pasajeros.map { it.pasajero.nombre }.toSet())
    }

    @Test
    fun unaTransaccionQueFallaNoGuardaNada() = runBlocking {
        val error = runCatching {
            db.viajeDao().guardarConPasajeros(
                viaje = viaje(1042),
                pasajeros = emptyList(),
                detalles = listOf(ViajePasajeroEntity("TR-1042", "sin-pasajero", null)),
            )
        }.exceptionOrNull()
        assertTrue(error is SQLiteConstraintException)
        assertNull(db.viajeDao().obtener("TR-1042"))
    }

    @Test
    fun laListaOrdenaSegunElEstado() = runBlocking {
        guardarViaje(1051, fhAgenda = "2026-09-25T09:00:00")
        guardarViaje(1047, fhAgenda = "2026-09-24T11:45:00")
        guardarViaje(1048, fhAgenda = "2026-09-24T11:45:00")
        val proximos = db.viajeDao().observarLista(null, null, "PENDIENTE", null, ascendente = true).first()
        assertEquals(listOf("TR-1047", "TR-1048", "TR-1051"), proximos.map { it.viaje.folio })
        val recientes = db.viajeDao().observarLista(null, null, null, null, ascendente = false).first()
        assertEquals(listOf("TR-1051", "TR-1048", "TR-1047"), recientes.map { it.viaje.folio })
    }

    @Test
    fun laAgendaDelConductorSumaSuEnCursoAnteriorYExcluyeLosCancelados() = runBlocking {
        val ivan = "ireyes@belmontespa.cl"
        guardarViaje(1049, estado = "ASIGNADO", fhAgenda = "2026-09-24T18:45:00", conductor = ivan)
        guardarViaje(1042, estado = "ASIGNADO", fhAgenda = "2026-09-24T14:30:00", conductor = ivan)
        guardarViaje(1040, estado = "EN_CURSO", fhAgenda = "2026-09-23T23:30:00", conductor = ivan)
        guardarViaje(1041, estado = "CANCELADO", fhAgenda = "2026-09-24T10:00:00", conductor = ivan)
        guardarViaje(1043, estado = "ASIGNADO", fhAgenda = "2026-09-24T16:00:00", conductor = "pmunoz@belmontespa.cl")

        val hoy = db.viajeDao().observarAgendaConductor(ivan, "2026-09-24", incluirEnCursoAnterior = true).first()
        assertEquals(listOf("TR-1040", "TR-1042", "TR-1049"), hoy.map { it.viaje.folio })

        val otroDia = db.viajeDao().observarAgendaConductor(ivan, "2026-09-24", incluirEnCursoAnterior = false).first()
        assertEquals(listOf("TR-1042", "TR-1049"), otroDia.map { it.viaje.folio })
    }

    @Test
    fun repetirElAbordajeNoCambiaLaHoraGuardada() = runBlocking {
        guardarViaje(1042, pasajeros = listOf("Tomás Vidal"))
        val dniHash = Hashes.documento("Tomás Vidal")
        assertEquals(1, db.viajePasajeroDao().marcarAbordaje("TR-1042", dniHash, "2026-09-24T14:05:00"))
        assertEquals(0, db.viajePasajeroDao().marcarAbordaje("TR-1042", dniHash, "2026-09-24T14:20:00"))
        assertEquals("2026-09-24T14:05:00", db.viajePasajeroDao().obtenerDelViaje("TR-1042").single().fhAbordaje)
    }

    @Test
    fun laColaSeConsultaPorCuentaViajeYEstado() = runBlocking {
        guardarViaje(1042)
        guardarViaje(1049)
        val cola = db.operacionPendienteDao()
        cola.insertar(operacion("a", "TR-1042", "ireyes@belmontespa.cl", 1, "PENDIENTE"))
        cola.insertar(operacion("b", "TR-1042", "ireyes@belmontespa.cl", 2, "CONFLICTO"))
        cola.insertar(operacion("c", "TR-1049", "IREYES@BELMONTESPA.CL", 3, "PENDIENTE"))
        cola.insertar(operacion("d", "TR-1049", "otra@belmontespa.cl", 4, "PENDIENTE"))

        assertEquals(listOf("a"), cola.pendientesDeLaCuenta("ireyes@belmontespa.cl").map { it.id })
        assertEquals(listOf("TR-1042"), cola.foliosEnConflicto("ireyes@belmontespa.cl"))
        assertEquals(2, cola.contarDelViaje("TR-1042"))
        assertEquals(3, cola.contarDeLaCuenta("ireyes@belmontespa.cl"))
        assertEquals(1, cola.contarDeOtraCuenta("ireyes@belmontespa.cl"))
        assertEquals(listOf("a", "b"), cola.observarDelViaje("TR-1042").first().map { it.id })
    }

    @Test
    fun borrarUnViajeConOperacionesPendientesExigeBorrarAntesLaCola() = runBlocking {
        guardarViaje(1042)
        db.operacionPendienteDao().insertar(operacion("a", "TR-1042", "ireyes@belmontespa.cl", 1, "PENDIENTE"))

        val error = runCatching { db.viajeDao().borrar("TR-1042") }.exceptionOrNull()
        assertTrue(error is SQLiteConstraintException)

        db.operacionPendienteDao().borrarDelViaje("TR-1042")
        db.viajeDao().borrar("TR-1042")
        assertNull(db.viajeDao().obtener("TR-1042"))
    }

    private fun operacion(id: String, folio: String, cuenta: String, creadoEn: Long, envio: String) =
        OperacionPendienteEntity(id, cuenta, folio, "EN_CURSO", creadoEn, envio, null)

    private suspend fun guardarViaje(
        folio: Int,
        estado: String = "PENDIENTE",
        fhAgenda: String = "2026-09-24T14:30:00",
        conductor: String? = null,
        pasajeros: List<String> = emptyList(),
    ) {
        val filas = pasajeros.map { PasajeroEntity(Hashes.documento(it), it) }
        db.viajeDao().guardarConPasajeros(
            viaje = viaje(folio, estado, fhAgenda, conductor, filas.size),
            pasajeros = filas,
            detalles = filas.map { ViajePasajeroEntity("TR-$folio", it.dniHash, null) },
        )
    }

    private fun usuario(correo: String) = UsuarioEntity(
        correo = correo,
        nombre = "Iván Reyes",
        telefono = null,
        rol = "CONDUCTOR",
        activo = true,
        estadoConductor = "DISPONIBLE",
        estadoSolicitante = null,
        razonSocial = null,
        rutEmpresa = null,
        fechaRegistro = "2026-06-01T09:00:00",
        passwordSha256 = null,
    )

    private fun movil(patente: String, codigo: String) =
        MovilEntity(patente, 4, null, true, "DISPONIBLE", codigo)

    private fun viaje(
        folio: Int,
        estado: String = "PENDIENTE",
        fhAgenda: String = "2026-09-24T14:30:00",
        conductor: String? = null,
        cantidadPasajeros: Int = 0,
    ) = ViajeEntity(
        folio = "TR-$folio",
        estado = estado,
        correoSolicitante = "crios@andesconsult.cl",
        nombreSolicitante = "Constanza Ríos",
        telefonoSolicitante = null,
        razonSocial = "Andes Consultores SpA",
        origenDireccion = "Aeropuerto Arturo Merino Benítez",
        origenComuna = "Pudahuel",
        origenRegion = "Metropolitana de Santiago",
        origenLatitud = -33.392975,
        origenLongitud = -70.785803,
        destinoDireccion = "Av. Apoquindo 5400",
        destinoComuna = "Las Condes",
        destinoRegion = "Metropolitana de Santiago",
        destinoLatitud = -33.411520,
        destinoLongitud = -70.575384,
        fhCreacion = "2026-09-20T10:05:00",
        fhAgenda = fhAgenda,
        fhAsignacion = null,
        fhInicio = null,
        fhFin = null,
        numeroVuelo = null,
        cantidadPasajeros = cantidadPasajeros,
        correoConductor = conductor,
        nombreConductor = null,
        patenteMovil = null,
        hashPago = null,
        estadoPago = null,
        motivo = null,
        folioCorrelativo = folio.toLong(),
        descargadoEn = 0,
    )
}
