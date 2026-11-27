package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.DetalleViajePasajero;
import cl.belmontespa.transporte.model.Pasajero;
import java.time.LocalDateTime;

/**
 * Nombre y huella del pasajero, más la hora de subida cuando la respuesta pertenece a un viaje.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record PasajeroDTOResponse(
		String dniHash,
		String nombre,
		LocalDateTime fhAbordaje
) {

	// Si hay una participación en un viaje, incluye su hora de subida; un pasajero solo aún no la tiene.
	public static PasajeroDTOResponse from(Pasajero pasajero) {
		return new PasajeroDTOResponse(pasajero.getDniHash(), pasajero.getNombre(), null);
	}

	// Si hay una participación en un viaje, incluye su hora de subida; un pasajero solo aún no la tiene.
	public static PasajeroDTOResponse from(DetalleViajePasajero detalle) {
		Pasajero pasajero = detalle.getPasajero();
		return new PasajeroDTOResponse(pasajero.getDniHash(), pasajero.getNombre(), detalle.getFhAbordaje());
	}
}
