package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.EstadoSolicitante;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para estados de aprobación de las cuentas de clientes.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface EstadoSolicitanteRepository extends JpaRepository<EstadoSolicitante, Long> {

	// Encuentra la fila de catálogo que corresponde al código de estado de las reglas del servicio.
	Optional<EstadoSolicitante> findByEstado(String estado);
}
