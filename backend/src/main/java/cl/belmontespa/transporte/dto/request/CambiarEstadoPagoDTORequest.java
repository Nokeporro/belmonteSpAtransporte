package cl.belmontespa.transporte.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Acepta solo los estados que un administrador puede pedir manualmente para un pago.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record CambiarEstadoPagoDTORequest(
		// Estado solicitado; @Pattern limita los valores aceptados.
		@NotBlank @Pattern(regexp = "PAGADO|RECHAZADO|ANULADO", flags = Pattern.Flag.CASE_INSENSITIVE) String estado
) {}
