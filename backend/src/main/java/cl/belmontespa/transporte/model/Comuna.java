package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "comuna", uniqueConstraints = @UniqueConstraint(columnNames = { "nombre", "id_region" }))
/**
 * Guarda una comuna y la región a la que pertenece. Nombre y región juntos no se pueden repetir.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Comuna {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_comuna", nullable = false)
	// Número interno de la comuna.
	private Long idComuna;

	@Column(name = "nombre", length = 80, nullable = false)
	// Nombre que se muestra al consultar este registro.
	private String nombre;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_region", nullable = false)
	// Región de la comuna; se carga cuando se necesita por usar LAZY.
	private Region region;

}
