package cl.belmontespa.myapplication.view.administrador

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoViaje
import cl.belmontespa.myapplication.model.arqueo
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.util.Formatos
import cl.belmontespa.myapplication.view.components.Accion
import cl.belmontespa.myapplication.view.components.ArqueoDeAbordaje
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.Bloque
import cl.belmontespa.myapplication.view.components.ContenedorPantalla
import cl.belmontespa.myapplication.view.components.Dato
import cl.belmontespa.myapplication.view.components.EstadoChip
import cl.belmontespa.myapplication.view.components.EstiloChip
import cl.belmontespa.myapplication.view.components.ResumenPago
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.view.components.VerMapaViaje
import cl.belmontespa.myapplication.view.components.estiloChip
import cl.belmontespa.myapplication.view.components.etiqueta
import cl.belmontespa.myapplication.view.components.rememberAhora
import cl.belmontespa.myapplication.view.components.sinNadaGuardado
import cl.belmontespa.myapplication.viewmodel.administrador.DetalleSolicitudAdminViewModel

// Muestra viaje, abordajes y pago y ofrece asignar, reasignar o cancelar según su estado y horario.
@Composable
fun DetalleSolicitudAdminScreen(
    pantalla: PantallaDemo,
    folio: String,
    onNavegar: (PantallaDemo, String) -> Unit,
    onVolver: () -> Unit,
    onSinAcceso: (ErrorApp) -> Unit,
    viewModel: DetalleSolicitudAdminViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(folio) { viewModel.cargar(folio) }
    // Si el viaje ya no es de esta cuenta o ya no existe, no hay nada que mostrar: se vuelve a la lista.
    LaunchedEffect(estado.sinAcceso) { estado.sinAcceso?.let(onSinAcceso) }
    // El reloj se actualiza mientras se ve la pantalla para no dejar habilitada una acción vencida.
    val ahora = rememberAhora(viewModel::ahora)
    ContenedorPantalla(
        titulo = stringResource(pantalla.titulo),
        cargando = estado.cargando,
        modificado = false,
        onVolver = onVolver,
        error = if (estado.viaje == null) estado.error?.sinNadaGuardado() else estado.error,
        onReintentar = viewModel::reintentar,
        actualizando = estado.actualizando,
        onDeslizar = viewModel::reintentar,
    ) {
        val viaje = estado.viaje ?: return@ContenedorPantalla
        val editable = viaje.estado == EstadoViaje.PENDIENTE || viaje.estado == EstadoViaje.ASIGNADO
        val vencido = editable && ahora.isAfter(viaje.fhAgenda.plusHours(1))
        Dato(R.string.campo_folio, viaje.folio)
        EstadoChip(stringResource(viaje.estado.etiqueta), viaje.estado.estiloChip)
        if (editable && ahora.isAfter(viaje.fhAgenda)) {
            EstadoChip(
                stringResource(if (vencido) R.string.etiqueta_vencido else R.string.etiqueta_atrasado),
                if (vencido) EstiloChip.PELIGRO_BORDE else EstiloChip.AVISO,
            )
        }
        Dato(R.string.campo_fecha_agenda, Formatos.fechaHoraDetalle(viaje.fhAgenda))
        Dato(R.string.campo_origen, viaje.origen.direccion)
        Dato(R.string.campo_destino, viaje.destino.direccion)
        VerMapaViaje(viaje.folio, viaje.origen, viaje.destino)
        Dato(R.string.campo_nombre, viaje.nombreSolicitante)
        Dato(R.string.campo_empresa, viaje.razonSocial)
        Dato(R.string.campo_telefono, viaje.telefonoSolicitante?.let(Formatos::telefono))
        Dato(R.string.campo_vuelo, viaje.numeroVuelo)
        Dato(R.string.campo_conductor, viaje.nombreConductor)
        Dato(R.string.campo_patente, viaje.patenteMovil)
        val arqueo = viaje.arqueo()
        if (viaje.pasajeros.isEmpty()) {
            Aviso(stringResource(R.string.aviso_faltan_pasajeros), TonoAviso.AVISO)
        } else if (arqueo != null) {
            ArqueoDeAbordaje(arqueo, viaje.pasajeros)
        } else {
            Bloque(stringResource(R.string.campo_pasajeros)) { viaje.pasajeros.forEach { Text(it.nombre) } }
        }
        estado.pago?.let { ResumenPago(it) }
        if (editable && !vencido && viaje.cantidadPasajeros > 0) {
            val texto = if (viaje.estado == EstadoViaje.ASIGNADO) R.string.accion_reasignar else R.string.accion_asignar
            Accion(texto, { onNavegar(PantallaDemo.ASIGNAR, folio) }, TipoBoton.SECUNDARIO)
        }
        if (editable) Accion(R.string.t06_cancelar_viaje, { onNavegar(PantallaDemo.CANCELAR_VIAJE, folio) }, TipoBoton.SECUNDARIO)
        if (viaje.hashPago == null && viaje.estado != EstadoViaje.CANCELADO) {
            Accion(R.string.accion_registrar_pago, { onNavegar(PantallaDemo.REGISTRAR_PAGO, folio) }, TipoBoton.SECUNDARIO)
        }
        viaje.hashPago?.let { hash ->
            Accion(R.string.campo_pago, { onNavegar(PantallaDemo.DETALLE_PAGO, hash) }, TipoBoton.SECUNDARIO)
        }
        Dato(R.string.campo_motivo, viaje.motivo)
        // Alternativa al gesto de deslizar.
        Accion(R.string.accion_actualizar, viewModel::reintentar, TipoBoton.SECUNDARIO)
    }
}
