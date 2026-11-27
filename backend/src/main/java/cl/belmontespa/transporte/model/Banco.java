package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "banco")
/**
 * Guarda un banco del catálogo de pagos. El código SBIF permite reconocerlo sin depender del nombre.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Banco {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	// Número interno que la base de datos asigna al crear la fila.
	private Long id;

	@Column(name = "nombre", length = 50, nullable = false)
	// Nombre que se muestra al consultar este registro.
	private String nombre;

	@Column(name = "cod_sbif", nullable = false, unique = true)
	// Código oficial que permite encontrar el banco en el catálogo.
	private Integer codSbif;

}
