package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "movil")
/**
 * Representa un vehículo de la flota, con capacidad, disponibilidad y código para que los pasajeros registren su subida.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Movil {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_movil", nullable = false)
	// Número interno del vehículo relacionado.
	private Long idMovil;

	@Column(name = "patente", length = 6, nullable = false, unique = true)
	// Identificación visible del vehículo; debe ser única.
	private String patente;

	@Column(name = "gps_serial")
	// Número del equipo GPS si el vehículo tiene uno; puede quedar vacío.
	private Integer gpsSerial;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "estado_movil_id_estado_mov", nullable = false)
	// Indica si el vehículo está disponible o ya está en uso.
	private EstadoMovil estadoMovil;

	@Column(name = "capacidad", nullable = false)
	// Cantidad máxima de pasajeros que admite el vehículo.
	private Integer capacidad;

	@Column(name = "activo", nullable = false)
	// Permite desactivar el registro sin borrarlo ni perder su historial.
	private boolean activo = true;

	@Column(name = "codigo_abordaje", length = 16, nullable = false, unique = true)
	// Código del QR de la puerta; junto con la patente permite buscar el vehículo al abordar.
	private String codigoAbordaje;

}
