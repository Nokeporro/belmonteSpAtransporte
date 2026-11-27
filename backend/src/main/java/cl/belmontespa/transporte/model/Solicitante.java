package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "solicitante")
/**
 * Une la cuenta del cliente con su empresa y el resultado de la aprobación para pedir viajes.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Solicitante {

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
	@JoinColumn(name = "empresa_id_empresa", nullable = false)
	// Empresa asociada al registro.
	private Empresa empresa;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "estado_solicitante_id", nullable = false)
	// Resultado de la revisión que permite o impide iniciar sesión como solicitante.
	private EstadoSolicitante estadoSolicitante;

}
