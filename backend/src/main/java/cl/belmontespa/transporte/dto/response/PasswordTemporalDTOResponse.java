package cl.belmontespa.transporte.dto.response;

import java.time.LocalDateTime;

/**
 * Entrega al administrador la contraseña temporal generada y su vencimiento para que pueda comunicarla.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record PasswordTemporalDTOResponse(
		String correo,
		String passwordTemporal,
		LocalDateTime expira
) {}
