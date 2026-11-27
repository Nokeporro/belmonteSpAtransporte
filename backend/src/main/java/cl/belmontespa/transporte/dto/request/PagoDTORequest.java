package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Datos para registrar un pago: viaje, pesos y opciones de los catálogos bancarios.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record PagoDTORequest(
		// Código público del viaje, por ejemplo TR-1000.
		@NotBlank @Pattern(regexp = Reglas.FOLIO) String folio,
		// Pesos que se registran como pago; debe ser mayor que cero.
		@NotNull @Positive Integer monto,
		// Código del banco elegido desde el catálogo.
		@NotNull Integer codSbif,
		// Nombre de la forma de pago; el servicio exige que exista en el catálogo.
		@NotBlank @Size(max = 20, message = Reglas.MAXIMO) String medioPago,
		// Nombre del comprobante; el servicio exige que exista en el catálogo.
		@NotBlank @Size(max = 20, message = Reglas.MAXIMO) String tipoRecibo
) {}
