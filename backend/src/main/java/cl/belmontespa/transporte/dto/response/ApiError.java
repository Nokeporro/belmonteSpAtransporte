package cl.belmontespa.transporte.dto.response;

import java.time.Instant;

/**
 * Formato común de los errores: momento, código HTTP, nombre, explicación y ruta que falló.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record ApiError(
		Instant timestamp,
		int status,
		String error,
		String message,
		String path
) {}
