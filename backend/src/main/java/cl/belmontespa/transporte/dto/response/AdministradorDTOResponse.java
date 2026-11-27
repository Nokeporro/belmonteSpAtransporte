package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Administrador;
import cl.belmontespa.transporte.model.Usuario;
import java.time.LocalDateTime;

/**
 * Datos públicos del administrador; las huellas de contraseña quedan fuera de la respuesta.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record AdministradorDTOResponse(
		String nombre,
		String correo,
		String telefono,
		LocalDateTime fechaRegistro
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static AdministradorDTOResponse from(Administrador administrador) {
		Usuario usuario = administrador.getUsuario();
		return new AdministradorDTOResponse(
				usuario.getNombre(),
				usuario.getCorreo(),
				usuario.getTelefono(),
				usuario.getFechaRegistro());
	}
}
