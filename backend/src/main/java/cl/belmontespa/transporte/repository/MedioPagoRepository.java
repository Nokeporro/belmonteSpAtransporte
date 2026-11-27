package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.MedioPago;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para formas de pago del catálogo.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface MedioPagoRepository extends JpaRepository<MedioPago, Long> {

	// Encuentra una opción por su nombre exacto en el catálogo.
	Optional<MedioPago> findByNombre(String nombre);
}
