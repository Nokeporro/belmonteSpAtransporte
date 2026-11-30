package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.response.ViajeDTOResponse;
import cl.belmontespa.transporte.validation.Reglas;
import java.util.Comparator;
import java.util.Set;

/**
 * Ordena la agenda por próximos viajes y el historial por los más recientes.
 */
public final class OrdenViajes {

	// Si dos viajes tienen la misma hora, desempata por el número del folio.
	public static final Comparator<ViajeDTOResponse> PROXIMOS_PRIMERO = Comparator
			.comparing(ViajeDTOResponse::fhAgenda)
			.thenComparing(ViajeDTOResponse::folio, Reglas.FOLIO_POR_NUMERO);

	static final Comparator<ViajeDTOResponse> RECIENTES_PRIMERO = PROXIMOS_PRIMERO.reversed();

	private static final Set<String> DE_AGENDA = Set.of("PENDIENTE", "ASIGNADO", "EN_CURSO");

	private OrdenViajes() {
	}

	// Muestra próximos viajes en estados de agenda y los más recientes en estados de cierre.
	public static Comparator<ViajeDTOResponse> paraEstado(String estado) {
		return estado != null && DE_AGENDA.contains(estado) ? PROXIMOS_PRIMERO : RECIENTES_PRIMERO;
	}
}
