package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "usuario")
/**
 * Guarda los datos comunes de una cuenta y la huella de su contraseña.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_usuario", nullable = false)
	// Número de la cuenta relacionada; también sirve de clave en las tablas de cada rol.
	private Long idUsuario;

	@Column(name = "nombre", length = 120, nullable = false)
	// Nombre que se muestra al consultar este registro.
	private String nombre;

	@Column(name = "correo", length = 150, nullable = false, unique = true)
	// Correo de acceso único para toda la aplicación.
	private String correo;

	@Column(name = "telefono", length = 20)
	// Número de contacto opcional.
	private String telefono;

	@Column(name = "password_hash", length = 200, nullable = false)
	// Huella BCrypt de la contraseña; nunca es la contraseña original.
	private String passwordHash;

	@Column(name = "fecha_registro", nullable = false, insertable = false, updatable = false)
	// Fecha puesta por la base de datos; Java solo la consulta.
	private LocalDateTime fechaRegistro;

}
