package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * Datos del vehículo; capacidad de 1 a 20 y número GPS positivo si se informa.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record MovilDTORequest(
		// Patente normalizada del vehículo.
		@NotBlank @Pattern(regexp = Reglas.PATENTE) String patente,
		// Número de asientos para pasajeros, entre 1 y 20.
		@NotNull @Min(1) @Max(20) Integer capacidad,
		@Positive Integer gpsSerial
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public MovilDTORequest {
		patente = Normalizar.patente(patente);
	}
}
