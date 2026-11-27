package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Comuna;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para comunas con su región.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface ComunaRepository extends JpaRepository<Comuna, Long> {

	// Busca una comuna por su nombre y región para no confundir nombres repetidos.
	Optional<Comuna> findByNombreAndRegionNombre(String nombre, String nombreRegion);
}
