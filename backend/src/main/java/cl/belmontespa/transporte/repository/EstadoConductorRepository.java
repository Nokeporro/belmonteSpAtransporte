package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.EstadoConductor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para estados de disponibilidad de conductores.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface EstadoConductorRepository extends JpaRepository<EstadoConductor, Long> {

	// Encuentra la fila de catálogo que corresponde al código de estado de las reglas del servicio.
	Optional<EstadoConductor> findByEstado(String estado);
}
