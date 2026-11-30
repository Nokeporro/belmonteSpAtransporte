package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.EstadoMovil;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para estados de uso de vehículos.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface EstadoMovilRepository extends JpaRepository<EstadoMovil, Long> {

	// Encuentra una opción por su nombre exacto en el catálogo.
	Optional<EstadoMovil> findByNombre(String nombre);
}
