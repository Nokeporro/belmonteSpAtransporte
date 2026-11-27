package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Contrasena;
import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import cl.belmontespa.transporte.validation.Rut;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos del cliente y de su empresa para registrarse; el servicio decide si requiere aprobación.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record SolicitanteDTORequest(
		// Nombre de la persona que se registra o actualiza.
		@NotBlank @Size(min = 2, max = 120) String nombre,
		// Correo de la cuenta que se crea, consulta o modifica.
		@NotBlank @Pattern(regexp = Reglas.CORREO) @Size(max = 150, message = Reglas.MAXIMO) String correo,
		// Contacto opcional, aceptado en formato chileno +56.
		@Pattern(regexp = Reglas.TELEFONO) String telefono,
		// Contraseña recibida para verificarla o guardar su huella, según la operación.
		@Contrasena String password,
		// Nombre legal de la empresa del solicitante.
		@NotBlank @Size(min = 2, max = 50) String razonSocial,
		// RUT con dígito verificador válido para encontrar o crear la empresa.
		@NotBlank @Rut String rutEmpresa
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public SolicitanteDTORequest {
		nombre = Normalizar.texto(nombre);
		correo = Normalizar.correo(correo);
		telefono = Normalizar.telefono(telefono);
		razonSocial = Normalizar.texto(razonSocial);
		rutEmpresa = Normalizar.rut(rutEmpresa);
	}
}
