package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Region;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para regiones del catálogo.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface RegionRepository extends JpaRepository<Region, Long> {

	// Encuentra una opción por su nombre exacto en el catálogo.
	Optional<Region> findByNombre(String nombre);
}
