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
 * Guarda los datos comunes de una cuenta, las huellas de sus contraseñas y el destino de sus avisos al teléfono.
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
	// Huella BCrypt de la contraseña habitual; nunca es la contraseña original.
	private String passwordHash;

	@Column(name = "password_temporal_hash", length = 200)
	// Huella de la contraseña temporal; null significa que no hay una vigente configurada.
	private String passwordTemporalHash;

	@Column(name = "password_temporal_expira")
	// Límite de uso de la contraseña temporal.
	private LocalDateTime passwordTemporalExpira;

	@Column(name = "fecha_registro", nullable = false, insertable = false, updatable = false)
	// Fecha puesta por la base de datos; Java solo la consulta.
	private LocalDateTime fechaRegistro;

	@Column(name = "token_fcm", length = 255, unique = true)
	// Dirección del dispositivo para avisos de Firebase; un mismo token pertenece a una sola cuenta.
	private String tokenFcm;

}
