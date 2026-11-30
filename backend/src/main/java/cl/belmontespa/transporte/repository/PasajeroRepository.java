package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Pasajero;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para pasajeros identificados por la huella de su documento.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface PasajeroRepository extends JpaRepository<Pasajero, Long> {

	// Encuentra al pasajero por la huella protegida de su documento.
	Optional<Pasajero> findByDniHash(String dniHash);
}
