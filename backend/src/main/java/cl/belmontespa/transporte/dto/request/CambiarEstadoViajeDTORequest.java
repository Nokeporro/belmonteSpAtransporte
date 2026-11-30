package cl.belmontespa.transporte.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Acepta solo iniciar o finalizar; el servicio revisa además el estado actual y quién conduce.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record CambiarEstadoViajeDTORequest(
		// Estado solicitado; @Pattern limita los valores aceptados.
		@NotBlank @Pattern(regexp = "EN_CURSO|FINALIZADO", flags = Pattern.Flag.CASE_INSENSITIVE) String estado
) {}
