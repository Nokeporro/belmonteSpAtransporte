package cl.belmontespa.transporte.model;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
/**
 * Agrupa viaje y pasajero para identificar una participación sin confundirla con otros viajes.
 * Lombok genera los constructores y la comparación por todos los campos.
 */
public class DetalleViajePasajeroId implements Serializable {

	// Número interno del viaje relacionado.
	private Long idViaje;

	// Número interno del pasajero relacionado.
	private Long idPasajero;

}
