package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Motivo obligatorio del conductor para devolver una asignación a pendientes.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record RechazarViajeDTORequest(
		// Explicación obligatoria, de 5 a 200 caracteres.
		@NotBlank @Size(min = 5, max = 200) String motivo
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public RechazarViajeDTORequest {
		motivo = Normalizar.texto(motivo);
	}
}
