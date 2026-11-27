package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Credenciales de acceso y token opcional del dispositivo que recibirá los avisos.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record LoginDTORequest(
		// Correo de la cuenta que se crea, consulta o modifica.
		@NotBlank @Pattern(regexp = Reglas.CORREO) @Size(max = 150, message = Reglas.MAXIMO) String correo,
		// Contraseña recibida para verificarla o guardar su huella, según la operación.
		@NotBlank String password,
		@Size(max = 255, message = Reglas.MAXIMO) String tokenFcm
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public LoginDTORequest {
		correo = Normalizar.correo(correo);
	}
}
