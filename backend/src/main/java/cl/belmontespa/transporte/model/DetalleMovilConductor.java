package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@IdClass(DetalleMovilConductorId.class)
@Table(name = "detalle_movil_conductor")
/**
 * Une un vehículo con un conductor autorizado para usarlo. La pareja completa identifica la habilitación.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class DetalleMovilConductor {

	@Id
	@Column(name = "id_movil", nullable = false)
	// Número interno del vehículo relacionado.
	private Long idMovil;

	@Id
	@Column(name = "id_usuario", nullable = false)
	// Número de la cuenta relacionada; también sirve de clave en las tablas de cada rol.
	private Long idUsuario;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_movil", insertable = false, updatable = false)
	// Referencia para consultar los datos relacionados; la clave se escribe en el campo id correspondiente.
	private Movil movil;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_usuario", insertable = false, updatable = false)
	// Referencia para consultar los datos relacionados; la clave se escribe en el campo id correspondiente.
	private Conductor conductor;

}
