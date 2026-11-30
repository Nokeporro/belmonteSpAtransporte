package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Usuario;
import java.time.LocalDateTime;

/**
 * Perfil visible de la cuenta; excluye contraseñas y tokens de avisos.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record UsuarioDTOResponse(
		String nombre,
		String correo,
		String telefono,
		LocalDateTime fechaRegistro
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static UsuarioDTOResponse from(Usuario usuario) {
		return new UsuarioDTOResponse(
				usuario.getNombre(),
				usuario.getCorreo(),
				usuario.getTelefono(),
				usuario.getFechaRegistro());
	}
}
