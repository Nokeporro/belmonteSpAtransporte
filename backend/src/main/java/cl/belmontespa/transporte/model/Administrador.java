package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "administrador")
/**
 * Representa el permiso de administrador de una cuenta. Comparte su número de usuario con Usuario.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Administrador {

	@Id
	@Column(name = "id_usuario", nullable = false)
	// Número de la cuenta relacionada; también sirve de clave en las tablas de cada rol.
	private Long idUsuario;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_usuario")
	// Cuenta asociada. @MapsId hace que ambos registros compartan la misma clave.
	private Usuario usuario;

}
