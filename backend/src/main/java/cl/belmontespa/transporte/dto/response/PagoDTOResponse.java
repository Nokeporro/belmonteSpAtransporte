package cl.belmontespa.transporte.dto.response;

import cl.belmontespa.transporte.model.Pago;
import java.time.LocalDateTime;

/**
 * Detalle del registro de pago con su viaje, catálogos, fecha y posible devolución.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record PagoDTOResponse(
		String hash,
		String folio,
		Integer monto,
		String estadoPago,
		String banco,
		Integer codSbif,
		String rutEmpresa,
		String medioPago,
		String tipoRecibo,
		LocalDateTime fechaPago,
		Integer montoReembolsado
) {

	// Copia al mensaje de salida los campos permitidos del registro y sus relaciones.
	public static PagoDTOResponse from(Pago pago, String folio) {
		return new PagoDTOResponse(
				pago.getHash(),
				folio,
				pago.getMonto(),
				pago.getEstadoPago().getEstado(),
				pago.getBanco().getNombre(),
				pago.getBanco().getCodSbif(),
				pago.getEmpresa().getRut(),
				pago.getMedioPago().getNombre(),
				pago.getTipoRecibo().getNombre(),
				pago.getFechaPago(),
				pago.getMontoReembolsado());
	}
}
