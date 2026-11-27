package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Documento y nombre del pasajero antes de calcular su huella; el servicio no guarda el documento en claro.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record PasajeroDTORequest(
		// Permite distinguir RUT de pasaporte antes de validar el número.
		@NotBlank @jakarta.validation.constraints.Pattern(regexp = "RUT|PASAPORTE") String tipoDocumento,
		// Número original recibido solo para validarlo y calcular su huella.
		@NotBlank @Size(max = 20, message = Reglas.MAXIMO) String dni,
		// Nombre de la persona que se registra o actualiza.
		@NotBlank @Size(min = 2, max = 120) String nombre
) {
	// Atajo para llamadas que usan RUT y no necesitan indicar el tipo por separado.
	public PasajeroDTORequest(String dni, String nombre) { this("RUT", dni, nombre); }

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public PasajeroDTORequest {
		nombre = Normalizar.texto(nombre);
		dni = dni == null ? null : dni.replaceAll("[.\\-\\s]", "").toUpperCase(java.util.Locale.ROOT);
	}
}
