package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Empresa;
import cl.belmontespa.transporte.model.Solicitante;
import cl.belmontespa.transporte.model.Usuario;
import java.time.LocalDateTime;

/**
 * Datos del cliente, su empresa y el estado de aprobación, sin contraseñas.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record SolicitanteDTOResponse(
		String nombre,
		String correo,
		String telefono,
		LocalDateTime fechaRegistro,
		String razonSocial,
		String rutEmpresa,
		String estadoSolicitante
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static SolicitanteDTOResponse from(Solicitante solicitante) {
		Usuario usuario = solicitante.getUsuario();
		Empresa empresa = solicitante.getEmpresa();
		return new SolicitanteDTOResponse(
				usuario.getNombre(),
				usuario.getCorreo(),
				usuario.getTelefono(),
				usuario.getFechaRegistro(),
				empresa.getRazonSocial(),
				empresa.getRut(),
				solicitante.getEstadoSolicitante().getEstado());
	}
}
