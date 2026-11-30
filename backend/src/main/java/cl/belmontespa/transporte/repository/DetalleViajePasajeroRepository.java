package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.DetalleViajePasajero;
import cl.belmontespa.transporte.model.DetalleViajePasajeroId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para participaciones de pasajeros en viajes.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface DetalleViajePasajeroRepository
		extends JpaRepository<DetalleViajePasajero, DetalleViajePasajeroId> {

	// Busca un pasajero dentro de un viaje usando la huella de su documento, nunca el número original.
	Optional<DetalleViajePasajero> findByViajeFolioAndPasajeroDniHash(String folio, String dniHash);

	// Devuelve los pasajeros vinculados al viaje para preparar su detalle y arqueo de subida.
	List<DetalleViajePasajero> findByIdViaje(Long idViaje);
}
