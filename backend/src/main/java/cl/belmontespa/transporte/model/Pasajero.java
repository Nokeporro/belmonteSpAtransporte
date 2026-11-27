package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pasajero")
/**
 * Guarda el nombre del pasajero y una huella de su documento; el número de documento original no se persiste aquí.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Pasajero {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_pasajero", nullable = false)
	// Número interno del pasajero relacionado.
	private Long idPasajero;

	@Column(name = "dni_hash", length = 50, nullable = false, unique = true)
	// Huella calculada con una clave secreta; permite reconocer el documento sin guardar su texto original.
	private String dniHash;

	@Column(name = "nombre", length = 120, nullable = false)
	// Nombre que se muestra al consultar este registro.
	private String nombre;

}
