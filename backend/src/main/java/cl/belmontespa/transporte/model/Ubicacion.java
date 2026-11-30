package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ubicacion", uniqueConstraints = @UniqueConstraint(
		columnNames = { "direccion", "id_comuna", "latitud", "longitud" }))
/**
 * Guarda una dirección con comuna y coordenadas. La combinación completa evita repetir el mismo lugar.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Ubicacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_ubicacion", nullable = false)
	// Número interno del lugar guardado.
	private Long idUbicacion;

	@Column(name = "direccion", length = 200, nullable = false)
	// Texto de la dirección que acompaña las coordenadas.
	private String direccion;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_comuna", nullable = false)
	// Comuna a la que pertenece el lugar; se obtiene del catálogo.
	private Comuna comuna;

	@Column(name = "latitud", precision = 9, scale = 6, nullable = false)
	// Coordenada norte-sur con seis decimales, guardada sin errores de redondeo binario.
	private BigDecimal latitud;

	@Column(name = "longitud", precision = 9, scale = 6, nullable = false)
	// Coordenada este-oeste con seis decimales, guardada sin errores de redondeo binario.
	private BigDecimal longitud;

}
