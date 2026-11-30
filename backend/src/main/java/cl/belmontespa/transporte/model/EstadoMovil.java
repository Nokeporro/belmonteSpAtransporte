package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "estado_movil")
/**
 * Catálogo de uso del vehículo, por ejemplo DISPONIBLE o EN_USO.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class EstadoMovil {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_estado_mov", nullable = false)
	// Número interno del estado del vehículo.
	private Long idEstadoMov;

	@Column(name = "nombre", length = 20, nullable = false, unique = true)
	// Nombre que se muestra al consultar este registro.
	private String nombre;

}
