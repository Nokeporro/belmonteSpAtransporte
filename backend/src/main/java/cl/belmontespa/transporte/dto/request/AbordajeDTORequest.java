package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos que envía el pasajero al subir: vehículo, código de la puerta y documento para encontrar su viaje.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record AbordajeDTORequest(
		// Patente normalizada del vehículo.
		@NotBlank @Pattern(regexp = Reglas.PATENTE) String patente,
		// Código de 16 caracteres que figura en la puerta.
		@NotBlank @Pattern(regexp = Reglas.CODIGO_ABORDAJE) String codigoAbordaje,
		// Permite distinguir RUT de pasaporte antes de validar el número.
		@NotBlank @Pattern(regexp = "RUT|PASAPORTE") String tipoDocumento,
		// Número original recibido solo para validarlo y calcular su huella.
		@NotBlank @Size(max = 20, message = Reglas.MAXIMO) String dni
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public AbordajeDTORequest {
		patente = Normalizar.patente(patente);
		codigoAbordaje = Normalizar.codigoAbordaje(codigoAbordaje);
		dni = dni == null ? null : dni.replaceAll("[.\\-\\s]", "").toUpperCase(java.util.Locale.ROOT);
	}
}
