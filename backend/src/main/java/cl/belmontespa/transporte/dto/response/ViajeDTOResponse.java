package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Conductor;
import cl.belmontespa.transporte.model.DetalleViajePasajero;
import cl.belmontespa.transporte.model.Movil;
import cl.belmontespa.transporte.model.Pago;
import cl.belmontespa.transporte.model.Solicitante;
import cl.belmontespa.transporte.model.Viaje;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Respuesta completa del viaje para la app; reúne datos de varias tablas en un solo mensaje JSON.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record ViajeDTOResponse(
		String folio,
		String estado,
		String correoSolicitante,
		String nombreSolicitante,
		String telefonoSolicitante,
		String razonSocial,
		Ubicacion origen,
		Ubicacion destino,
		LocalDateTime fhCreacion,
		LocalDateTime fhAgenda,
		LocalDateTime fhAsignacion,
		LocalDateTime fhInicio,
		LocalDateTime fhFin,
		String numeroVuelo,
		Integer cantidadPasajeros,
		String correoConductor,
		String nombreConductor,
		String patenteMovil,
		String hashPago,
		String estadoPago,
		String motivo,
		List<PasajeroDTOResponse> pasajeros
) {

	// Los lugares viajan con coordenadas para que la app pueda abrir la ruta en el navegador.
	public record Ubicacion(
			String direccion,
			String comuna,
			String region,
			BigDecimal latitud,
			BigDecimal longitud
	) {

		// Convierte el lugar guardado en dirección, comuna, región y coordenadas para la app.
		static Ubicacion from(cl.belmontespa.transporte.model.Ubicacion ubicacion) {
			return new Ubicacion(
					ubicacion.getDireccion(),
					ubicacion.getComuna().getNombre(),
					ubicacion.getComuna().getRegion().getNombre(),
					ubicacion.getLatitud(),
					ubicacion.getLongitud());
		}
	}

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static ViajeDTOResponse from(Viaje viaje, List<DetalleViajePasajero> pasajeros) {
		Solicitante solicitante = viaje.getSolicitante();
		Conductor conductor = viaje.getConductor();
		Movil movil = viaje.getMovil();
		Pago pago = viaje.getPago();
		return new ViajeDTOResponse(
				viaje.getFolio(),
				viaje.getEstado().getNombreEstado(),
				solicitante.getUsuario().getCorreo(),
				solicitante.getUsuario().getNombre(),
				solicitante.getUsuario().getTelefono(),
				solicitante.getEmpresa().getRazonSocial(),
				Ubicacion.from(viaje.getOrigen()),
				Ubicacion.from(viaje.getDestino()),
				viaje.getFhCreacion(),
				viaje.getFhAgenda(),
				viaje.getFhAsignacion(),
				viaje.getFhInicio(),
				viaje.getFhFin(),
				viaje.getNumeroVuelo(),
				viaje.getCantidadPasajeros(),
				conductor == null ? null : conductor.getUsuario().getCorreo(),
				conductor == null ? null : conductor.getUsuario().getNombre(),
				movil == null ? null : movil.getPatente(),
				pago == null ? null : pago.getHash(),
				pago == null ? null : pago.getEstadoPago().getEstado(),
				viaje.getMotivo(),
				pasajeros.stream().map(PasajeroDTOResponse::from).toList());
	}

	// Crea la versión que ve el conductor: conserva el recorrido y oculta los datos de pago.
	public ViajeDTOResponse sinPago() {
		return new ViajeDTOResponse(folio, estado, correoSolicitante, nombreSolicitante, telefonoSolicitante,
				razonSocial, origen, destino, fhCreacion, fhAgenda, fhAsignacion, fhInicio, fhFin, numeroVuelo,
				cantidadPasajeros, correoConductor, nombreConductor, patenteMovil, null, null, motivo, pasajeros);
	}
}
