package cl.belmontespa.transporte.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "empresa")
/**
 * Guarda la empresa que solicita y paga los traslados. El RUT evita crear empresas repetidas.
 * Las marcas @Entity y @Column conectan estos datos con sus tablas y columnas.
 */
public class Empresa {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_empresa", nullable = false)
	// Número interno que identifica a la empresa.
	private Long idEmpresa;

	@Column(name = "razon_social", length = 50, nullable = false)
	// Nombre legal de la empresa.
	private String razonSocial;

	@Column(name = "rut", length = 15, nullable = false, unique = true)
	// RUT de la empresa; la base no permite duplicarlo.
	private String rut;

}
