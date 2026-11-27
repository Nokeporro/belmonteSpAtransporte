package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Vincula un pasajero ya registrado con un viaje usando su huella, no su documento original.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record DetalleViajePasajeroDTORequest(
		// Código público del viaje, por ejemplo TR-1000.
		@NotBlank @Pattern(regexp = Reglas.FOLIO) String folio,
		// Huella que devolvió el registro del pasajero; no es su documento en claro.
		@NotBlank @Pattern(regexp = Reglas.DNI_HASH) String dniHash
) {}
