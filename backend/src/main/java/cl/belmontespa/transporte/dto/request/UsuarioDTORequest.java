package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Contrasena;
import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cambios del perfil; si se pide una nueva contraseña, el servicio comprueba la contraseña actual.
 * Sobre la cuenta de otra persona, un Administrador solo usa password y lo demás se ignora (RF21).
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record UsuarioDTORequest(
		// Nombre de la persona que se registra o actualiza.
		@NotBlank @Size(min = 2, max = 120) String nombre,
		// Correo de la cuenta que se crea, consulta o modifica.
		@NotBlank @Pattern(regexp = Reglas.CORREO) @Size(max = 150, message = Reglas.MAXIMO) String correo,
		// Contacto opcional, aceptado en formato chileno +56.
		@Pattern(regexp = Reglas.TELEFONO) String telefono,
		// Contraseña recibida para verificarla o guardar su huella, según la operación.
		@Contrasena String password,
		// Contraseña vigente que autoriza el cambio de la propia.
		String passwordActual
) {
	// Mantiene la variante de construcción que no entrega una contraseña actual.
	public UsuarioDTORequest(String nombre, String correo, String telefono, String password) {
		this(nombre, correo, telefono, password, null);
	}

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public UsuarioDTORequest {
		nombre = Normalizar.texto(nombre);
		correo = Normalizar.correo(correo);
		telefono = Normalizar.telefono(telefono);
	}
}
