package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.EstadoPago;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para estados posibles de un pago.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface EstadoPagoRepository extends JpaRepository<EstadoPago, Long> {

	// Encuentra la fila de catálogo que corresponde al código de estado de las reglas del servicio.
	Optional<EstadoPago> findByEstado(String estado);
}
