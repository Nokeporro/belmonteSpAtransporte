package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@IdClass(DetalleViajePasajeroId.class)
@Table(name = "detalle_viaje_pasajero")
/**
 * Une un pasajero con un viaje y registra cuándo subió. Un pasajero puede participar en varios viajes.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class DetalleViajePasajero {

	@Id
	@Column(name = "id_viaje", nullable = false)
	// Número interno del viaje relacionado.
	private Long idViaje;

	@Id
	@Column(name = "id_pasajero", nullable = false)
	// Número interno del pasajero relacionado.
	private Long idPasajero;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_viaje", insertable = false, updatable = false)
	// Referencia para consultar los datos relacionados; la clave se escribe en el campo id correspondiente.
	private Viaje viaje;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_pasajero", insertable = false, updatable = false)
	// Referencia para consultar los datos relacionados; la clave se escribe en el campo id correspondiente.
	private Pasajero pasajero;

	@Column(name = "fh_abordaje")
	// Hora de subida del pasajero; null significa que todavía no registra su abordaje.
	private LocalDateTime fhAbordaje;

}
