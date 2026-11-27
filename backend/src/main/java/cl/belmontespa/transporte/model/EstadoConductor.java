package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "estado_conductor")
/**
 * Catálogo de disponibilidad del conductor, por ejemplo DISPONIBLE u OCUPADO.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class EstadoConductor {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_estado", nullable = false)
	// Número interno del estado dentro de su catálogo.
	private Long idEstado;

	@Column(name = "estado", length = 20, unique = true)
	// Código del estado que los servicios usan para decidir qué acciones están permitidas.
	private String estado;

}
