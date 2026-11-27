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
@Table(name = "pago")
/**
 * Guarda el registro administrativo de un pago y sus referencias a los catálogos; no realiza un cobro bancario.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Pago {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	// Número interno que la base de datos asigna al crear la fila.
	private Long id;

	@Column(name = "hash", length = 50, nullable = false, unique = true)
	// Identificador público del pago; evita exponer el número interno de la base.
	private String hash;

	@Column(name = "monto", nullable = false)
	// Monto del pago expresado como un número entero de pesos.
	private Integer monto;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "estado_pago_id", nullable = false)
	// Situación actual del pago; las reglas del servicio deciden los cambios permitidos.
	private EstadoPago estadoPago;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "banco_id", nullable = false)
	// Banco elegido desde el catálogo.
	private Banco banco;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "empresa_id_empresa", nullable = false)
	// Empresa asociada al registro.
	private Empresa empresa;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "medio_pago_id", nullable = false)
	// Forma de pago elegida desde el catálogo.
	private MedioPago medioPago;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "tipo_recibo_id", nullable = false)
	// Tipo de comprobante elegido desde el catálogo.
	private TipoRecibo tipoRecibo;

	@Column(name = "fecha_pago")
	// Momento en que se marcó el pago como PAGADO; antes puede ser null.
	private LocalDateTime fechaPago;

	@Column(name = "monto_reembolsado")
	// Pesos devueltos cuando corresponde un reembolso.
	private Integer montoReembolsado;

}
