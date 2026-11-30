package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.TipoRecibo;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para tipos de comprobante del catálogo.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface TipoReciboRepository extends JpaRepository<TipoRecibo, Long> {

	// Encuentra una opción por su nombre exacto en el catálogo.
	Optional<TipoRecibo> findByNombre(String nombre);
}
