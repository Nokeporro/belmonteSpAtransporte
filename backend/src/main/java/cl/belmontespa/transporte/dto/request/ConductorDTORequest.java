package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Contrasena;
import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos de alta o edición de conductor; la contraseña es opcional al editar y obligatoria al crear en el servicio.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record ConductorDTORequest(
		// Nombre de la persona que se registra o actualiza.
		@NotBlank @Size(min = 2, max = 120) String nombre,
		// Correo de la cuenta que se crea, consulta o modifica.
		@NotBlank @Pattern(regexp = Reglas.CORREO) @Size(max = 150, message = Reglas.MAXIMO) String correo,
		// Contacto opcional, aceptado en formato chileno +56.
		@Pattern(regexp = Reglas.TELEFONO) String telefono,
		// Contraseña recibida para verificarla o guardar su huella, según la operación.
		@Contrasena String password
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public ConductorDTORequest {
		nombre = Normalizar.texto(nombre);
		correo = Normalizar.correo(correo);
		telefono = Normalizar.telefono(telefono);
	}
}
