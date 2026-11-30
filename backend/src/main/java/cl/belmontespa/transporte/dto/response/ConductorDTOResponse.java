package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Conductor;
import cl.belmontespa.transporte.model.Usuario;
import java.time.LocalDateTime;

/**
 * Datos del conductor y resumen de su trabajo para saber si está activo y qué tiene asignado.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record ConductorDTOResponse(
		String nombre,
		String correo,
		String telefono,
		LocalDateTime fechaRegistro,
		boolean activo,
		String estadoConductor,
		long viajesAsignados,
		String folioEnCurso
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static ConductorDTOResponse from(Conductor conductor, long viajesAsignados, String folioEnCurso) {
		Usuario usuario = conductor.getUsuario();
		return new ConductorDTOResponse(
				usuario.getNombre(),
				usuario.getCorreo(),
				usuario.getTelefono(),
				usuario.getFechaRegistro(),
				conductor.isActivo(),
				conductor.getEstadoConductor().getEstado(),
				viajesAsignados,
				folioEnCurso);
	}
}
