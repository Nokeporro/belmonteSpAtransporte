package cl.belmontespa.transporte.model;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
/**
 * Agrupa los dos números que identifican una habilitación; así se evita repetir la misma pareja.
 * Lombok genera los constructores y la comparación por todos los campos.
 */
public class DetalleMovilConductorId implements Serializable {

	// Número interno del vehículo relacionado.
	private Long idMovil;

	// Número de la cuenta relacionada; también sirve de clave en las tablas de cada rol.
	private Long idUsuario;

}
