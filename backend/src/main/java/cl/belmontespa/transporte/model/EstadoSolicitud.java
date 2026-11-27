package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "estado_solicitud")
/**
 * Catálogo de pasos del viaje, desde PENDIENTE hasta FINALIZADO o CANCELADO.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class EstadoSolicitud {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_estado", nullable = false)
	// Número interno del estado dentro de su catálogo.
	private Long idEstado;

	@Column(name = "nombre_estado", length = 20, nullable = false, unique = true)
	// Código del estado del viaje que se usa en sus reglas de avance.
	private String nombreEstado;

}
