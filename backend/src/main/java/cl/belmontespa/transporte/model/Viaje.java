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
@Table(name = "viaje")
/**
 * Reúne la solicitud de traslado: quién la pidió, recorrido, fechas, asignación, pago y estado actual.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Viaje {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_viaje", nullable = false)
	// Número interno del viaje relacionado.
	private Long idViaje;

	@Column(name = "folio", length = 20, nullable = false, unique = true, insertable = false, updatable = false)
	// Código público TR-... generado por la base de datos; Java no lo inserta ni lo modifica.
	private String folio;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_solicitante", nullable = false)
	// Cuenta que pidió el traslado y determina quién puede consultar o cancelar su solicitud.
	private Solicitante solicitante;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_origen", nullable = false)
	// Lugar donde comienza el traslado.
	private Ubicacion origen;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_destino", nullable = false)
	// Lugar al que debe llegar el traslado.
	private Ubicacion destino;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_estado", nullable = false)
	// Código del estado que los servicios usan para decidir qué acciones están permitidas.
	private EstadoSolicitud estado;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "movil_id_movil")
	// Vehículo relacionado; puede no estar asignado todavía en un viaje pendiente.
	private Movil movil;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "pago_id")
	// Pago asociado, si ya se registró uno.
	private Pago pago;

	@Column(name = "cantidad_pasajeros", nullable = false, insertable = false, updatable = false)
	// Conteo mantenido por la base de datos al vincular pasajeros; Java solo lo lee.
	private Integer cantidadPasajeros;

	@Column(name = "fh_creacion", nullable = false, insertable = false, updatable = false)
	// Fecha de creación que completa automáticamente la base de datos.
	private LocalDateTime fhCreacion;

	@Column(name = "fh_agenda", nullable = false)
	// Fecha y hora acordadas para el traslado.
	private LocalDateTime fhAgenda;

	@Column(name = "fh_asignacion")
	// Momento de la última asignación de conductor y vehículo.
	private LocalDateTime fhAsignacion;

	@Column(name = "fh_inicio")
	// Hora real en que el conductor inició el viaje.
	private LocalDateTime fhInicio;

	@Column(name = "fh_fin")
	// Hora real en que el conductor finalizó el viaje.
	private LocalDateTime fhFin;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "conductor_id_usuario")
	// Conductor relacionado; puede faltar mientras el viaje espera asignación.
	private Conductor conductor;

	@Column(name = "numero_vuelo", length = 20)
	// Vuelo de referencia opcional para traslados al aeropuerto.
	private String numeroVuelo;

	@Column(name = "motivo", length = 200)
	// Explicación guardada al rechazar o cancelar una solicitud.
	private String motivo;

}
