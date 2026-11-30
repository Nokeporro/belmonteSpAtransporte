package cl.belmontespa.transporte.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Prepara texto y destino de los avisos de viaje; esta clase no los envía.
 */
final class AvisosDeViaje {

	// Reúne texto visible y datos para que Android abra la pantalla correcta.
	record Aviso(String titulo, String mensaje, Map<String, String> datos) {}

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy · HH:mm");

	private AvisosDeViaje() {
	}

	// Prepara para administración el aviso de solicitud con folio y horario.
	static Aviso nuevaSolicitud(String folio, LocalDateTime fhAgenda) {
		return new Aviso("Nueva solicitud", "Viaje " + folio + " para " + FECHA.format(fhAgenda), viaje(folio));
	}

	// Prepara el aviso al conductor que recibió una asignación.
	static Aviso nuevoViaje(String folio, LocalDateTime fhAgenda) {
		return new Aviso("Nuevo viaje asignado", "Viaje " + folio + " para " + FECHA.format(fhAgenda), viaje(folio));
	}

	// Informa al cliente que ya hay conductor y vehículo asignados.
	static Aviso viajeAsignado(String folio) {
		return new Aviso("Viaje asignado", "Tu viaje " + folio + " ya tiene conductor y vehículo", viaje(folio));
	}

	// Convierte inicio y término a etiquetas visibles y prepara el aviso al cliente.
	static Aviso estadoDelViaje(String folio, String estado) {
		String etiqueta = switch (estado) {
			case "EN_CURSO" -> "En curso";
			case "FINALIZADO" -> "Finalizado";
			default -> throw new IllegalArgumentException("Estado de viaje sin aviso: " + estado);
		};
		return new Aviso("Viaje " + folio, "Estado: " + etiqueta, viaje(folio));
	}

	// Dirige al conductor reemplazado a su agenda porque el viaje ya no le pertenece.
	static Aviso viajeReasignado(String folio) {
		return new Aviso("Viaje reasignado", "El viaje " + folio + " fue asignado a otro conductor",
				Map.of("tipo", "AGENDA", "folio", folio));
	}

	// Informa a administración que debe volver a asignar la solicitud.
	static Aviso viajeRechazado(String folio) {
		return new Aviso("Viaje rechazado", "El viaje " + folio + " volvió a pendiente", viaje(folio));
	}

	// Informa al cliente que el viaje volvió a pendientes.
	static Aviso viajeSinConductor(String folio) {
		return new Aviso("Viaje sin conductor", "Tu viaje " + folio + " volvió a pendiente; se asignará otro conductor",
				viaje(folio));
	}

	// Incluye tipo y folio para que Android sepa qué pantalla abrir al tocar el aviso.
	private static Map<String, String> viaje(String folio) {
		return Map.of("tipo", "VIAJE", "folio", folio);
	}
}
