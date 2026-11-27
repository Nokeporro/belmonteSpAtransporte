package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Nuevo destino de notificaciones del dispositivo; no es el token que da permiso para usar la API.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record TokenFcmDTORequest(
		// Destino del dispositivo para avisos; no reemplaza el token de autorización.
		@NotBlank @Size(max = 255, message = Reglas.MAXIMO) String tokenFcm
) {
}
