package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Getter
@NoArgsConstructor
@Entity
@Immutable
@Table(name = "historial_viaje")
/**
 * Permite consultar cambios de un viaje. La base de datos escribe este historial y Java lo trata como solo lectura.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class HistorialViaje {

	@Id
	@Column(name = "id_historial", nullable = false)
	// Número interno de este cambio registrado por la base de datos.
	private Long idHistorial;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_viaje", nullable = false)
	// Viaje al que pertenece esta información.
	private Viaje viaje;

	@Column(name = "campo_modificado", length = 30, nullable = false)
	// Nombre del dato del viaje cuyo cambio quedó registrado.
	private String campoModificado;

	@Column(name = "valor", length = 200, nullable = false)
	// Valor guardado para el cambio registrado.
	private String valor;

	@Column(name = "fecha_cambio", nullable = false)
	// Momento en que se registró este cambio.
	private LocalDateTime fechaCambio;

}
