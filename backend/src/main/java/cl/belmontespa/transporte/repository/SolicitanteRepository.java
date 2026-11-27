package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Solicitante;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para clientes y el estado de su cuenta.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 * @EntityGraph carga las relaciones indicadas junto con el registro para preparar las respuestas.
 */
public interface SolicitanteRepository extends JpaRepository<Solicitante, Long> {

	// Busca por correo de la cuenta, sin distinguir mayúsculas de minúsculas.
	Optional<Solicitante> findByUsuarioCorreoIgnoreCase(String correo);

	@EntityGraph(attributePaths = {"usuario", "empresa", "estadoSolicitante"})
	// Filtra cuentas por aprobación y trae juntos usuario, empresa y estado.
	List<Solicitante> findByEstadoSolicitanteEstado(String estado, Sort sort);
}
