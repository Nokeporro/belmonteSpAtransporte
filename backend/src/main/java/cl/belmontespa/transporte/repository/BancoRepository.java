package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Banco;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para bancos del catálogo de pagos.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface BancoRepository extends JpaRepository<Banco, Long> {

	// Busca el banco por el código que la app envía al registrar un pago.
	Optional<Banco> findByCodSbif(Integer codSbif);
}
