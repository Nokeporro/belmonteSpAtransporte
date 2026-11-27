package cl.belmontespa.transporte.dto.response;

/**
 * Resultado del acceso: token de autorización, duración en segundos, rol y obligación de cambiar contraseña.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record LoginDTOResponse(
		String accessToken,
		String tokenType,
		long expiresIn,
		String correo,
		String rol,
		boolean cambioPasswordRequerido
) {}
