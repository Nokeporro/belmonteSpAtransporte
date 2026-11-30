package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "estado_solicitante")
/**
 * Catálogo que indica si una cuenta está pendiente de revisión, aprobada o rechazada.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class EstadoSolicitante {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	// Número interno que la base de datos asigna al crear la fila.
	private Long id;

	@Column(name = "estado", length = 20, nullable = false, unique = true)
	// Código del estado que los servicios usan para decidir qué acciones están permitidas.
	private String estado;

}
