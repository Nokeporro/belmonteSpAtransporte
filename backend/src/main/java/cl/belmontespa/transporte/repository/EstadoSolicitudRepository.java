package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.EstadoSolicitud;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para estados posibles del viaje.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface EstadoSolicitudRepository extends JpaRepository<EstadoSolicitud, Long> {

	// Encuentra el estado del viaje por su código, por ejemplo ASIGNADO.
	Optional<EstadoSolicitud> findByNombreEstado(String nombreEstado);
}
