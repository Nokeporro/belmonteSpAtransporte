package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Pareja vehículo-conductor que se quiere habilitar sin crear una relación repetida.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record DetalleMovilConductorDTORequest(
		// Patente normalizada del vehículo.
		@NotBlank @Pattern(regexp = Reglas.PATENTE) String patente,
		// Cuenta del conductor que se quiere relacionar con el vehículo o viaje.
		@NotBlank @Pattern(regexp = Reglas.CORREO) @Size(max = 150, message = Reglas.MAXIMO) String correoConductor
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public DetalleMovilConductorDTORequest {
		patente = Normalizar.patente(patente);
		correoConductor = Normalizar.correo(correoConductor);
	}
}
