package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Identifica el conductor y el vehículo elegidos para asignar o reasignar un viaje.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record AsignarViajeDTORequest(
		// Cuenta del conductor que se quiere relacionar con el vehículo o viaje.
		@NotBlank @Pattern(regexp = Reglas.CORREO) @Size(max = 150, message = Reglas.MAXIMO) String correoConductor,
		// Patente normalizada del vehículo.
		@NotBlank @Pattern(regexp = Reglas.PATENTE) String patente
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public AsignarViajeDTORequest {
		correoConductor = Normalizar.correo(correoConductor);
		patente = Normalizar.patente(patente);
	}
}
