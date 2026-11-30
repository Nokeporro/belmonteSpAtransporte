package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Movil;

/**
 * Datos del vehículo que usa la administración, incluido el código para preparar su QR de abordaje.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record MovilDTOResponse(
		String patente,
		Integer capacidad,
		Integer gpsSerial,
		boolean activo,
		String estadoMovil,
		String codigoAbordaje
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static MovilDTOResponse from(Movil movil) {
		return new MovilDTOResponse(
				movil.getPatente(),
				movil.getCapacidad(),
				movil.getGpsSerial(),
				movil.isActivo(),
				movil.getEstadoMovil().getNombre(),
				movil.getCodigoAbordaje());
	}
}
