package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.DetalleMovilConductor;
import cl.belmontespa.transporte.model.Usuario;

/**
 * Describe una habilitación con los estados de ambos participantes para poder elegir una asignación.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record DetalleMovilConductorDTOResponse(
		String patente,
		String correoConductor,
		String nombreConductor,
		Integer capacidad,
		String estadoMovil,
		boolean activoMovil,
		String estadoConductor,
		boolean activoConductor
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static DetalleMovilConductorDTOResponse from(DetalleMovilConductor detalle) {
		Usuario usuario = detalle.getConductor().getUsuario();
		return new DetalleMovilConductorDTOResponse(
				detalle.getMovil().getPatente(),
				usuario.getCorreo(),
				usuario.getNombre(),
				detalle.getMovil().getCapacidad(),
				detalle.getMovil().getEstadoMovil().getNombre(),
				detalle.getMovil().isActivo(),
				detalle.getConductor().getEstadoConductor().getEstado(),
				detalle.getConductor().isActivo());
	}
}
