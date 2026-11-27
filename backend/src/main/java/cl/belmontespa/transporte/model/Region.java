package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "region")
/**
 * Catálogo de regiones al que pertenecen las comunas usadas en las direcciones.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Region {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_region", nullable = false)
	// Número interno de la región.
	private Long idRegion;

	@Column(name = "nombre", length = 60, nullable = false, unique = true)
	// Nombre que se muestra al consultar este registro.
	private String nombre;

}
