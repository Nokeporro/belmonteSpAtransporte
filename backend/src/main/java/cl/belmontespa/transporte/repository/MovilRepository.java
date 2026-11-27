package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Movil;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

/**
 * Acceso a la base para vehículos de la flota.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface MovilRepository extends JpaRepository<Movil, Long> {

	// Busca el vehículo por su patente única.
	Optional<Movil> findByPatente(String patente);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select m from Movil m where m.patente = :patente")
	// Busca el vehículo y bloquea su fila durante la operación para coordinar cambios de flota.
	Optional<Movil> bloquearPorPatente(String patente);
}
