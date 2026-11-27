package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Empresa;

/**
 * Datos visibles de la empresa; el número interno de la tabla no se expone.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record EmpresaDTOResponse(
		String razonSocial,
		String rut
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static EmpresaDTOResponse from(Empresa empresa) {
		return new EmpresaDTOResponse(empresa.getRazonSocial(), empresa.getRut());
	}
}
