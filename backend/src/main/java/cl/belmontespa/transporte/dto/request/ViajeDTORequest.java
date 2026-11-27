package cl.belmontespa.transporte.dto.request;

import cl.belmontespa.transporte.validation.Normalizar;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Datos de una nueva solicitud: horario, lugares y vuelo opcional; los pasajeros se agregan por otra ruta.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record ViajeDTORequest(
		// Horario futuro; el servicio aplica además el margen de 2 horas a 90 días.
		@NotNull @Future LocalDateTime fhAgenda,
		// Dirección y coordenadas de partida; @Valid revisa también sus campos internos.
		@Valid @NotNull Ubicacion origen,
		// Dirección y coordenadas de llegada; debe ser distinta del origen.
		@Valid @NotNull Ubicacion destino,
		// Referencia opcional del vuelo, sin espacios.
		@Pattern(regexp = Reglas.NUMERO_VUELO) String numeroVuelo
) {

	// Limpia formatos de entrada antes de que se apliquen las validaciones de los campos.
	public ViajeDTORequest {
		numeroVuelo = Normalizar.numeroVuelo(numeroVuelo);
	}

	// Los lugares viajan con coordenadas para que la app pueda abrir la ruta en el navegador.
	public record Ubicacion(
			// Dirección elegida para el lugar.
			@NotBlank @Size(max = 200, message = Reglas.MAXIMO) String direccion,
			// Comuna que debe existir en el catálogo del servidor.
			@NotBlank @Size(max = 80, message = Reglas.MAXIMO) String comuna,
			// Nombre de la región enviada junto con el lugar.
			@NotBlank @Size(max = 60, message = Reglas.MAXIMO) String region,
			// Coordenada de -90 a 90, con hasta seis decimales.
			@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") @Digits(integer = 3, fraction = 6) BigDecimal latitud,
			// Coordenada de -180 a 180, con hasta seis decimales.
			@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") @Digits(integer = 3, fraction = 6) BigDecimal longitud
	) {

		// Quita espacios sobrantes de las etiquetas sin cambiar las coordenadas.
		public Ubicacion {
			direccion = Normalizar.texto(direccion);
			comuna = Normalizar.texto(comuna);
			region = Normalizar.texto(region);
		}
	}
}
