package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.DetalleViajePasajero;

/**
 * Identifica al pasajero agregado a un viaje sin devolver su documento original.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record DetalleViajePasajeroDTOResponse(
		String folio,
		String dniHash,
		String nombrePasajero
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static DetalleViajePasajeroDTOResponse from(DetalleViajePasajero detalle) {
		return new DetalleViajePasajeroDTOResponse(
				detalle.getViaje().getFolio(),
				detalle.getPasajero().getDniHash(),
				detalle.getPasajero().getNombre());
	}
}
