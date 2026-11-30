package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Pago;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a la base para pagos registrados.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface PagoRepository extends JpaRepository<Pago, Long> {

	// Busca un pago por el identificador público que conoce la app.
	Optional<Pago> findByHash(String hash);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Pago p where p.hash = :hash")
	// Busca y bloquea el pago antes de aplicar un cambio de estado.
	Optional<Pago> bloquearPorHash(@Param("hash") String hash);
}
