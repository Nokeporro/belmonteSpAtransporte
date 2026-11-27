package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Correo de la cuenta a la que un administrador quiere generar una contraseña temporal.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record RecuperarPasswordDTORequest(
		// Correo de la cuenta que se crea, consulta o modifica.
		@NotBlank @Pattern(regexp = Reglas.CORREO) @Size(max = 150, message = Reglas.MAXIMO) String correo
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public RecuperarPasswordDTORequest {
		correo = Normalizar.correo(correo);
	}
}
