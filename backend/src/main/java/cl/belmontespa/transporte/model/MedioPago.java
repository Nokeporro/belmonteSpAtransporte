package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "medio_pago")
/**
 * Catálogo de formas de pago que se pueden elegir al registrar un cobro.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class MedioPago {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	// Número interno que la base de datos asigna al crear la fila.
	private Long id;

	@Column(name = "nombre", length = 20, nullable = false, unique = true)
	// Nombre que se muestra al consultar este registro.
	private String nombre;

}
