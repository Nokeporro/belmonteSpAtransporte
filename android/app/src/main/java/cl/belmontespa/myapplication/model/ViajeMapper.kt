// Convierte filas de la base local en modelos listos para mostrar y resume los cambios sin enviar.
package cl.belmontespa.myapplication.model

import cl.belmontespa.myapplication.util.FechaIso
import java.text.Collator
import java.util.Locale

// Reconstruye ubicaciones y fechas, convierte códigos de estado y ordena los nombres según español de Chile.
fun ViajeConPasajeros.aModelo(): Viaje {
    val fila = viaje

    val orden = Collator.getInstance(Locale.forLanguageTag("es-CL")).apply {
        // Al ordenar nombres no separa por mayúsculas o tildes.
        strength = Collator.PRIMARY
    }

    return Viaje(
        folio = fila.folio,
        estado = EstadoViaje.valueOf(fila.estado),
        correoSolicitante = fila.correoSolicitante,
        nombreSolicitante = fila.nombreSolicitante,
        telefonoSolicitante = fila.telefonoSolicitante,
        razonSocial = fila.razonSocial,
        origen = Ubicacion(
            direccion = fila.origenDireccion,
            comuna = fila.origenComuna,
            region = fila.origenRegion,
            latitud = fila.origenLatitud,
            longitud = fila.origenLongitud,
        ),
        destino = Ubicacion(
            direccion = fila.destinoDireccion,
            comuna = fila.destinoComuna,
            region = fila.destinoRegion,
            latitud = fila.destinoLatitud,
            longitud = fila.destinoLongitud,
        ),
        fhCreacion = FechaIso.leer(fila.fhCreacion),
        fhAgenda = FechaIso.leer(fila.fhAgenda),
        fhAsignacion = fila.fhAsignacion?.let(FechaIso::leer),
        fhInicio = fila.fhInicio?.let(FechaIso::leer),
        fhFin = fila.fhFin?.let(FechaIso::leer),
        numeroVuelo = fila.numeroVuelo,
        cantidadPasajeros = fila.cantidadPasajeros,
        correoConductor = fila.correoConductor,
        nombreConductor = fila.nombreConductor,
        patenteMovil = fila.patenteMovil,
        hashPago = fila.hashPago,
        estadoPago = fila.estadoPago?.let(EstadoPago::valueOf),
        motivo = fila.motivo,
        pasajeros = pasajeros
            .map {
                PasajeroViaje(
                    dniHash = it.detalle.dniHash,
                    nombre = it.pasajero.nombre,
                    fhAbordaje = it.detalle.fhAbordaje?.let(FechaIso::leer),
                )
            }
            .sortedWith(compareBy(orden) { it.nombre }),
    )
}

// Prioriza un conflicto; si no hay ninguno, muestra el último estado solicitado en la cola.
fun List<OperacionPendienteEntity>.aCambioPendiente(): CambioPendiente? {
    val enConflicto = firstOrNull { it.estadoEnvio == EstadoEnvio.CONFLICTO.name }
    val operacion = enConflicto ?: maxByOrNull { it.creadoEn } ?: return null
    return CambioPendiente(
        estadoDestino = EstadoViaje.valueOf(operacion.estadoDestino),
        enConflicto = enConflicto != null,
        mensajeError = operacion.mensajeError,
    )
}
