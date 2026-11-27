package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "conductor")
/**
 * Agrega a una cuenta los datos para conducir: disponibilidad y permiso para seguir trabajando.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Conductor {

	@Id
	@Column(name = "id_usuario", nullable = false)
	// Número de la cuenta relacionada; también sirve de clave en las tablas de cada rol.
	private Long idUsuario;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_usuario")
	// Cuenta asociada. @MapsId hace que ambos registros compartan la misma clave.
	private Usuario usuario;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "estado_conductor_id_estado", nullable = false)
	// Estado de disponibilidad; estar activo no significa necesariamente estar disponible.
	private EstadoConductor estadoConductor;

	@Column(name = "activo", nullable = false)
	// Permite desactivar el registro sin borrarlo ni perder su historial.
	private boolean activo = true;

}
