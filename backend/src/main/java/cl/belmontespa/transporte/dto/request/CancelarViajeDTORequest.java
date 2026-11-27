package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Motivo de cancelación administrativa y reembolso propuesto cuando el viaje pagado está vencido.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record CancelarViajeDTORequest(
		// Explicación obligatoria, de 5 a 200 caracteres.
		@NotBlank @Size(min = 5, max = 200) String motivo,
		@Min(0) Integer montoReembolso
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public CancelarViajeDTORequest {
		motivo = Normalizar.texto(motivo);
	}
}
